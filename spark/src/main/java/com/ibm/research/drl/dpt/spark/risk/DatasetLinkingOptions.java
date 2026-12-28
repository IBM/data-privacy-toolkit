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
import com.ibm.research.drl.dpt.configuration.DataTypeFormat;
import com.ibm.research.drl.dpt.datasets.CSVDatasetOptions;
import com.ibm.research.drl.dpt.datasets.DatasetOptions;
import com.ibm.research.drl.dpt.exceptions.MisconfigurationException;

import java.util.List;

/** Options for the dataset linking task. */
public class DatasetLinkingOptions {
    
    final String target;
    final DataTypeFormat targetFormat;
    final DatasetOptions targetDatasetOptions;
    final boolean targetAggregated;
    final String targetCountColumn;
    
    final DataTypeFormat inputFormat;
    final DatasetOptions inputDatasetOptions;
    final List<BasicColumnInformation> columnInformation;
    
    /**
     * Returns the target.
     *
     * @return the target
     */
    public String getTarget() {
        return target;
    }
    
    /**
     * Returns the target format.
     *
     * @return the target format
     */
    public DataTypeFormat getTargetFormat() {
        return targetFormat;
    }

    /**
     * Returns the target dataset options.
     *
     * @return the target dataset options
     */
    public DatasetOptions getTargetDatasetOptions() {
        return targetDatasetOptions;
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
     * Returns the input dataset options.
     *
     * @return the input dataset options
     */
    public DatasetOptions getInputDatasetOptions() {
        return inputDatasetOptions;
    }

    /**
     * Returns the column information.
     *
     * @return the column information
     */
    public List<BasicColumnInformation> getColumnInformation() {
        return columnInformation;
    }

    /**
     * Returns whether target aggregated.
     *
     * @return whether target aggregated
     */
    public boolean isTargetAggregated() {
        return targetAggregated;
    }

    /**
     * Returns the target count column.
     *
     * @return the target count column
     */
    public String getTargetCountColumn() {
        return targetCountColumn;
    }

    /**
     * Constructs a DatasetLinkingOptions.
     *
     * @param target the target
     * @param targetFormat the target format
     * @param targetIsAggregated the target is aggregated
     * @param targetCountColumn the target count column
     * @param inputFormat the input format
     * @param delimiter the delimiter
     * @param quoteChar the quote char
     * @param hasHeader whether the first row carries the column names
     * @param trimFields the trim fields
     * @param columnInformation the column information
     */
    @JsonCreator
    public DatasetLinkingOptions(
            @JsonProperty(value = "target", required = true) String target,
            @JsonProperty(value = "targetFormat", required = true) String targetFormat,
            @JsonProperty(value = "targetAggregated", required = true) boolean targetIsAggregated,
            @JsonProperty(value = "targetCountColumn", defaultValue = "") String targetCountColumn,
            @JsonProperty(value = "inputFormat", required = true) String inputFormat,
            @JsonProperty(value = "delimiter", defaultValue = ",") char delimiter,
            @JsonProperty(value = "quoteChar", defaultValue = "\"") char quoteChar,
            @JsonProperty(value = "hasHeader", defaultValue = "false") boolean hasHeader,
            @JsonProperty(value = "trimFields") boolean trimFields,
            @JsonProperty(value = "columnInformation") List<BasicColumnInformation> columnInformation
            ) {
        this.target = target;
        this.targetFormat = DataTypeFormat.valueOf(targetFormat);
        this.targetAggregated = targetIsAggregated;
        
        if (!this.targetAggregated) {
            this.targetCountColumn = null;
        }
        else {
            this.targetCountColumn = targetCountColumn;
            
            if (this.targetCountColumn == null || this.targetCountColumn.isEmpty()) {
                throw new MisconfigurationException("target is aggregated but no count column is specified");
            }
        }
        
        if (this.targetFormat == DataTypeFormat.CSV) {
            this.targetDatasetOptions = new CSVDatasetOptions(hasHeader, delimiter, quoteChar, trimFields);
        }
        else {
            this.targetDatasetOptions = null;
        }
        
        this.inputFormat = DataTypeFormat.valueOf(inputFormat);

        if (this.inputFormat == DataTypeFormat.CSV) {
            this.inputDatasetOptions = new CSVDatasetOptions(hasHeader, delimiter, quoteChar, trimFields);
        } else {
            this.inputDatasetOptions = null;
        }
        
        this.columnInformation = columnInformation;
    }
}
