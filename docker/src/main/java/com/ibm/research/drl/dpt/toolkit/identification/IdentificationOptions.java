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
package com.ibm.research.drl.dpt.toolkit.identification;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.ibm.research.drl.dpt.configuration.IdentificationConfiguration;
import com.ibm.research.drl.dpt.toolkit.task.TaskOptions;

import java.util.List;
import java.util.Objects;

/** Options for the identification task. */
public class IdentificationOptions extends TaskOptions {
    private String localization;
    private int firstN;
    private final JsonNode identifiers;
    private ComplianceFramework framework;
    private boolean buildMaskingConfiguration;

    private final IdentificationConfiguration configuration;

    /**
     * Constructs an IdentificationOptions.
     *
     * @param localization the localization
     * @param firstN the first N
     * @param identifiers the identifiers
     * @param framework the framework
     * @param buildMaskingConfiguration the build masking configuration
     * @param configuration the configuration
     */
    @JsonCreator
    public IdentificationOptions(
            @JsonProperty("localization") String localization,
            @JsonProperty("firstN") int firstN,
            @JsonProperty("identifiers") JsonNode identifiers,
            @JsonProperty("complianceFramework") ComplianceFramework framework,
            @JsonProperty("buildMaskingConfiguration") boolean buildMaskingConfiguration,
            @JsonProperty("configuration") IdentificationConfiguration configuration
    ) {
        this.localization = localization;
        this.firstN = firstN;
        this.identifiers = identifiers;
        this.framework = framework;
        this.buildMaskingConfiguration = buildMaskingConfiguration;
        this.configuration = Objects.requireNonNullElse(configuration, IdentificationConfiguration.DEFAULT);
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
     * Sets the localization.
     *
     * @param localization the localization
     */
    public void setLocalization(String localization) {
        this.localization = localization;
    }

    /**
     * Sets the first N.
     *
     * @param firstN the first N
     */
    public void setFirstN(int firstN) {
        this.firstN = firstN;
    }

    /**
     * Sets the framework.
     *
     * @param framework the framework
     */
    public void setFramework(ComplianceFramework framework) {
        this.framework = framework;
    }

    /**
     * Sets the build masking configuration.
     *
     * @param buildMaskingConfiguration the build masking configuration
     */
    public void setBuildMaskingConfiguration(boolean buildMaskingConfiguration) {
        this.buildMaskingConfiguration = buildMaskingConfiguration;
    }

    /**
     * Returns the framework.
     *
     * @return the framework
     */
    public ComplianceFramework getFramework() {
        return framework;
    }

    /**
     * Returns the build masking configuration.
     *
     * @return the build masking configuration
     */
    public boolean getBuildMaskingConfiguration() {
        return buildMaskingConfiguration;
    }

    /**
     * Returns the configuration.
     *
     * @return the configuration
     */
    public IdentificationConfiguration getConfiguration() {
        return configuration;
    }
}
