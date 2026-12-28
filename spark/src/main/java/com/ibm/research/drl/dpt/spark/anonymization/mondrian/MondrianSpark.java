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
package com.ibm.research.drl.dpt.spark.anonymization.mondrian;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibm.research.drl.dpt.anonymization.*;
import com.ibm.research.drl.dpt.anonymization.mondrian.CategoricalSplitStrategy;
import com.ibm.research.drl.dpt.anonymization.mondrian.Interval;
import com.ibm.research.drl.dpt.anonymization.mondrian.Mondrian;
import com.ibm.research.drl.dpt.anonymization.mondrian.MondrianPartition;
import com.ibm.research.drl.dpt.configuration.AnonymizationOptions;
import com.ibm.research.drl.dpt.exceptions.MisconfigurationException;
import org.apache.commons.csv.*;
import org.apache.spark.api.java.function.MapFunction;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Encoders;
import scala.Tuple3;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;


/** Mondrian spark. */
public class MondrianSpark {

    /** Constructs a MondrianSpark. */
    public MondrianSpark() {}

    private static void anonymize(MondrianSparkPartition partition, int level, List<MondrianSparkPartition> finalPartitions) {
        if (!partition.isSplittable()) {
            finalPartitions.add(partition);
            return;
        }

        int dim = partition.chooseDimension();

        long start = System.currentTimeMillis();
        List<MondrianSparkPartition> subPartitions = partition.split(dim, level);
        System.out.println("split took: " + (System.currentTimeMillis() - start));

        System.out.println(level + ":" + subPartitions.size());

        if (subPartitions.size() == 0) {
            partition.disallow(dim);
            anonymize(partition, level + 1, finalPartitions);
        } else {
            for (MondrianSparkPartition p : subPartitions) {
                System.out.println(level + " :: " + p.getMember().count());
                anonymize(p, level + 1, finalPartitions);
            }
        }
    }

    /**
     * Anonymizes partition.
     *
     * @param partition the partition
     * @param quasiColumns the quasi columns
     * @param nonQuasiColumns the non quasi columns
     * @param columnInformationList the column information list
     * @param categoricalSplitStrategy the categorical split strategy
     * @return the anonymize partition
     */
    public static Dataset<String> anonymizePartition(MondrianSparkPartition partition, final List<Integer> quasiColumns,
                                                     final List<Integer> nonQuasiColumns, List<ColumnInformation> columnInformationList,
                                                     CategoricalSplitStrategy categoricalSplitStrategy) {

        Dataset<String[]> input = partition.getMember();
        final List<String> middle = partition.getMiddle();

        return input.map((MapFunction<String[], String>) s -> {
            List<String> anonymizedRow = new ArrayList<>(s.length);

            for (String ignored : s) {
                anonymizedRow.add(null);
            }

            for (Integer quasiColumn : quasiColumns) {
                int quasiCol = quasiColumn;
                ColumnInformation columnInformation = columnInformationList.get(quasiCol);
                if (!columnInformation.isCategorical() || categoricalSplitStrategy == CategoricalSplitStrategy.HIERARCHY_BASED) {
                    anonymizedRow.set(quasiCol, middle.get(quasiCol));
                } else {
                    throw new RuntimeException("not implemented yet");
                }
            }

            for (Integer k : nonQuasiColumns) {
                anonymizedRow.set(k, s[k]);
            }

            try (StringWriter stringWriter = new StringWriter();
                 CSVPrinter writer = new CSVPrinter(stringWriter, CSVFormat.RFC4180.withDelimiter(',').withQuoteMode(QuoteMode.MINIMAL))) {
                writer.printRecord(anonymizedRow);
                return stringWriter.toString().trim();
            }
        }, Encoders.STRING());
    }

    private static Dataset<String> getAnonymizedDataset(List<MondrianSparkPartition> finalPartitions,
                                                        List<ColumnInformation> columnInformationList, CategoricalSplitStrategy categoricalSplitStrategy) {

        List<Integer> quasiColumns = AnonymizationUtils.getColumnsByType(columnInformationList, ColumnType.QUASI);
        List<Integer> nonQuasiColumns = Mondrian.getNonQuasiColumns(columnInformationList.size(), quasiColumns);

        Dataset<String> anonUnion = null;

        for (MondrianSparkPartition partition : finalPartitions) {
            Dataset<String> anonP = anonymizePartition(partition, quasiColumns, nonQuasiColumns, columnInformationList, categoricalSplitStrategy);
            if (anonUnion == null) {
                anonUnion = anonP;
            } else {
                anonUnion = anonUnion.union(anonP);
            }
        }

        return anonUnion;
    }

    /**
     * Performs run.
     *
     * @param confStream the conf stream
     * @param inputRDD the input RDD
     * @throws IOException if an I/O error occurs
     * @return the run
     */
    public static Dataset<String> run(InputStream confStream, Dataset<String> inputRDD) throws IOException, MisconfigurationException {
        AnonymizationOptions anonymizationOptions = new ObjectMapper().readValue(confStream, AnonymizationOptions.class);

        Dataset<String[]> inputParsed = inputRDD.map((MapFunction<String, String[]>) s -> {
            CSVParser parser = CSVParser.parse(s, CSVFormat.RFC4180.withDelimiter(','));
            CSVRecord csvRecord = parser.getRecords().get(0);

            String[] results = new String[csvRecord.size()];
            for (int i = 0; i < csvRecord.size(); i++) {
                results[i] = csvRecord.get(i);
            }
            return results;
        }, Encoders.javaSerialization(String[].class));

        List<String> middle = new ArrayList<>();
        List<Interval> width = new ArrayList<>();

        List<ColumnInformation> columnInformationList = anonymizationOptions.getColumnInformation();

        for (int i = 0; i < columnInformationList.size(); i++) {
            ColumnInformation columnInformation = columnInformationList.get(i);

            if (columnInformation.getColumnType() == ColumnType.QUASI) {
                if (!columnInformation.isCategorical()) {
                    Tuple3<Double, Double, Double> numericalInformation = MondrianSparkUtils.findMedian(
                            MondrianSparkUtils.extractValues(inputParsed, i, true));

                    double low = numericalInformation._1();
                    double max = numericalInformation._2();

                    columnInformationList.set(i, new NumericalRange(Arrays.asList(low, max), ColumnType.QUASI));

                    middle.add(MondrianPartition.generateMiddleKey(low, max));
                    width.add(new Interval(low, max, numericalInformation._3()));
                } else {
                    CategoricalInformation categoricalInformation = (CategoricalInformation) columnInformation;
                    String topTerm = categoricalInformation.getHierarchy().getTopTerm();
                    middle.add(topTerm.toUpperCase());
                    width.add(new Interval(0d, MondrianSparkUtils.calculateCardinality(inputParsed, i)));
                }
            } else {
                middle.add(null);
                width.add(null);
            }
        }

        CategoricalSplitStrategy categoricalSplitStrategy = CategoricalSplitStrategy.ORDER_BASED;
        List<MondrianSparkPartition> finalPartitions = new ArrayList<>();
        anonymize(new MondrianSparkPartition(inputParsed, middle, width, anonymizationOptions.getColumnInformation(),
                anonymizationOptions.getPrivacyConstraints(), categoricalSplitStrategy), 0, finalPartitions);

        return getAnonymizedDataset(finalPartitions, anonymizationOptions.getColumnInformation(), categoricalSplitStrategy);
    }
}
