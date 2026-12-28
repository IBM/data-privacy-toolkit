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

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.MappingIterator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SequenceWriter;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvParser;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import com.ibm.research.drl.dpt.configuration.*;
import com.ibm.research.drl.dpt.processors.CSVFormatProcessor;
import com.ibm.research.drl.dpt.providers.ProviderType;
import com.ibm.research.drl.dpt.providers.masking.MaskingProvider;
import com.ibm.research.drl.dpt.providers.masking.MaskingProviderFactory;
import com.ibm.research.drl.dpt.rest.exceptions.InvalidRequestException;
import com.ibm.research.drl.dpt.rest.models.MaskingProviderDescription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.*;
import java.util.stream.Collectors;

/** Data protection. */
@RestController
@RequestMapping(value = "/api/feature/mask")
public class DataProtection {
    private static final Logger logger = LoggerFactory.getLogger(DataProtection.class);
    private static final int MAX_OPTION_STRING_LENGTH = 4096;
    private final ObjectMapper mapper;
    private final CSVFormatProcessor csvProcessor;

    private final CsvMapper csvMapper = new CsvMapper().enable(CsvParser.Feature.WRAP_AS_ARRAY);
    private final CsvSchema schema = CsvSchema.emptySchema();

    /**
     * Constructs a DataProtection.
     *
     * @param mapper the mapper
     * @param csvProcessor the csv processor
     */
    public DataProtection(@Autowired ObjectMapper mapper, @Autowired CSVFormatProcessor csvProcessor) {
        this.mapper = mapper;
        this.csvProcessor = csvProcessor;
    }

    /**
     * Masks file with specification.
     *
     * @param hasHeader whether the first row carries the column names
     * @param useCompound the use compound
     * @param confS the conf S
     * @param fieldsS the fields S
     * @param inputDataset the input dataset
     * @throws IOException if an I/O error occurs
     * @return the mask file with specification
     */
    @PostMapping(value = "/{hasHeader}/{useCompound}", produces = "text/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String maskFileWithSpecification(
            @PathVariable("hasHeader") boolean hasHeader,
            @PathVariable("useCompound") boolean useCompound,
            @RequestParam("configuration") String confS,
            @RequestParam("fields") String fieldsS,
            @RequestParam("dataset") String inputDataset) throws IOException {

        if (null == inputDataset) {
            throw new InvalidRequestException("Missing input dataset");
        }

        if (null == fieldsS) {
            throw new InvalidRequestException("Missing parameter field");
        }
        Map<String, MaskingProviderDescription> fieldDescriptions = mapper.readValue(fieldsS, new TypeReference<>() {});

        logger.info("Masking providers before: " + fieldDescriptions);

        final Map<String, DataMaskingTarget> targets = new HashMap<>();

        // ProviderType.valueOf registers every name it does not know: look names up without creating them, so that
        // the caller cannot grow the registry of the whole service.
        final Set<String> knownProviderNames = Arrays.stream(ProviderType.values()).map(ProviderType::name).collect(Collectors.toSet());

        fieldDescriptions.forEach((fieldName, value) -> {
            final String providerTypeName = value.getName();
            final ProviderType providerType;
            if (providerTypeName.isEmpty()) {
                providerType = null;
            } else if (!knownProviderNames.contains(providerTypeName)) {
                throw new InvalidRequestException("Unknown masking provider: " + providerTypeName);
            } else {
                providerType = ProviderType.valueOf(providerTypeName);
            }

            targets.put(fieldName, new DataMaskingTarget(providerType, fieldName));
        });

        logger.info("Masking providers: {}", targets);

        final DefaultMaskingConfiguration configuration = null == confS ? new DefaultMaskingConfiguration() : mapper.readValue(confS, DefaultMaskingConfiguration.class);

        validateClientConfiguration(configuration);

        final ConfigurationManager configurationManager = new ConfigurationManager(configuration);

        if (userRequestedDifferentialPrivacy(targets)) {
            updateConfiguration(configurationManager, inputDataset, hasHeader, targets);
        }

        MaskingProviderFactory factory = new MaskingProviderFactory(configurationManager, targets);
        try (Reader reader = new StringReader(inputDataset);
             StringWriter writer = new StringWriter(inputDataset.length());
             MappingIterator<String[]> it = csvMapper.readerFor(String[].class).with(schema).readValues(reader)) {
            SequenceWriter seqWriter = csvMapper.writerFor(String[].class).with(schema).writeValues(writer);

            String[] headers = null;

            while (it.hasNext()) {
                String[] record = it.next();

                if (null == headers) {
                    if (hasHeader) {
                        headers = record;
                        seqWriter.write(headers);
                        continue;
                    } else {
                        headers = new String[record.length];
                        for (int i = 0; i < record.length; ++i) {
                            headers[i] = "Column " + i;
                        }
                    }
                }

                for (int i = 0; i < headers.length; ++i) {
                    final String header = headers[i];
                    if (targets.containsKey(header)) {
                        MaskingProvider provider = factory.get(header);

                        record[i] = provider.mask(record[i]);
                    }
                }

                seqWriter.write(record);
            }

            return writer.toString();
        } catch (Exception e) {
            logger.error("Unable to mask the dataset", e);
            throw new InvalidRequestException("Unable to process the request");
        }
    }

    /**
     * Options that reference server-side resources (files, directories, databases). They are operator
     * configuration and must not be controlled by the caller.
     */
    private static boolean isServerSideOption(String name) {
        return name.startsWith("persistence.")
                || name.equals("dictionaryBased.mask.filename")
                || name.startsWith("freetext.mask.") && name.endsWith("Filename");
    }

    /**
     * Rejects configurations that contain unknown options, options whose value has a different type than
     * the server default (or is an unbounded string), or that change server-side resource options from
     * their default value.
     */
    static void validateClientConfiguration(DefaultMaskingConfiguration configuration) {
        final Map<String, ConfigurationOption> defaults = new DefaultMaskingConfiguration().getOptions();

        for (Map.Entry<String, ConfigurationOption> entry : configuration.getOptions().entrySet()) {
            final String name = entry.getKey();
            final ConfigurationOption defaultOption = defaults.get(name);
            final ConfigurationOption option = entry.getValue();

            if (null == defaultOption || null == option) {
                throw new InvalidRequestException("Invalid configuration");
            }

            if (!hasCompatibleType(defaultOption.getValue(), option.getValue())) {
                throw new InvalidRequestException("Invalid configuration");
            }

            if (isServerSideOption(name) && !Objects.equals(defaultOption.getValue(), option.getValue())) {
                throw new InvalidRequestException("Invalid configuration");
            }
        }
    }

    /**
     * All server defaults are null or scalars (boolean, number, string). A client value must be null or a
     * scalar of the same kind as the default; when the default is null any scalar is accepted. Collections,
     * objects and oversized strings are never accepted.
     */
    private static boolean hasCompatibleType(Object defaultValue, Object value) {
        if (null == value) {
            return true;
        }

        if (value instanceof String s && s.length() > MAX_OPTION_STRING_LENGTH) {
            return false;
        }

        if (null == defaultValue) {
            return value instanceof String || value instanceof Number || value instanceof Boolean;
        }

        if (defaultValue instanceof Boolean) {
            return value instanceof Boolean;
        }

        if (defaultValue instanceof Number) {
            return value instanceof Number;
        }

        if (defaultValue instanceof String) {
            return value instanceof String;
        }

        return false;
    }

    private boolean userRequestedDifferentialPrivacy(Map<String, DataMaskingTarget> targets) {
        return targets.entrySet().parallelStream().
                map(Map.Entry::getValue).
                map(DataMaskingTarget::getProviderType).
                anyMatch( type -> Objects.equals(type, ProviderType.DIFFERENTIAL_PRIVACY));
    }

    private void updateConfiguration(ConfigurationManager configuration, String inputDataset, boolean hasHeader, Map<String, DataMaskingTarget> fieldsToMask) throws IOException {
        try (Reader reader = new StringReader(inputDataset)) {
            String[] headers = null;
            final MappingIterator<String[]> it = csvMapper.readerFor(String[].class).with(schema).readValues(reader);

            double[] min = null;
            double[] max = null;

            while (it.hasNext()) {
                String[] record = it.next();
                if (null == headers) {
                    min = new double[record.length];
                    max = new double[record.length];

                    for (int i = 0; i < min.length; ++i) {
                        min[i] = Double.POSITIVE_INFINITY;
                        max[i] = Double.NEGATIVE_INFINITY;
                    }

                    if (hasHeader) {
                        headers = record;
                        continue;
                    } else {
                        headers = new String[record.length];
                        for (int i = 0; i < record.length; ++i) {
                            headers[i] = "Column " + i;
                        }
                    }
                }

                for (int i = 0; i < headers.length; ++i) {
                    String header = headers[i];
                    DataMaskingTarget type = fieldsToMask.get(header);
                    if (null != type && type.getProviderType() == ProviderType.DIFFERENTIAL_PRIVACY) {
                        double value = Double.parseDouble(record[i]);
                        min[i] = Math.min(min[i], value);
                        max[i] = Math.max(max[i], value);
                    }
                }
            }

            List<String> newHeaders = Arrays.asList(headers != null ? headers : new String[0]);

            double[] finalMax = max;
            double[] finalMin = min;

//            fieldsToMask.values().stream().
//                    filter(entry -> Objects.equals(entry.getProviderType(), ProviderType.DIFFERENTIAL_PRIVACY)).
//                    forEach(target -> {
//                String fieldName = target.getTargetPath();
//                int i = newHeaders.indexOf(fieldName);
//
//                Map<String, ConfigurationOption> fieldSpecificOptions = new HashMap<>();
//
//                assert finalMin != null;
//
//                double diameter = finalMax[i] - finalMin[i];
//                fieldSpecificOptions.put("differentialPrivacy.parameter.diameter", new ConfigurationOption(diameter, "", ""));
//                fieldSpecificOptions.put("differentialPrivacy.range.max", new ConfigurationOption(finalMax[i], "", ""));
//                fieldSpecificOptions.put("differentialPrivacy.range.min", new ConfigurationOption(finalMin[i], "", ""));
//
//                FieldMaskingConfiguration fieldMaskingConfiguration = new FieldMaskingConfiguration(configuration.getDefaultConfiguration(), fieldSpecificOptions);
//
//                configuration.setFieldConfiguration(fieldName, fieldMaskingConfiguration);
//            });

        }
    }

}
