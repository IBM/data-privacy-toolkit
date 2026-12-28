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
package com.ibm.research.drl.dpt.spark.task;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.ibm.research.drl.dpt.spark.dataset.reference.DatasetReference;
import com.ibm.research.drl.dpt.spark.utils.SparkUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;

import java.io.Serializable;

/** Spark task to execute. */
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "task")
@JsonSubTypes({
        @JsonSubTypes.Type(value = MaskingTask.class, name = "Masking"),
        @JsonSubTypes.Type(value = IdentificationTask.class, name = "Identification"),
})
public abstract class SparkTaskToExecute implements Serializable {
    private static final Logger logger = LoggerFactory.getLogger(SparkTaskToExecute.class);

    /** The task. */
    private final String task;
    /** The input dataset reference. */
    private final DatasetReference inputDatasetReference;
    /** The output dataset reference. */
    private final DatasetReference outputDatasetReference;
    /** The spark session. */
    private final SparkSession sparkSession;

    /**
     * Constructs a SparkTaskToExecute.
     *
     * @param task the task
     * @param inputDatasetReference the input dataset reference
     * @param outputDatasetReference the output dataset reference
     */
    public SparkTaskToExecute(
            String task,
            DatasetReference inputDatasetReference,
            DatasetReference outputDatasetReference
    ) {
        this.task = task;
        this.inputDatasetReference = inputDatasetReference;
        this.outputDatasetReference = outputDatasetReference;

        this.sparkSession = SparkUtils.createSparkSession(this.task);
    }

    /**
     * Returns the spark session.
     *
     * @return the spark session
     */
    protected SparkSession getSparkSession() {
        return this.sparkSession;
    }

    /**
     * Performs process.
     *
     * @param dataset the dataset
     * @return the process
     */
    public abstract Dataset<Row> process(Dataset<Row> dataset);

    /**
     * Reads input dataset.
     *
     * @param input the input
     * @return the read input dataset
     */
    public Dataset<Row> readInputDataset(String input) {
        return this.inputDatasetReference.readDataset(getSparkSession(), input);
    }

    /**
     * Writes processed dataset.
     *
     * @param dataset the dataset
     * @param output the output
     */
    public void writeProcessedDataset(Dataset<Row> dataset, String output) {
        this.outputDatasetReference.writeDataset(dataset, output);
    }
}
