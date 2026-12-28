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
package com.ibm.research.drl.dpt.toolkit.anonymization;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ibm.research.drl.dpt.anonymization.ColumnInformation;
import com.ibm.research.drl.dpt.anonymization.PrivacyConstraint;
import com.ibm.research.drl.dpt.anonymization.kmeans.StrategyOptions;
import com.ibm.research.drl.dpt.anonymization.mondrian.CategoricalSplitStrategy;
import com.ibm.research.drl.dpt.toolkit.task.TaskOptions;

import java.util.List;

/** Options for the anonymization task. */
public class AnonymizationTaskOptions extends TaskOptions {
    private final AnonymizationAlgorithm algorithm;
    private final String pathToTrashFile;
    private final List<PrivacyConstraint> privacyConstraints;
    private final List<ColumnInformation> columnInformation;
    private final double suppressionRate;
    private final InformationLossMetric informationLoss;
    private final CategoricalSplitStrategy categoricalSplitStrategy;
    private final StrategyOptions strategyOptions;
    private final double percentage;

    /** Anonymization algorithm. */
    public enum AnonymizationAlgorithm {
        /** OLA. */
        /** OLA. */
        OLA,
        /** MONDRIAN. */
        MONDRIAN,
        /** KMAP. */
        KMAP,
        /** KMEANS. */
        KMEANS,
        /** SAMPLING. */
        SAMPLING
    /** Information loss metric. */
    /** Information loss metric. */
    }

    /** The information loss metrics the anonymization task can report. */
    public enum InformationLossMetric {
        /** AECS. */
        AECS,
        /** CP. */
        CP,
        /** DM. */
        DM,
        /** DMSTAR. */
        DMSTAR,
        /** GLM. */
        GLM,
        /** GCP. */
        GCP,
        /** NUE. */
        NUE,
        /** NP. */
        NP,
        /** SSM. */
        SSM,
    }

    /**
     * Performs anonymization task options.
     *
     * @param algorithm the algorithm
     * @param pathToTrashFile the path to trash file
     * @param privacyConstraints the privacy constraints
     * @param columnInformation the column information
     * @param suppressionRate the suppression rate
     * @param informationLoss the information loss
     * @param categoricalSplitStrategy the categorical split strategy
     * @param strategyOptions the strategy options
     * @param percentage the percentage
     */
    @JsonCreator
    public AnonymizationTaskOptions(
            @JsonProperty("algorithm") AnonymizationAlgorithm algorithm,
            @JsonProperty("trashFile") String pathToTrashFile,
            @JsonProperty("privacyConstraints") List<PrivacyConstraint> privacyConstraints,
            @JsonProperty("columnInformation") List<ColumnInformation> columnInformation,
            @JsonProperty("suppressionRate") double suppressionRate,
            @JsonProperty("informationLoss") InformationLossMetric informationLoss,
            @JsonProperty("categoricalSplitStrategy")CategoricalSplitStrategy categoricalSplitStrategy,
            @JsonProperty("strategyOption") StrategyOptions strategyOptions,
            @JsonProperty("percentage") double percentage) {
        this.algorithm = algorithm;
        this.pathToTrashFile = pathToTrashFile;
        this.privacyConstraints = privacyConstraints;
        this.columnInformation = columnInformation;

        this.suppressionRate = suppressionRate;
        this.informationLoss = informationLoss;
        this.categoricalSplitStrategy = categoricalSplitStrategy;
        this.strategyOptions = strategyOptions;
        this.percentage = percentage;
    }

    /**
     * Returns the algorithm.
     *
     * @return the algorithm
     */
    public AnonymizationAlgorithm getAlgorithm() {
        return algorithm;
    }

    /**
     * Returns the path to trash file.
     *
     * @return the path to trash file
     */
    public String getPathToTrashFile() {
        return pathToTrashFile;
    }

    /**
     * Returns the column information.
     *
     * @return the column information
     */
    public List<ColumnInformation> getColumnInformation() {
        return columnInformation;
    }

    /**
     * Returns the privacy constraints.
     *
     * @return the privacy constraints
     */
    public List<PrivacyConstraint> getPrivacyConstraints() {
        return privacyConstraints;
    }

    /**
     * Returns the suppression rate.
     *
     * @return the suppression rate
     */
    public double getSuppressionRate() {
        return suppressionRate;
    }

    /**
     * Returns the information loss.
     *
     * @return the information loss
     */
    public InformationLossMetric getInformationLoss() {
        return informationLoss;
    }

    /**
     * Returns the categorical split strategy.
     *
     * @return the categorical split strategy
     */
    public CategoricalSplitStrategy getCategoricalSplitStrategy() {
        return categoricalSplitStrategy;
    }

    /**
     * Returns the strategy options.
     *
     * @return the strategy options
     */
    public StrategyOptions getStrategyOptions() {
        return strategyOptions;
    }

    /**
     * Returns the percentage.
     *
     * @return the percentage
     */
    public double getPercentage() {
        return percentage;
    }
}
