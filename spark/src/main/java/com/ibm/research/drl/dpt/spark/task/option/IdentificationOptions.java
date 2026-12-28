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

package com.ibm.research.drl.dpt.spark.task.option;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.ibm.research.drl.dpt.configuration.IdentificationConfiguration;

import java.util.List;
import java.util.Objects;

/** Options for the identification task. */
public class IdentificationOptions implements TaskOptions {
    /** The localization. */
    private final String localization;
    /** The first N. */
    private final int firstN;
    /** The sample size. */
    private final double sampleSize;

    /** The configuration. */
    private final IdentificationConfiguration configuration;
    /** The identifiers. */
    private final JsonNode identifiers;

    /**
     * Constructs an IdentificationOptions.
     *
     * @param localization the localization
     * @param firstN the first N
     * @param sampleSize the sample size
     * @param identifiers the identifiers
     * @param configuration the configuration
     */
    @JsonCreator
    public IdentificationOptions(
            @JsonProperty("localization") String localization,
            @JsonProperty(value = "firstN", defaultValue = "0") int firstN,
            @JsonProperty(value = "sampleSize", defaultValue = "0.0") double sampleSize,
            @JsonProperty("identifiers") JsonNode identifiers,
            @JsonProperty("configuration") IdentificationConfiguration configuration
    ) {
        this.localization = localization;
        this.firstN = firstN;
        this.sampleSize = sampleSize;
        this.identifiers = identifiers;
        this.configuration = configuration;
    }

    /**
     * Returns the localization.
     *
     * @return the localization
     */
    public String getLocalization() {
        return localization;
    }

    /**
     * Returns the first N.
     *
     * @return the first N
     */
    public int getFirstN() {
        return firstN;
    }

    /**
     * Returns the identifiers.
     *
     * @return the identifiers
     */
    public JsonNode getIdentifiers() {
        return identifiers;
    }

    /**
     * Returns the sample size.
     *
     * @return the sample size
     */
    public double getSampleSize() {
        return sampleSize;
    }

    /**
     * Returns the configuration.
     *
     * @return the configuration
     */
    public IdentificationConfiguration getConfiguration() {
        return Objects.requireNonNullElse(this.configuration, IdentificationConfiguration.DEFAULT);
    }
}
