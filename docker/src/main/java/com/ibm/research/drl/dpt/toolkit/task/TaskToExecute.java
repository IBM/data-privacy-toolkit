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
package com.ibm.research.drl.dpt.toolkit.task;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.ibm.research.drl.dpt.configuration.DataTypeFormat;
import com.ibm.research.drl.dpt.datasets.DatasetOptions;
import com.ibm.research.drl.dpt.exceptions.MisconfigurationException;
import com.ibm.research.drl.dpt.toolkit.anonymization.AnonymizationTask;
//import com.ibm.research.drl.dpt.toolkit.exploration.ExplorationTask;
//import com.ibm.research.drl.dpt.toolkit.freetext.FreeTextDeID;
import com.ibm.research.drl.dpt.toolkit.freetext.FreeTextDeID;
import com.ibm.research.drl.dpt.toolkit.identification.IdentificationTask;
import com.ibm.research.drl.dpt.toolkit.masking.MaskingTask;
//import com.ibm.research.drl.dpt.toolkit.transaction_uniqueness.TransactionUniquenessTask;
import com.ibm.research.drl.dpt.toolkit.transaction_uniqueness.TransactionUniquenessTask;
import com.ibm.research.drl.dpt.toolkit.vulnerability.VulnerabilityTask;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;


import java.beans.IntrospectionException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.InvocationTargetException;
import java.util.Map;

/** A privacy task to execute, deserialized from the task configuration file. */
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "task")
@JsonSubTypes({
        @JsonSubTypes.Type(value = IdentificationTask.class, name = "Identification"),
        @JsonSubTypes.Type(value = MaskingTask.class, name = "Masking"),
        @JsonSubTypes.Type(value = VulnerabilityTask.class, name = "Vulnerability"),
        @JsonSubTypes.Type(value = AnonymizationTask.class, name = "Anonymization"),
        @JsonSubTypes.Type(value = TransactionUniquenessTask.class, name = "TransactionUniqueness"),
//        @JsonSubTypes.Type(value = ExplorationTask.class, name = "Exploration"),
        @JsonSubTypes.Type(value = FreeTextDeID.class, name = "FreeTextDeID"),
})
public abstract class TaskToExecute {
    private static final Logger logger = LogManager.getLogger(TaskToExecute.class);

    private final String task;
    private final String extension;
    private final DataTypeFormat inputFormat;
    private final DatasetOptions inputOptions;
    private final DataTypeFormat outputFormat;
    private final DatasetOptions outputOptions;

    /**
     * Returns the task.
     *
     * @return the task
     */
    public String getTask() {
        return task;
    }

    /**
     * Returns the extension.
     *
     * @return the extension
     */
    public String getExtension() {
        return extension;
    }

    /**
     * Returns the input format.
     *
     * @return the input format
     */
    public DataTypeFormat getInputFormat() {
        return inputFormat;
    }

    /**
     * Returns the input options.
     *
     * @return the input options
     */
    public DatasetOptions getInputOptions() {
        return inputOptions;
    }

    /**
     * Returns the output format.
     *
     * @return the output format
     */
    public DataTypeFormat getOutputFormat() {
        return outputFormat;
    }

    /**
     * Returns the output options.
     *
     * @return the output options
     */
    public DatasetOptions getOutputOptions() {
        return outputOptions;
    }

    /**
     * Builds output extension.
     *
     * @return the build output extension
     */
    public String buildOutputExtension() {
        if (this.getExtension() != null)
            return this.getExtension();

        if (this.getOutputFormat() != null)
            return this.getOutputFormat().name().toLowerCase();

        if (this.getInputFormat() != null)
            return this.getInputFormat().name().toLowerCase();

        return "out";
    }

    /**
     * Constructs a TaskToExecute.
     *
     * @param task the task
     * @param extension the extension
     * @param inputFormat the input format
     * @param inputOptions the input options
     * @param outputFormat the output format
     * @param outputOptions the output options
     */
    public TaskToExecute(
            String task,
            String extension,
            DataTypeFormat inputFormat,
            DatasetOptions inputOptions,
            DataTypeFormat outputFormat,
            DatasetOptions outputOptions
    ) {
        this.task = task;
        this.extension = extension;
        this.inputFormat = inputFormat;
        this.inputOptions = inputOptions;
        this.outputFormat = outputFormat;
        this.outputOptions = outputOptions;
    }

    /**
     * Performs enrich options.
     *
     * @param taskOptions the task options
     */
    public void enrichOptions(Map<String, Object> taskOptions) {
        for (Map.Entry<String, Object> option : taskOptions.entrySet()) {
            try {
                this.getTaskOptions().setOption(option.getKey(), option.getValue());
            } catch (IllegalAccessException | IntrospectionException | InvocationTargetException e) {
                throw new IllegalArgumentException("Unable to set option: " + option.getKey(), e);
            }
        }
    }

    /**
     * Returns the task options.
     *
     * @return the task options
     */
    public abstract TaskOptions getTaskOptions();

    /**
     * Process file.
     *
     * @param input the input
     * @param output the output
     * @throws IOException if an I/O error occurs
     */
    public abstract void processFile(InputStream input, OutputStream output) throws IOException, MisconfigurationException;
}
