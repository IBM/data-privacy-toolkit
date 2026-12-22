/*
Licensed to the Apache Software Foundation (ASF) under one
or more contributor license agreements.  See the NOTICE file
distributed with this work for additional information
regarding copyright ownership.  The ASF licenses this file
to you under the Apache License, Version 2.0 (the
"License"); you may not use this file except in compliance
with the License.  You may obtain a copy of the License at

  http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing,
software distributed under the License is distributed on an
"AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
KIND, either express or implied.  See the License for the
specific language governing permissions and limitations
under the License.
*/
package com.ibm.research.drl.dpt.rest.controllers;

import com.fasterxml.jackson.databind.MappingIterator;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvParser;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
class DataProtectionTest {
    // a few patients in the shape of the healthcare data set served with the web UI, without a header row:
    // column 0 is the unique patient identifier, columns 1 and 2 are first and last name
    private static final String PATIENTS = String.join("\n",
            "P00001,Sophia,Rosu",
            "P00002,Kenny,Bogner",
            "P00003,Lawrence,Moneypenny");

    private static final String PATIENTS_WITH_HEADER = String.join("\n",
            "id,first,last",
            "1,Ada,Lovelace",
            "2,Grace,Hopper");

    private static final CsvMapper CSV = new CsvMapper().enable(CsvParser.Feature.WRAP_AS_ARRAY);

    @Autowired
    private MockMvc mvc;

    /** A request like the one the web UI sends, for the given fields, configuration and dataset. */
    private MockMultipartHttpServletRequestBuilder request(String fields, String configuration, String dataset) {
        final MockMultipartHttpServletRequestBuilder builder = multipart("/api/feature/mask/false/false");
        builder.param("fields", fields);
        builder.param("configuration", configuration);
        if (null != dataset) {
            builder.param("dataset", dataset);
        }
        return builder;
    }

    /** Reads the CSV the endpoint produces; the response is CSV, with quoting where the encoder needs it. */
    private static List<String[]> rows(String csv) throws IOException {
        final List<String[]> rows = new ArrayList<>();
        try (MappingIterator<String[]> it = CSV.readerFor(String[].class).with(CsvSchema.emptySchema()).readValues(csv)) {
            while (it.hasNext()) {
                rows.add(it.next());
            }
        }
        return rows;
    }

    @Test
    void masksOnlyTheRequestedColumn() throws Exception {
        final String body = mvc.perform(request("{\"Column 1\":{\"name\":\"REDACT\"}}", "{\"options\":{}}", PATIENTS))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn().getResponse().getContentAsString();

        final List<String[]> rows = rows(body);
        assertEquals(3, rows.size(), body);

        final String[] inputLines = PATIENTS.split("\n");
        for (int i = 0; i < rows.size(); ++i) {
            assertEquals(3, rows.get(i).length, body);

            assertEquals(inputLines[i].split(",", -1)[0], rows.get(i)[0], "the identifier must pass through");
            // REDACT replaces every character with the default replacement character
            assertTrue(rows.get(i)[1].matches("\\*+"), "the first name must be redacted: " + rows.get(i)[1]);
            assertEquals(inputLines[i].split(",", -1)[2], rows.get(i)[2], "the last name must pass through");
        }
    }

    @Test
    void masksTheColumnsTheWebUiLeavesUnassigned() throws Exception {
        // the web UI sends an empty provider name for the direct identifiers the user left unassigned: the factory
        // then masks them with its default provider, which randomizes preserving length and character class
        final String body = mvc.perform(request("{\"Column 1\":{\"name\":\"\"},\"Column 2\":{\"name\":\"REDACT\"}}",
                        "{\"options\":{}}", PATIENTS))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        final List<String[]> rows = rows(body);
        assertEquals(3, rows.size(), body);

        final String[] inputLines = PATIENTS.split("\n");
        for (int i = 0; i < rows.size(); ++i) {
            final String original = inputLines[i].split(",", -1)[1];
            final String masked = rows.get(i)[1];

            assertNotEquals(original, masked, "the unassigned column must not pass through");
            assertEquals(original.length(), masked.length(), "random masking preserves the length");
            assertTrue(rows.get(i)[2].matches("\\*+"), "the last name must be redacted: " + rows.get(i)[2]);
        }
    }

    @Test
    void keepsTheHeaderAndMasksTheNamedColumn() throws Exception {
        final MockMultipartHttpServletRequestBuilder builder = multipart("/api/feature/mask/true/false");
        builder.param("fields", "{\"first\":{\"name\":\"REDACT\"}}");
        builder.param("configuration", "{\"options\":{}}");
        builder.param("dataset", PATIENTS_WITH_HEADER);

        final String body = mvc.perform(builder)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        final List<String[]> rows = rows(body);
        assertEquals(3, rows.size(), body);
        assertEquals("id", rows.get(0)[0]);
        assertEquals("first", rows.get(0)[1]);
        assertEquals("last", rows.get(0)[2]);

        assertEquals("1", rows.get(1)[0]);
        assertTrue(rows.get(1)[1].matches("\\*+"), rows.get(1)[1]);
        assertEquals("Lovelace", rows.get(1)[2]);
    }

    @Test
    void rejectsAnUnknownMaskingProvider() throws Exception {
        mvc.perform(request("{\"Column 1\":{\"name\":\"NOT_A_PROVIDER\"}}", "{\"options\":{}}", PATIENTS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Unknown masking provider: NOT_A_PROVIDER"));
    }

    @Test
    void rejectsConfigurationsThatTouchServerSideResources() throws Exception {
        mvc.perform(request("{\"Column 1\":{\"name\":\"REDACT\"}}",
                        "{\"options\":{\"persistence.file\":{\"value\":\"/tmp/dpt-escape\"}}}", PATIENTS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid configuration"));
    }

    @Test
    void rejectsUnknownConfigurationOptions() throws Exception {
        mvc.perform(request("{\"Column 1\":{\"name\":\"REDACT\"}}",
                        "{\"options\":{\"does.not.exist\":{\"value\":\"x\"}}}", PATIENTS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid configuration"));
    }

    @Test
    void requiresADataset() throws Exception {
        mvc.perform(request("{\"Column 1\":{\"name\":\"REDACT\"}}", "{\"options\":{}}", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("The parameter dataset is missing"));
    }
}
