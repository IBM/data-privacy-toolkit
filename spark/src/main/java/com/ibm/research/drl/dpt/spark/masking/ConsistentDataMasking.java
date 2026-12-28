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
package com.ibm.research.drl.dpt.spark.masking;

import com.ibm.research.drl.dpt.configuration.DataMaskingOptions;
import com.ibm.research.drl.dpt.configuration.DataMaskingTarget;
import com.ibm.research.drl.dpt.configuration.DataTypeFormat;
import com.ibm.research.drl.dpt.datasets.DatasetOptions;
import com.ibm.research.drl.dpt.processors.records.CSVRecord;
import com.ibm.research.drl.dpt.processors.records.Record;
import com.ibm.research.drl.dpt.processors.records.RecordFactory;
import com.ibm.research.drl.dpt.providers.masking.MaskingProvider;
import com.ibm.research.drl.dpt.spark.utils.RecordUtils;
import com.ibm.research.drl.jsonpath.JSONPathException;
import org.apache.spark.api.java.function.FlatMapFunction;
import org.apache.spark.api.java.function.MapFunction;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Encoders;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.RowFactory;
import org.apache.spark.sql.SparkSession;
import org.apache.spark.sql.types.StructField;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import scala.Tuple2;
import scala.Tuple3;
import scala.jdk.javaapi.CollectionConverters;

import java.io.IOException;
import java.util.*;

/** Consistent data masking. */
public class ConsistentDataMasking {

    /** Constructs a ConsistentDataMasking. */
    public ConsistentDataMasking() {}
    private static final Logger logger = LoggerFactory.getLogger(ConsistentDataMasking.class);

    /**
     * Performs update key to record.
     *
     * @param maskedKey the masked key
     * @param record the record
     * @param dataMaskingOptions the data masking options
     * @param jsonPath the json path
     * @param fieldPaths the field paths
     * @throws IOException if an I/O error occurs
     * @return the update key to record
     */
    public static String updateKeyToRecord(String maskedKey, Row record,
                                           DataMaskingOptions dataMaskingOptions,
                                           final String jsonPath,
                                           Map<String, Integer> fieldPaths) throws IOException {

        Record record1 = RecordUtils.createRecord(record, dataMaskingOptions.getInputFormat(), dataMaskingOptions.getDatasetOptions(), null, fieldPaths, null, false);
        record1.setFieldValue(jsonPath, maskedKey.getBytes());

        return record1.toString();
    }

    /**
     * Writes masked key for single consistency.
     *
     * @param key the key
     * @param keyFieldName the key field name
     * @param maskingProviders the masking providers
     * @param records the records
     * @param maskingOptions the masking options
     * @param jsonPath the json path
     * @param fieldPaths the field paths
     * @throws IOException if an I/O error occurs
     * @throws JSONPathException if the operation fails
     * @return the write masked key for single consistency
     */
    public static List<String> writeMaskedKeyForSingleConsistency(String key, String keyFieldName,
                                                                  final Map<String, MaskingProvider> maskingProviders, Iterable<Row> records,
                                                                  final DataMaskingOptions maskingOptions,
                                                                  final String jsonPath,
                                                                  Map<String, Integer> fieldPaths) throws IOException, JSONPathException {

        String maskedKey = maskingProviders.get(keyFieldName).mask(key);

        List<String> output = new ArrayList<>();

        for (Row record : records) {
            String updatedRecord = updateKeyToRecord(maskedKey, record, maskingOptions, jsonPath, fieldPaths);
            output.add(updatedRecord);
        }

        return output;
    }

    private static String groupByPathForGlobalConsistency(
            Tuple3<Row, String, Long> s,
            DataMaskingOptions maskingOptions,
            Map<String, Integer> fieldPaths) throws IOException {

        Row record = s._1();
        String path = s._2();

        Record record1 = RecordUtils.createRecord(record, maskingOptions.getInputFormat(), maskingOptions.getDatasetOptions(), null, fieldPaths, null, false);

        return new String(record1.getFieldValue(path));
    }

    private static Iterable<Tuple3<Row, String, Long>> projectionMapForGlobalConsistency(final Tuple2<Row, Long> s, final Set<String> fieldsInNamespace, final DataMaskingOptions maskingOptions) {
        Row line = s._1();
        Long rowIndex = s._2();

        List<Tuple3<Row, String, Long>> projections = new ArrayList<>();

        for (String field : fieldsInNamespace) {
            Tuple3<Row, String, Long> projection = new Tuple3<>(line, field, rowIndex);
            projections.add(projection);
        }

        return projections;
    }


    /**
     * Merges record objects by path.
     *
     * @param maskedRecords the masked records
     * @param inputFormatType the input format type
     * @param datasetOptions the dataset options
     * @param fieldPaths the field paths
     * @throws IOException if an I/O error occurs
     * @return the merge record objects by path
     */
    public static String mergeRecordObjectsByPath(Iterable<Tuple2<String, String>> maskedRecords,
                                                  DataTypeFormat inputFormatType, DatasetOptions datasetOptions, Map<String, Integer> fieldPaths)
            throws IOException {

        Record firstNode = null;

        for (Tuple2<String, String> t : maskedRecords) {
            String r = t._1();
            String path = t._2();

            Record record = RecordFactory.parseString(r, inputFormatType, datasetOptions, fieldPaths, false);

            if (firstNode == null) {
                firstNode = record;
            } else {
                byte[] updatedValue = record.getFieldValue(path);
                firstNode.setFieldValue(path, updatedValue);
            }
        }

        return firstNode.toString();
    }

    private static String mergeMaskedPathsRecord(Tuple2<Long, Iterable<Tuple2<String, String>>> s, Set<String> fieldsInNamespace,
                                                 DataMaskingOptions maskingOptions, Map<String, Integer> fieldPaths) throws IOException, JSONPathException {

        Iterable<Tuple2<String, String>> maskedRecords = s._2();
        return mergeRecordObjectsByPath(maskedRecords, maskingOptions.getInputFormat(), maskingOptions.getDatasetOptions(), fieldPaths);
    }

    private static String mergeMaskedPaths(Tuple2<Long, Iterable<Tuple2<String, String>>> s,
                                           Set<String> fieldsInNamespace,
                                           DataMaskingOptions maskingOptions, Map<String, Integer> fieldPaths) throws IOException, JSONPathException {

        return mergeMaskedPathsRecord(s, fieldsInNamespace, maskingOptions, fieldPaths);
    }

    /**
     * Creates map pair for single consistency.
     *
     * @param row the row
     * @param maskingOptions the masking options
     * @param fieldName the field name
     * @param fieldPaths the field paths
     * @throws IOException if an I/O error occurs
     * @return the create map pair for single consistency
     */
    public static Tuple2<String, Row> createMapPairForSingleConsistency(Row row,
                                                                        final DataMaskingOptions maskingOptions,
                                                                        String fieldName,
                                                                        Map<String, Integer> fieldPaths) throws IOException {
        Record record = RecordUtils.createRecord(row, maskingOptions.getInputFormat(), maskingOptions.getDatasetOptions(), null, fieldPaths, null, false);
        String key = new String(record.getFieldValue(fieldName));
        return new Tuple2<>(key, row);
    }


    /**
     * Performs do globally consistent masking.
     *
     * @param dataset the dataset
     * @param identifiedTypes the identified types
     * @param maskingProviders the masking providers
     * @param fieldsInNamespace the fields in namespace
     * @param fieldPaths the field paths
     * @param maskingOptions the masking options
     * @return the do globally consistent masking
     */
    public static Dataset<Row> doGloballyConsistentMasking(Dataset<Row> dataset, Map<String, DataMaskingTarget> identifiedTypes,
                                                           final Map<String, MaskingProvider> maskingProviders,
                                                           final Set<String> fieldsInNamespace,
                                                           final Map<String, Integer> fieldPaths, final DataMaskingOptions maskingOptions) {
        // Use toJavaRDD for the complex zipWithIndex + flatMap + groupBy pipeline, then convert back
        Dataset<String> maskedDs = dataset.sparkSession().createDataset(
                dataset.toJavaRDD().zipWithIndex()
                        .flatMap(s -> projectionMapForGlobalConsistency(new Tuple2<>(s._1(), s._2()), fieldsInNamespace, maskingOptions).iterator())
                        .mapToPair(s -> new Tuple2<>(groupByPathForGlobalConsistency(s, maskingOptions, fieldPaths), s))
                        .groupByKey()
                        .flatMap(s -> {
                            String key = s._1();
                            Iterable<Tuple3<Row, String, Long>> records = s._2();
                            String maskedKey = null;
                            List<Tuple2<Long, Tuple2<String, String>>> projectedRecords = new ArrayList<>();
                            for (Tuple3<Row, String, Long> r : records) {
                                Row record = r._1();
                                String path = r._2();
                                Long rowIndex = r._3();
                                if (maskedKey == null) {
                                    maskedKey = maskingProviders.get(path).mask(key);
                                }
                                String updatedRecord = updateKeyToRecord(maskedKey, record, maskingOptions, path, fieldPaths);
                                projectedRecords.add(new Tuple2<>(rowIndex, new Tuple2<>(updatedRecord, path)));
                            }
                            return projectedRecords.iterator();
                        })
                        .mapToPair(t -> t)
                        .groupByKey()
                        .map(longIterableTuple2 -> mergeMaskedPaths(longIterableTuple2, fieldsInNamespace, maskingOptions, fieldPaths))
                        .rdd(),
                Encoders.STRING());

        Dataset<Row> rowDs = maskedDs
                .map((MapFunction<String, Row>) row -> {
                    CSVRecord csvRecord = (CSVRecord) CSVRecord.fromString(row, maskingOptions.getDatasetOptions(), fieldPaths, false);
                    List<Object> orderedValues = new ArrayList<>();
                    for (StructField field : dataset.schema().fields()) {
                        orderedValues.add(csvRecord.getFieldValue(field.name()));
                    }
                    return RowFactory.create(CollectionConverters.asScala(orderedValues).toSeq());
                }, Encoders.row(dataset.schema()));

        return rowDs;
    }

    /**
     * Performs do consistent masking.
     *
     * @param sparkSession the spark session
     * @param dataset the dataset
     * @param maskingProviders the masking providers
     * @param fieldName the field name
     * @param fieldPaths the field paths
     * @param maskingOptions the masking options
     * @return the do consistent masking
     */
    public static Dataset<Row> doConsistentMasking(SparkSession sparkSession, Dataset<Row> dataset,
                                                   final Map<String, MaskingProvider> maskingProviders,
                                                   final String fieldName,
                                                   final Map<String, Integer> fieldPaths,
                                                   final DataMaskingOptions maskingOptions) {

        Dataset<String> ds = sparkSession.createDataset(
                dataset.toJavaRDD()
                        .mapToPair(s -> createMapPairForSingleConsistency(s, maskingOptions, fieldName, fieldPaths))
                        .groupByKey()
                        .flatMap((FlatMapFunction<Tuple2<String, Iterable<Row>>, String>) tuple2 -> {
                            String key = tuple2._1();
                            Iterable<Row> records = tuple2._2();
                            return writeMaskedKeyForSingleConsistency(key, fieldName, maskingProviders, records, maskingOptions, fieldName, fieldPaths).iterator();
                        })
                        .rdd(),
                Encoders.STRING());

        return sparkSession.createDataset(ds.rdd(), Encoders.STRING()).toDF();
    }
}
