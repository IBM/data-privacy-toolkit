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
package com.ibm.research.drl.dpt.spark.dataset.reference;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.ibm.research.drl.dpt.configuration.DataTypeFormat;
import com.ibm.research.drl.dpt.datasets.CSVDatasetOptions;
import com.ibm.research.drl.dpt.datasets.DatasetOptions;
import com.ibm.research.drl.dpt.processors.CSVFormatProcessor;
import com.ibm.research.drl.dpt.spark.export.Export;
import com.ibm.research.drl.dpt.spark.utils.SparkUtils;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.apache.spark.sql.DataFrameReader;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Reference to a file dataset dataset. */
public class FileDatasetReference extends DatasetReference {
    /** The datasource URL. */
    private final String datasourceURL;
    /** The credentials. */
    private final AuthenticationCredential credentials;
    /** The base path. */
    private final String basePath;
    /** The format. */
    private final DataTypeFormat format;
    /** The options. */
    @JsonTypeInfo(
            use = JsonTypeInfo.Id.NAME,
            include = JsonTypeInfo.As.EXTERNAL_PROPERTY,
            property = "format"
    )
    @JsonSubTypes({
            @JsonSubTypes.Type(value = CSVDatasetOptions.class, name = "CSV")
    })
    private final DatasetOptions options;
    /** The partition by. */
    private final String partitionBy;
    /** The append. */
    private final boolean append;

    /**
     * Constructs a FileDatasetReference.
     *
     * @param datasourceURL the datasource URL
     * @param credentials the credentials
     * @param basePath the base path
     * @param format the format
     * @param options the options
     * @param partitionBy the partition by
     * @param append the append
     */
    @JsonCreator
    public FileDatasetReference(
            @JsonProperty("datasourceURL") String datasourceURL,
            @JsonProperty("credentials") AuthenticationCredential credentials,
            @JsonProperty("basePath") String basePath,
            @JsonProperty("format") DataTypeFormat format,
            @JsonProperty("options") DatasetOptions options,
            @JsonProperty("partitionBy") String partitionBy,
            @JsonProperty("append") boolean append
    ) {
        this.datasourceURL = datasourceURL;
        this.credentials = credentials;
        this.basePath = basePath;
        this.format = format;
        this.options = options;
        this.partitionBy = partitionBy;
        this.append = append;
    }

    /**
     * Constructs a FileDatasetReference.
     *
     * @param datasourceURL the datasource URL
     * @param format the format
     * @param options the options
     * @param partitionBy the partition by
     * @param append the append
     */
    public FileDatasetReference(
            String datasourceURL,
            DataTypeFormat format,
            DatasetOptions options,
            String partitionBy,
            boolean append
    ) {
        this(
                datasourceURL,
                null,
                null,
                format,
                options,
                partitionBy,
                append
        );
    }

    private boolean isDatasourceURLRemote() { return datasourceURL != null && datasourceURL.substring(0, "hdfs://".length()).equalsIgnoreCase("hdfs://"); }

    @Override
    public Dataset<Row> readDataset(SparkSession sparkSession, String input) {
        DataFrameReader reader = sparkSession.read();

        if (basePath != null) {
            reader = reader.option("basePath", basePath);
        }

        return switch (this.format) {
            case CSV -> {
                CSVDatasetOptions csvDatasetOptions = (CSVDatasetOptions) this.options;
                reader = reader
                        .option("sep", Character.toString(csvDatasetOptions.getFieldDelimiter()))
                        .option("quote", Character.toString(csvDatasetOptions.getQuoteChar()))
                        .option("header", csvDatasetOptions.isHasHeader());

                if (csvDatasetOptions.isTrimFields()) {
                    reader = reader
                            .option("ignoreLeadingWhiteSpace", true)
                            .option("ignoreTrailingWhiteSpace", true);
                }

                Dataset<Row> dataset = reader.csv(input);
                yield csvDatasetOptions.isHasHeader() ? dataset
                        : dataset.toDF(CSVFormatProcessor.generateColumnNames(dataset.schema().fields().length));
            }
            case PARQUET -> reader.parquet(input);
            default -> reader.text(input);
        };
    }

    public void writeDataset(Dataset<Row> outputDataset, String path) {
        // Prepare partitions
        List<String> partitions;
        if (this.partitionBy != null && !this.partitionBy.isEmpty()) {
            partitions = Arrays.asList(this.partitionBy.split(","));
        } else {
            partitions = Collections.emptyList();
        }

        Export.doExport(outputDataset, format, buildFinalPath(path), partitions, this.append);
    }

    private String buildFinalPath(String path) {
        if (null != datasourceURL) {
            if (path.startsWith("/")) {
                path = path.substring(1);
            }
            if (datasourceURL.endsWith("/")) {
                return datasourceURL + path;
            }
            return datasourceURL + "/" + path;
        }
        return path;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
                .append("datasourceURL", datasourceURL)
                .append("credentials", credentials)
                .append("basePath", basePath)
                .append("format", format)
                .append("options", options)
                .append("partitionBy", partitionBy)
                .append("append", append)
                .toString();
    }
}
