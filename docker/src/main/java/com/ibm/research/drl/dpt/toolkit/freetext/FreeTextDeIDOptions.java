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
package com.ibm.research.drl.dpt.toolkit.freetext;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.ibm.research.drl.dpt.toolkit.masking.MaskingOptions;
import com.ibm.research.drl.dpt.toolkit.task.TaskOptions;

import java.util.Optional;

/** Options for the free text de ID task. */
public class FreeTextDeIDOptions extends TaskOptions {
    private final MaskingOptions maskingConfiguration;
    private final boolean annotate;
    private final JsonNode nlpAnnotator;

    /**
     * Constructs a FreeTextDeIDOptions.
     *
     * @param nlpAnnotator the nlp annotator
     * @param maskingConfiguration the masking configuration
     * @param annotate the annotate
     */
    @JsonCreator
    public FreeTextDeIDOptions(
            @JsonProperty("nlpAnnotator") JsonNode nlpAnnotator,
            @JsonProperty("maskingConfiguration") MaskingOptions maskingConfiguration,
            @JsonProperty("annotate") Boolean annotate) {
        this.nlpAnnotator = nlpAnnotator;
        this.maskingConfiguration = maskingConfiguration;
        this.annotate = Optional.ofNullable(annotate).orElse(false);
    }

    /**
     * Returns the masking configuration.
     *
     * @return the masking configuration
     */
    public MaskingOptions getMaskingConfiguration() {
        return maskingConfiguration;
    }

    /**
     * Returns the nlp annotator.
     *
     * @return the nlp annotator
     */
    public JsonNode getNlpAnnotator() {
        return nlpAnnotator;
    }

    /**
     * Returns the annotate.
     *
     * @return the annotate
     */
    public boolean getAnnotate() {
        return annotate;
    }
}
