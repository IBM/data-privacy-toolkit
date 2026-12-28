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
package com.ibm.research.drl.dpt.rest.models;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ibm.research.drl.dpt.anonymization.AnonymizationAlgorithm;


/** Description of the anonymization algorithm. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AnonymizationAlgorithmDescription {
    private final String name;
    private final String description;

    /**
     * Constructs an AnonymizationAlgorithmDescription.
     *
     * @param algorithm the algorithm
     */
    public AnonymizationAlgorithmDescription(AnonymizationAlgorithm algorithm) {
        this.name = algorithm.getName();
        this.description = algorithm.getDescription();
    }

    /**
     * Constructs an AnonymizationAlgorithmDescription.
     *
     * @param name the name
     * @param description the description
     */
    @JsonCreator
    public AnonymizationAlgorithmDescription(@JsonProperty("name") String name, @JsonProperty("description") String description) {
        this.name = name;
        this.description = description;
    }

    /**
     * Returns the name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the description.
     *
     * @return the description
     */
    public String getDescription() {
        return description;
    }
}
