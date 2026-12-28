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
package com.ibm.research.drl.dpt.spark.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.ibm.research.drl.dpt.configuration.DataTypeFormat;
import com.ibm.research.drl.dpt.datasets.CSVDatasetOptions;
import com.ibm.research.drl.dpt.datasets.DatasetOptions;
import com.ibm.research.drl.dpt.processors.CSVFormatProcessor;
import com.ibm.research.drl.dpt.providers.ProviderType;
import com.ibm.research.drl.dpt.spark.vulnerability.VulnerabilityDetectionConfiguration;
import com.ibm.research.drl.dpt.util.JsonUtils;
import org.apache.commons.cli.Option;
import org.apache.commons.cli.Options;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.spark.sql.DataFrameReader;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;
import org.apache.spark.sql.types.DataTypes;
import org.apache.spark.sql.types.StructField;
import org.apache.spark.sql.types.StructType;

import java.io.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.apache.spark.sql.functions.col;


/** Spark utils. */
public class SparkUtils {

    /** Constructs a SparkUtils. */
    public SparkUtils() {}

    /**
     * Builds common command line options.
     *
     * @return the build common command line options
     */
    public static Options buildCommonCommandLineOptions() {
        Options options = new Options();

        options.addOption(
                Option.builder("c").longOpt("conf").hasArg().required().desc("configuration file").build()
        );
        options.addOption(
                Option.builder("i").longOpt("input").hasArg().required().desc("json reference to input").build()
        );
        options.addOption(
                Option.builder("o").longOpt("output").hasArg().required().desc("json reference to output").build()
        );

        return options;
    }

    /**
     * Reads file.
     *
     * @param path the path
     * @throws IOException if an I/O error occurs
     * @return the read file
     */
    public static InputStream readFile(String path) throws IOException {
        return readFile(path, isRemote(path));
    }

    private static boolean isRemote(String path) {
        return path.startsWith("hdfs://");
    }

    /**
     * Reads file.
     *
     * @param path the path
     * @param isRemote the is remote
     * @throws IOException if an I/O error occurs
     * @return the read file
     */
    public static InputStream readFile(String path, boolean isRemote) throws IOException {
        if (isRemote) {
            return SparkUtils.createHDFSInputStream(path);
        }
        return new FileInputStream(path);
    }

    /**
     * Reads configuration file.
     *
     * @param configurationFile the configuration file
     * @throws IOException if an I/O error occurs
     * @return the read configuration file
     */
    public static JsonNode readConfigurationFile(String configurationFile) throws IOException {
        final String lowerCasePath = configurationFile.toLowerCase();
        final ObjectMapper mapper;

        if (lowerCasePath.endsWith(".json")) {
            mapper = new ObjectMapper();
        } else if (lowerCasePath.endsWith(".yaml") || lowerCasePath.endsWith(".yml")) {
            mapper = new ObjectMapper(new YAMLFactory());
        } else {
            throw new IllegalArgumentException("Unknown extension " + configurationFile);
        }

        try (InputStream inputStream = readFile(configurationFile)) {
            return mapper.readTree(inputStream);
        }
    }

    /**
     * Creates spark session.
     *
     * @param appName the app name
     * @return the create spark session
     */
    public static SparkSession createSparkSession(String appName) {
        return SparkSession.builder().appName(appName).getOrCreate();
    }

    /**
     * Creates spark session.
     *
     * @param appName the app name
     * @param master the master
     * @return the create spark session
     */
    public static SparkSession createSparkSession(String appName, String master) {
        return SparkSession.builder().appName(appName).master(master).getOrCreate();
    }

    /**
     * Creates HDFS input stream.
     *
     * @param path the path
     * @throws IOException if an I/O error occurs
     * @return the create HDFS input stream
     */
    public static InputStream createHDFSInputStream(String path) throws IOException {
        Path pt = new Path(path);
        FileSystem fs = FileSystem.get(new Configuration());
        return fs.open(pt);
    }

    /**
     * Creates HDFS output stream.
     *
     * @param path the path
     * @throws IOException if an I/O error occurs
     * @return the create HDFS output stream
     */
    public static OutputStream createHDFSOutputStream(String path) throws IOException {
        return createHDFSOutputStream(path, false);
    }

    private static OutputStream createHDFSOutputStream(String path, boolean deleteIfExists) throws IOException {
        Configuration conf = new Configuration();
        FileSystem fs = FileSystem.get(conf);

        Path pt = new Path(path);

        if (deleteIfExists && fs.exists(pt)) {
            fs.delete(pt, Boolean.TRUE);
        }

        return fs.create(pt, Boolean.TRUE);
    }

    /**
     * Creates dataset.
     *
     * @param sparkSession the spark session
     * @param input the input
     * @param inputFormat the input format
     * @param datasetOptions the dataset options
     * @return the create dataset
     */
    public static Dataset<Row> createDataset(SparkSession sparkSession, String input, DataTypeFormat inputFormat, DatasetOptions datasetOptions) {
        return createDataset(sparkSession, input, inputFormat, datasetOptions, null);
    }

    /**
     * Creates dataset.
     *
     * @param sparkSession the spark session
     * @param input the input
     * @param inputFormat the input format
     * @param datasetOptions the dataset options
     * @param basePath the base path
     * @return the create dataset
     */
    public static Dataset<Row> createDataset(SparkSession sparkSession, String input, DataTypeFormat inputFormat,
                                             DatasetOptions datasetOptions, String basePath) {
        DataFrameReader reader = sparkSession.read();

        if (basePath != null) {
            reader = reader.option("basePath", basePath);
        }

        return switch (inputFormat) {
            case CSV -> {
                CSVDatasetOptions csvDatasetOptions = (CSVDatasetOptions) datasetOptions;
                reader = reader
                        .option("sep", Character.toString(csvDatasetOptions.getFieldDelimiter()))
                        .option("quote", Character.toString(csvDatasetOptions.getQuoteChar()));

                if (csvDatasetOptions.isHasHeader()) {
                    reader = reader.option("header", true);
                }

                if (csvDatasetOptions.isTrimFields()) {
                    reader = reader.option("ignoreLeadingWhiteSpace", true).option("ignoreTrailingWhiteSpace", true);
                }

                Dataset<Row> dataset = reader.csv(input);

                if (!csvDatasetOptions.isHasHeader()) {
                    int numberOfFields = dataset.schema().fields().length;
                    String[] columnNames = CSVFormatProcessor.generateColumnNames(numberOfFields);
                    yield dataset.toDF(columnNames);
                }

                yield dataset;
            }
            case PARQUET -> reader.parquet(input);
            default -> reader.text(input);
        };

    }

    /**
     * Creates field names.
     *
     * @param rdd the rdd
     * @param format the format
     * @param datasetOptions the dataset options
     * @return the create field names
     */
    public static List<String> createFieldNames(Dataset<Row> rdd, DataTypeFormat format, DatasetOptions datasetOptions) {

        if (format != DataTypeFormat.CSV && format != DataTypeFormat.PARQUET) {
            return null;
        }

        StructType schema = rdd.schema();
        List<String> fieldNames = new ArrayList<>(schema.fields().length);

        if (format == DataTypeFormat.CSV) {
            CSVDatasetOptions csvDatasetOptions = (CSVDatasetOptions) datasetOptions;

            if (csvDatasetOptions.isHasHeader()) {
                for (StructField field : schema.fields()) {
                    fieldNames.add(field.name());
                }
            } else {
                String[] columnNames = CSVFormatProcessor.generateColumnNames(schema.fields().length);
                fieldNames = Arrays.asList(columnNames);
            }
        } else {
            for (int i = 0; i < schema.fields().length; i++) {
                fieldNames.add(null);
            }

            for (StructField field : schema.fields()) {
                int idx = schema.fieldIndex(field.name());
                fieldNames.set(idx, field.name());
            }
        }

        return fieldNames;
    }

    /**
     * Deserializes configuration.
     *
     * @param <T> the T
     * @param path the path
     * @param configurationClass the configuration class
     * @throws IOException if an I/O error occurs
     * @return the deserialize configuration
     */
    public static <T> T deserializeConfiguration(String path, Class<T> configurationClass) throws IOException {
        try (InputStream inputStream = readFile(path)) {
            String lowerCasePath = path.toLowerCase();
            final ObjectMapper mapper;

            if (lowerCasePath.endsWith(".json")) {
                mapper = new ObjectMapper();
            } else if (lowerCasePath.endsWith(".yaml") || lowerCasePath.endsWith(".yml")) {
                mapper = new ObjectMapper(new YAMLFactory());
            } else {
                throw new IllegalArgumentException("Unknown extension " + path);
            }

            return mapper.readValue(inputStream, configurationClass);
        }
    }

    /**
     * Creates output stream.
     *
     * @param outputPath the output path
     * @throws IOException if an I/O error occurs
     * @return the create output stream
     */
    public static OutputStream createOutputStream(String outputPath) throws IOException {
        return createOutputStream(outputPath, isRemote(outputPath));
    }

    private static OutputStream createOutputStream(String outputPath, boolean isRemote) throws IOException {
        if (isRemote) {
            return SparkUtils.createHDFSOutputStream(outputPath);
        } else {
            return new FileOutputStream(outputPath);
        }
    }

    /**
     * Filters on field value.
     *
     * @param dataset the dataset
     * @param fieldName the field name
     * @param regularExpression the regular expression
     * @return the filter on field value
     */
    public static Dataset<Row> filterOnFieldValue(Dataset<Row> dataset, String fieldName, String regularExpression) {
        return dataset.where(col(fieldName).cast(DataTypes.StringType).rlike(regularExpression));
    }

    /**
     * Deserializes configuration.
     *
     * @param <T> the T
     * @param path the path
     * @param remoteConfiguration the remote configuration
     * @param configurationClass the configuration class
     * @throws IOException if an I/O error occurs
     * @return the deserialize configuration
     */
    public static <T> T deserializeConfiguration(String path, boolean remoteConfiguration, Class<T> configurationClass) throws IOException {
        try (InputStream inputStream = readFile(path, remoteConfiguration)) {
            String lowerCasePath = path.toLowerCase();
            final ObjectMapper mapper;

            if (lowerCasePath.endsWith(".json")) {
                mapper = JsonUtils.MAPPER;
            } else if (lowerCasePath.endsWith(".yaml") || lowerCasePath.endsWith(".yml")) {
                mapper = new ObjectMapper(new YAMLFactory());
            } else {
                throw new IllegalArgumentException("Unknown extension " + path);
            }

            return mapper.readValue(inputStream, configurationClass);
        }
    }

    /**
     * Reads configuration file.
     *
     * @param configurationFile the configuration file
     * @param isRemote the is remote
     * @throws IOException if an I/O error occurs
     * @return the read configuration file
     */
    public static JsonNode readConfigurationFile(String configurationFile, boolean isRemote) throws IOException {
        final String lowerCasePath = configurationFile.toLowerCase();
        final ObjectMapper mapper;
        if (lowerCasePath.endsWith(".json")) {
            mapper = JsonUtils.MAPPER;
        } else if (lowerCasePath.endsWith(".yaml") || lowerCasePath.endsWith(".yml")) {
            mapper = new ObjectMapper(new YAMLFactory());
        } else {
            throw new IllegalArgumentException("Unknown extension " + configurationFile);
        }

        try (InputStream inputStream = readFile(configurationFile, isRemote)) {
            return mapper.readTree(inputStream);
        }
    }
}
