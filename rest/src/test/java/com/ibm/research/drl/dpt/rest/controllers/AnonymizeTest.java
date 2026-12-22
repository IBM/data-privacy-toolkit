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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
class AnonymizeTest {
    // year of birth, ZIP code and gender of the first patients of the healthcare data set, as quasi-identifiers
    private static final int ROWS = 100;
    private static final String FIELDS = "{\"Column 4\":{\"name\":\"YOB\"},\"Column 5\":{\"name\":\"ZIPCODE\"},\"Column 6\":{\"name\":\"GENDER\"}}";
    private static String data;

    @Autowired
    private MockMvc mvc;

    @BeforeAll
    static void loadData() throws Exception {
        try (InputStream in = AnonymizeTest.class.getResourceAsStream("/healthcare-dataset.txt")) {
            data = Arrays.stream(new String(Objects.requireNonNull(in).readAllBytes(), StandardCharsets.UTF_8).split("\n"))
                    .limit(ROWS)
                    .collect(Collectors.joining("\n"));
        }
    }

    /** A request like the one the web UI sends, for the given algorithm, loss metric and constraints. */
    private MockMultipartHttpServletRequestBuilder request(String algorithmName, String lossMetric, String configuration) {
        return request(algorithmName, lossMetric, configuration, FIELDS);
    }

    private MockMultipartHttpServletRequestBuilder request(String algorithmName, String lossMetric, String configuration, String fields) {
        final MockMultipartHttpServletRequestBuilder builder = multipart("/api/feature/anonymize/" + algorithmName + "/false");
        builder.param("dataset", data);
        builder.param("lossMetric", lossMetric);
        builder.param("configuration", configuration);
        builder.param("kQuasi", "[4,5,6]");
        builder.param("eQuasi", "[]");
        builder.param("sensitive", "[]");
        builder.param("fields", fields);
        return builder;
    }

    @Test
    void anonymizesAndReportsTheInformationLoss() throws Exception {
        final String body = mvc.perform(request("OLA", "NUE", "{\"k\":2,\"suppressionRate\":10,\"epsilon\":1.0}"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn().getResponse().getContentAsString();

        final JsonNode result = new ObjectMapper().readTree(body);

        assertTrue(result.has("dataset"), body);
        final String[] lines = result.get("dataset").asText().strip().split("\n");
        // up to the requested 10% of the records may be suppressed to satisfy k = 2
        assertThat(lines.length, greaterThanOrEqualTo(ROWS - ROWS / 10));
        assertThat(lines.length, lessThanOrEqualTo(ROWS));
        // the columns survive the generalization
        assertEquals(11, lines[0].split(",", -1).length, lines[0]);

        assertTrue(result.get("informationLossResult").get("result").isNumber(), body);
        assertThat(result.get("suppression").asDouble(), greaterThanOrEqualTo(0.0));
        assertThat(result.get("suppression").asDouble(), lessThanOrEqualTo(100.0));
        assertTrue(result.get("columnInformation").isArray(), body);
    }

    @Test
    void rejectsAnUnsupportedAlgorithm() throws Exception {
        mvc.perform(request("KANON", "NUE", "{\"k\":2,\"suppressionRate\":10,\"epsilon\":1.0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Unsupported algorithm KANON"));
    }

    @Test
    void rejectsAnUnknownInformationLossMetric() throws Exception {
        mvc.perform(request("OLA", "NOT_A_METRIC", "{\"k\":2,\"suppressionRate\":10,\"epsilon\":1.0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Metric NOT_A_METRIC not known"));
    }

    @Test
    void rejectsTypesThatAreNotKnown() throws Exception {
        mvc.perform(request("OLA", "NUE", "{\"k\":2,\"suppressionRate\":10,\"epsilon\":1.0}",
                        "{\"Column 4\":{\"name\":\"NOT_A_TYPE\"}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Unknown type for the column Column 4"));
    }

    @Test
    void requiresADataset() throws Exception {
        final MockMultipartHttpServletRequestBuilder builder = multipart("/api/feature/anonymize/OLA/false");
        builder.param("lossMetric", "NUE");
        builder.param("configuration", "{\"k\":2,\"suppressionRate\":10,\"epsilon\":1.0}");
        builder.param("kQuasi", "[4,5,6]");
        builder.param("eQuasi", "[]");
        builder.param("sensitive", "[]");
        builder.param("fields", FIELDS);

        mvc.perform(builder)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("The parameter dataset is missing"));
    }
}
