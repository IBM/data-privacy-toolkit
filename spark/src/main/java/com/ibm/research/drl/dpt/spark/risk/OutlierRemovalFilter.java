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
package com.ibm.research.drl.dpt.spark.risk;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** Outlier removal filter. */
public class OutlierRemovalFilter {
    private final List<String> identityFields;
    private final List<ThresholdCondition> thresholds;

    /**
     * Returns the identity fields.
     *
     * @return the identity fields
     */
    public List<String> getIdentityFields() {
        return identityFields;
    }

    /**
     * Returns the thresholds.
     *
     * @return the thresholds
     */
    public List<ThresholdCondition> getThresholds() {
        return thresholds;
    }

    /**
     * Constructs an OutlierRemovalFilter.
     *
     * @param identityFields the identity fields
     * @param thresholds the thresholds
     */
    @JsonCreator
    public OutlierRemovalFilter(
            @JsonProperty(value = "identityFields", required = true) final List<String> identityFields,
            @JsonProperty(value = "thresholds", required = true) final List<ThresholdCondition> thresholds
    ) {
        this.identityFields = identityFields;
        this.thresholds = thresholds;
    }
}
