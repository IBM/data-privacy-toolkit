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
package com.ibm.research.drl.dpt.rest.configuration;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.ibm.research.drl.dpt.configuration.ConfigurationManager;
import com.ibm.research.drl.dpt.configuration.DefaultMaskingConfiguration;
import com.ibm.research.drl.dpt.processors.CSVFormatProcessor;
import com.ibm.research.drl.dpt.providers.identifiers.IdentifierFactory;
import com.ibm.research.drl.dpt.providers.masking.MaskingProviderFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.Iterator;
import java.util.Objects;
import java.util.stream.Stream;

/** Configuration for the REST application. */
@Configuration
public class DPTConfiguration {

    /** Constructs the DPTConfiguration. */
    public DPTConfiguration() {}
    /** The logger. */
    public static final Logger logger = LoggerFactory.getLogger(DPTConfiguration.class);

    /**
     * Provides the container customizer bean.
     *
     * @return the container customizer
     */
    @Bean
    public WebServerFactoryCustomizer<WebServerFactory> containerCustomizer() {
        return container -> {
            if (container instanceof TomcatServletWebServerFactory tomcat) {
                tomcat.addConnectorCustomizers(
                        connector -> connector.setMaxPostSize(20971520) // 20 MiB max post size
                );
            }
        };
    }

    /**
     * Provides the mapping jackson2 http message converter bean.
     *
     * @return the mapping jackson2 http message converter
     */
    @Bean
    public MappingJackson2HttpMessageConverter mappingJackson2HttpMessageConverter() {
        MappingJackson2HttpMessageConverter jsonConverter = new MappingJackson2HttpMessageConverter();
        ObjectMapper objectMapper = jsonConverter.getObjectMapper();
        SimpleModule module = new SimpleModule("Stream");
        module.addSerializer(Stream.class, new JsonSerializer<>() {
            @Override
            public void serialize(Stream value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
                serializers.
                        findValueSerializer(Iterator.class, null).serialize(value.iterator(), gen, serializers);
            }
        });

        objectMapper.registerModule(module);
        jsonConverter.setObjectMapper(objectMapper);
        return jsonConverter;
    }

    /**
     * Creates csv format processor.
     *
     * @return the create csv format processor
     */
    @Bean
    public CSVFormatProcessor createCsvFormatProcessor() {
        logger.info("Creating a CSV format Processor");

        return new CSVFormatProcessor();
    }

    /**
     * Creates masking configuration.
     *
     * @return the create masking configuration
     */
    @Bean
    public DefaultMaskingConfiguration createMaskingConfiguration() {
        logger.info("Creating masking configuration");

        DefaultMaskingConfiguration configuration = new DefaultMaskingConfiguration();

        logger.info("Setting demo-specific options: replace.mask.offset = 0");

        configuration.setValue("replace.mask.offset", 0);

        logger.info("Setting demo-specific options: replace.mask.preserve = 4");

        configuration.setValue("replace.mask.preserve", 4);

        logger.info("Setting demo-specific options: binning.mask.binSize = 10");

        configuration.setValue("binning.mask.binSize", 10);

        logger.info("Setting demo-specific options: binning.mask.returnBinMean = true");

        configuration.setValue("binning.mask.returnBinMean", true);

        return configuration;
    }

    /**
     * Creates masking provider factory.
     *
     * @param configuration the configuration
     * @return the create masking provider factory
     */
    @Bean
    public MaskingProviderFactory createMaskingProviderFactory(@Autowired DefaultMaskingConfiguration configuration) {
        logger.info("Creating default MaskingProviderFactory");

        return new MaskingProviderFactory(
                new ConfigurationManager(configuration),
                Collections.emptyMap());
    }

    /**
     * Creates identifier factory.
     *
     * @throws IOException if an I/O error occurs
     * @return the create identifier factory
     */
    @Bean
    public IdentifierFactory createIdentifierFactory() throws IOException {
        try (InputStream stream = DPTConfiguration.class.getResourceAsStream("/identifiers.properties")) {
            return new IdentifierFactory(stream);
        }
    }
}
