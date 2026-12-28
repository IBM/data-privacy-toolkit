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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibm.research.drl.dpt.anonymization.hierarchies.GeneralizationHierarchy;
import com.ibm.research.drl.dpt.spark.utils.SparkUtils;
import org.apache.commons.cli.*;
import org.apache.commons.lang3.ArrayUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.apache.spark.api.java.function.MapFunction;
import org.apache.spark.sql.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static org.apache.spark.sql.functions.*;


/** Dataset linking risk estimator. */
public class DatasetLinkingRiskEstimator {
    private static final Logger logger = LoggerFactory.getLogger(DatasetLinkingRiskEstimator.class);
    private static final String RISK_LABEL = "___RISK___";
    private static final String COUNT_COLUMN = "__COUNT__";
    private static final String COUNT_DEMOGRAPHIC = "__COUNT_DEMOGRAPHIC__";
    private final Dataset<Row> knowledgeBase;
    
    
    /**
     * Entry point of DatasetLinkingRiskEstimator: runs it from the command line arguments.
     *
     * @param args the command line arguments
     * @throws IOException if an I/O error occurs
     */
    public static void main(String[] args) throws IOException {
        Options options = SparkUtils.buildCommonCommandLineOptions();
        options.addOption("basePath", true, "Base path for reading partitioned data");

        try {
            CommandLineParser parser = new DefaultParser();
            CommandLine cmd = parser.parse(options, args);

            DatasetLinkingOptions configuration =
                    SparkUtils.deserializeConfiguration(cmd.getOptionValue("c"), DatasetLinkingOptions.class);

            logger.info("input: " + cmd.getOptionValue("i"));
            logger.info("output: " + cmd.getOptionValue("o"));
            logger.info("configuration file: " + (new ObjectMapper()).writeValueAsString(configuration));
            
            SparkSession sparkSession = SparkUtils.createSparkSession("Dataset Linking");

            String basePath = cmd.hasOption("basePath") ? cmd.getOptionValue("basePath") : null;
            Dataset<Row> dataset = SparkUtils.createDataset(sparkSession, cmd.getOptionValue("i"), 
                    configuration.getInputFormat(), configuration.getInputDatasetOptions(), basePath);
            
            Dataset<Row> knowledgeBase = SparkUtils.createDataset(sparkSession, configuration.getTarget(),
                    configuration.getTargetFormat(), configuration.getTargetDatasetOptions());
            
            
            DatasetLinkingRiskEstimator riskEstimator = new DatasetLinkingRiskEstimator(knowledgeBase);
            
            riskEstimator.estimateLinkingRiskForAnonymized(dataset, configuration, cmd.getOptionValue("o"));
            
        } catch (ParseException e) {
            String header = "Dataset Linker\n\n";
            String footer = "\n";
            HelpFormatter formatter = new HelpFormatter();
            formatter.printHelp("DatasetLinker", header, options, footer, true);
            throw new RuntimeException("invalid arguments");
        }
    } 
    
    private DatasetLinkingRiskEstimator(Dataset<Row> knowledgeBase) {
        this.knowledgeBase = knowledgeBase;
    }

    /**
     * Counts anonymised columns.
     *
     * @param basicColumnInformation the basic column information
     * @return the count anonymised columns
     */
    protected static int countAnonymisedColumns(List<BasicColumnInformation> basicColumnInformation) {
        int count = 0;
        for(BasicColumnInformation bci: basicColumnInformation) {
            if (bci.isAnonymised()) {
                count++;
            }
        }
        
        return count;
    }
    
    /**
     * Performs estimate linking risk for anonymized.
     *
     * @param dataset the dataset
     * @param configuration the configuration
     * @param outputPath the output path
     */
    public void estimateLinkingRiskForAnonymized(Dataset<Row> dataset,
                                                                DatasetLinkingOptions configuration, String outputPath) {
        
        final List<BasicColumnInformation> basicColumnInformation = configuration.getColumnInformation();

        final Column[] groupByCondition = extractGroupByCondition(basicColumnInformation, dataset, false);
        Dataset<Row> classes = extractEquivalenceClasses(dataset, groupByCondition, COUNT_COLUMN);

        final Column[] groupByConditionKB = extractGroupByCondition(basicColumnInformation, this.knowledgeBase, true);
        Dataset<Row> knowledgeBaseClasses;
        
        if (configuration.isTargetAggregated()) {
            knowledgeBaseClasses = this.knowledgeBase.withColumnRenamed(configuration.getTargetCountColumn(), COUNT_DEMOGRAPHIC);
        }
        else {
            knowledgeBaseClasses = extractEquivalenceClasses(this.knowledgeBase, groupByConditionKB, COUNT_DEMOGRAPHIC);
        }
        
        logger.info("Extracted equivalence classes: #" + classes.count());

        List<List<Integer>> generalizationLevels = filterDistinctGeneralizationLevels(dataset, basicColumnInformation);

        logger.info("Extracted generalization levels: " + generalizationLevels.size());
        
        final int anonymizedColumnsCount = countAnonymisedColumns(basicColumnInformation);

        logger.info("Anonymized columns count " + anonymizedColumnsCount);
        
        generalizationLevels.forEach( generalizationLevel -> {
            Dataset<Row> glDataset = extractDataset(classes, generalizationLevel, anonymizedColumnsCount , basicColumnInformation);

            Dataset<Row> modifiedCensus = generalizeKnowledgeBase(knowledgeBaseClasses, generalizationLevel, basicColumnInformation);
            
            final Column joinCondition = extractJoinCondition(basicColumnInformation, glDataset, modifiedCensus);
            Dataset<Row> joint = modifiedCensus.join(glDataset, joinCondition);
           
            final Column[] groupByConditionInner = extractGroupByCondition(basicColumnInformation, glDataset, false);
            final Column[] groupByConditionForRisk = extractRiskGroupByCondition(groupByConditionInner);
            
            Dataset<Row> aggregated = joint.groupBy(groupByConditionForRisk).agg(sum(col(COUNT_DEMOGRAPHIC)).alias(COUNT_DEMOGRAPHIC));;
            Dataset<Row> risk = aggregated.select(col(COUNT_COLUMN), lit(1d).divide(col(COUNT_DEMOGRAPHIC)).alias(RISK_LABEL));

            risk.select(COUNT_COLUMN, RISK_LABEL).write().mode(SaveMode.Append).csv(outputPath);
        });
        
    }

    private Column[] extractRiskGroupByCondition(Column[] originalGroupByCondition) {
        Column[] riskGroupByCondition = Arrays.copyOf(originalGroupByCondition, originalGroupByCondition.length + 1);

        riskGroupByCondition[originalGroupByCondition.length] = col(COUNT_COLUMN);

        return riskGroupByCondition;
    }

    private static Dataset<Row> generalizeKnowledgeBase(
            Dataset<Row> knowledgeBase,
            List<Integer> generalizationLevel,
            List<BasicColumnInformation> basicColumnInformation
    ) {
        final String[] names = knowledgeBase.columns();

        // Build a list of (quasiIndex, level, target, hierarchy) for columns that need generalization
        List<int[]> genSpec = new ArrayList<>(); // [position, level]
        List<GeneralizationHierarchy> hierarchies = new ArrayList<>();

        int quasiIndex = 0;
        for (int i = 0; i < basicColumnInformation.size(); ++i) {
            final BasicColumnInformation bci = basicColumnInformation.get(i);
            if (!bci.isAnonymised()) continue;

            final int level = generalizationLevel.get(quasiIndex++);
            if (0 == level) continue;

            final String target = bci.getTarget();
            final GeneralizationHierarchy hierarchy = bci.getHierarchy();
            final int position = ArrayUtils.indexOf(names, target);
            if (position < 0) continue;

            genSpec.add(new int[]{position, level});
            hierarchies.add(hierarchy);
        }

        if (genSpec.isEmpty()) return knowledgeBase;

        return knowledgeBase.map((MapFunction<Row, Row>) row -> {
            Object[] o = new Object[row.length()];
            for (int i = 0; i < o.length; ++i) {
                o[i] = row.get(i);
            }
            for (int g = 0; g < genSpec.size(); g++) {
                int position = genSpec.get(g)[0];
                int level = genSpec.get(g)[1];
                GeneralizationHierarchy hierarchy = hierarchies.get(g);
                if (position < o.length && Objects.nonNull(o[position])) {
                    o[position] = hierarchy.encode(o[position].toString(), level, false);
                } else if (position >= o.length) {
                    logger.error(String.format("SOMETHING WENT WRONG! %s: %d >= %d", names[position], position, o.length));
                }
            }
            return RowFactory.create(o);
        }, Encoders.row(knowledgeBase.schema()));
    }

    /**
     * Extracts dataset.
     *
     * @param dataset the dataset
     * @param generalizationLevel the generalization level
     * @param generalizedColumnsCount the generalized columns count
     * @param basicColumnInformation the basic column information
     * @return the extract dataset
     */
    protected static Dataset<Row> extractDataset(
            Dataset<Row> dataset,
            List<Integer> generalizationLevel,
            int generalizedColumnsCount,
            List<BasicColumnInformation> basicColumnInformation) 
    {
        
        if (generalizedColumnsCount == 0) {
            return dataset;
        }
        
        return dataset.filter((Row row) -> {
            List<Integer> levels = new ArrayList<>();
            
            for(BasicColumnInformation bci: basicColumnInformation) {
                if (!bci.isAnonymised()) {
                    continue;
                }

                String name = bci.getName();
                final GeneralizationHierarchy hierarchy = bci.getHierarchy();
                String value = row.getString(row.fieldIndex(name));

                int level = hierarchy.getNodeLevel(value);
                levels.add(level);
            }
            
            return levels.equals(generalizationLevel);
        });
        
    }

    /**
     * Filters distinct generalization levels.
     *
     * @param anonymisedDataset the anonymised dataset
     * @param basicColumnInformation the basic column information
     * @return the filter distinct generalization levels
     */
    protected static List<List<Integer>> filterDistinctGeneralizationLevels(Dataset<Row> anonymisedDataset, 
                                                                   List<BasicColumnInformation> basicColumnInformation) {
        final int anonymizedColumnsCount = countAnonymisedColumns(basicColumnInformation);
      
        if (anonymizedColumnsCount == 0) {
            List<Integer> zeros = new ArrayList<>(basicColumnInformation.size());
            for(int i = 0; i < basicColumnInformation.size(); i++) {
                zeros.add(0);
            }
            return Arrays.asList(zeros);
        }
        
        List<String> uniqueLevelsAsString = anonymisedDataset.map((MapFunction<Row, String>) row -> {
            StringBuilder builder = new StringBuilder();

            for(BasicColumnInformation bci: basicColumnInformation) {
                if (!bci.isAnonymised()) {
                    continue;
                }

                String name = bci.getName();
                final GeneralizationHierarchy hierarchy = bci.getHierarchy();
                String value = row.getString(row.fieldIndex(name));

                int level = hierarchy.getNodeLevel(value);

                builder.append(level).append(":");
            }

            return builder.toString();
        }, Encoders.STRING()).distinct().collectAsList();
        
        List<List<Integer>> distinctLevels = new ArrayList<>();
        
        for(String levelS: uniqueLevelsAsString) {
            List<Integer> levels = convertToList(levelS);
            distinctLevels.add(levels);
        }
        
        return distinctLevels;
    }

    /**
     * Converts to list.
     *
     * @param levelS the level S
     * @return the convert to list
     */
    protected static List<Integer> convertToList(String levelS) {
        List<Integer> results = new ArrayList<>();

        for(String token: levelS.split(":")) {
            results.add(Integer.valueOf(token));
        }
        
        return results;
    }

    private Column extractJoinCondition(List<BasicColumnInformation> basicColumnInformation, Dataset<Row> dataset, Dataset<Row> kb) {
        return basicColumnInformation.stream().map( bci -> {
            String name = bci.getName();
            String target = bci.getTarget();

            if (null == target) return null;

            return kb.col(target).equalTo(dataset.col(name));
        }).filter(Objects::nonNull).reduce(Column::and).orElseThrow(RuntimeException::new);
    }


    private Column[] extractGroupByCondition(List<BasicColumnInformation> basicColumnInformation, Dataset<Row> dataset, boolean useTargetName) {
        
        Column[] condition = new Column[basicColumnInformation.size()];
        
        for(int i = 0; i < basicColumnInformation.size(); i++) {
            BasicColumnInformation bci = basicColumnInformation.get(i);
            String name = useTargetName ? bci.getTarget() : bci.getName();
            condition[i] = dataset.col(name);    
        }
        
        return condition;
    }

    private Dataset<Row> extractEquivalenceClasses(Dataset<Row> dataset, Column[] groupByCondition, String countColumnName) {
        return dataset.groupBy(groupByCondition).agg(count("*").alias(countColumnName));
    }
}
