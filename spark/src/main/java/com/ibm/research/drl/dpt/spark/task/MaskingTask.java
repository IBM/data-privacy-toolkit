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

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ibm.research.drl.dpt.configuration.ConfigurationManager;
import com.ibm.research.drl.dpt.configuration.DataMaskingTarget;
import com.ibm.research.drl.dpt.providers.ProviderType;
import com.ibm.research.drl.dpt.providers.masking.MaskingProvider;
import com.ibm.research.drl.dpt.providers.masking.MaskingProviderFactory;
import com.ibm.research.drl.dpt.schema.FieldRelationship;
import com.ibm.research.drl.dpt.schema.RelationshipOperand;
import com.ibm.research.drl.dpt.spark.dataset.reference.DatasetReference;
import com.ibm.research.drl.dpt.spark.task.option.MaskingOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.apache.spark.sql.Column;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.expressions.UserDefinedFunction;
import org.apache.spark.sql.functions;
import org.apache.spark.sql.types.DataType;
import org.apache.spark.sql.types.DataTypes;
import org.apache.spark.sql.types.StructType;

import java.util.ArrayDeque;
import java.util.UUID;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static org.apache.spark.sql.functions.lit;

/** The masking task. */
public class MaskingTask extends SparkTaskToExecute {
    private static final Logger logger = LoggerFactory.getLogger(MaskingTask.class);
    private static final String[] PREFIX = {
            "___",
            "###",
            "PREFIX_",
            UUID.randomUUID().toString().substring(0, 5)
    };
    /** The task options. */
    private final MaskingOptions taskOptions;

    /**
     * Constructs a MaskingTask.
     *
     * @param task the task
     * @param inputOptions the input options
     * @param outputOptions the output options
     * @param taskOptions the task options
     */
    @JsonCreator
    public MaskingTask(
            @JsonProperty("task") String task,
            @JsonProperty("inputOptions") DatasetReference inputOptions,
            @JsonProperty("outputOptions") DatasetReference outputOptions,
            @JsonProperty("taskOptions") MaskingOptions taskOptions) {
        super(task, inputOptions, outputOptions);
        this.taskOptions = taskOptions;
    }

    @Override
    public Dataset<Row> process(Dataset<Row> dataset) {
        final MaskingProviderFactory factory = buildMaskingProviderFactory();

        final Queue<String> fieldsToMask = new ArrayDeque<>(this.taskOptions.getToBeMasked().keySet());

        final String prefix = findPrefix(dataset.columns());

        dataset = expandDatasetWithFieldsToPreserve(dataset, prefix);

        final Collection<String> fieldsToSuppress = getFieldsToSuppress(this.taskOptions.getToBeMasked());
        final Set<String> alreadyMaskedFields = new HashSet<>();

        while (! fieldsToMask.isEmpty()) {
            String fieldName = Objects.requireNonNull(fieldsToMask.poll());

            if (requiresOtherField(fieldName, alreadyMaskedFields)) {
                logger.trace("Delaying processing of " + fieldName);

                fieldsToMask.add(fieldName);

                continue;
            }

            dataset = maskField(dataset, fieldName, factory, prefix);

            alreadyMaskedFields.add(fieldName);
        }

        return suppressFields(dataset, fieldsToSuppress, prefix);
    }

    private Dataset<Row> expandDatasetWithFieldsToPreserve(Dataset<Row> dataset, String prefix) {
        final Collection<String> requiresOriginal = findFieldsMaskedButAlsoRequiredAsOriginal(dataset.columns(), this.taskOptions.getToBeMasked(), this.taskOptions.getPredefinedRelationships());

        for (String requiredOriginal : requiresOriginal) {
            dataset = dataset.withColumn(prefix + requiredOriginal, dataset.col(requiredOriginal));
        }

        return dataset;
    }

    private Collection<String> findFieldsMaskedButAlsoRequiredAsOriginal(String[] columnNames, Map<String, DataMaskingTarget> columnToBeMasked, Map<String, FieldRelationship> relationships) {
        final Set<String> operands = relationships.values().stream()
                .map(FieldRelationship::getOperands)
                .flatMap(Arrays::stream)
                .map(RelationshipOperand::getName)
                .collect(Collectors.toSet());

        return Arrays.stream(columnNames).filter(columnToBeMasked::containsKey)
                .filter(operands::contains)
                .toList();
    }

    private String findPrefix(String[] columnNames) {
        Set<String> names = new HashSet<>(Arrays.asList(columnNames));

        for (String prefix : MaskingTask.PREFIX) {
            boolean good = true;

            for (String columnName : columnNames) {
                if (columnName.startsWith(prefix) || names.contains(prefix + columnName)) {
                    good = false;
                    break;
                }
            }

            if (good) {
                return prefix;
            }
        }

        throw new RuntimeException("Unable to find a good candidate as prefix");
    }

    private MaskingProviderFactory buildMaskingProviderFactory() {
        final ConfigurationManager configurationManager = ConfigurationManager.load(this.taskOptions.getMaskingProvidersConfig());
        return new MaskingProviderFactory(configurationManager, this.taskOptions.getToBeMasked());
    }

    private Dataset<Row> maskField(Dataset<Row> dataset, String fieldName, MaskingProviderFactory factory, String prefix) {
        final DataMaskingTarget target = this.taskOptions.getToBeMasked().get(fieldName);
        final MaskingProvider provider = factory.get(fieldName, target.getProviderType());
        final DataType targetDataType = retrieveDatatype(dataset.schema(), fieldName);
        final FieldRelationship relationship = taskOptions.getPredefinedRelationships().get(fieldName);

        if (relationship == null) {
            UserDefinedFunction maskUdf = functions.udf((String s) -> provider.mask(s), DataTypes.StringType);

            return dataset.withColumn(target.getTargetPath(),
                    maskUdf.apply(
                            dataset.col(fieldName).cast(DataTypes.StringType)
                    ).cast(targetDataType));
        } else {
            String operandFieldName = relationship.getOperands()[0].getName();
            String operandFieldPreservedValueName = prefix + operandFieldName;

            return switch (relationship.getRelationshipType()) {
                case KEY -> {
                    UserDefinedFunction keyedUdf = functions.udf((String a, String b) -> provider.maskWithKey(a, b), DataTypes.StringType);
                    yield dataset.withColumn(target.getTargetPath(),
                            keyedUdf.apply(
                                    dataset.col(fieldName).cast(DataTypes.StringType),
                                    dataset.col(operandFieldPreservedValueName).cast(DataTypes.StringType)
                            ).cast(targetDataType));
                }
                case DISTANCE -> {
                    UserDefinedFunction distanceUdf = functions.udf((String a, String b, String c) -> provider.maskDistance(a, b, c), DataTypes.StringType);
                    yield dataset.withColumn(target.getTargetPath(),
                            distanceUdf.apply(
                                    dataset.col(fieldName).cast(DataTypes.StringType),
                                    dataset.col(operandFieldPreservedValueName).cast(DataTypes.StringType),
                                    dataset.col(operandFieldName).cast(DataTypes.StringType)
                            ).cast(targetDataType));
                }
                case EQUALS -> {
                    UserDefinedFunction equalUdf = functions.udf((String a, String b) -> provider.maskEqual(a, b), DataTypes.StringType);
                    yield dataset.withColumn(target.getTargetPath(),
                            equalUdf.apply(
                                    dataset.col(fieldName).cast(DataTypes.StringType),
                                    dataset.col(operandFieldName).cast(DataTypes.StringType)
                            ).cast(targetDataType));
                }
                case GREATER -> {
                    UserDefinedFunction greaterUdf = functions.udf((String a, String b, String c) -> provider.maskGreater(a, b, c), DataTypes.StringType);
                    yield dataset.withColumn(target.getTargetPath(),
                            greaterUdf.apply(
                                    dataset.col(fieldName).cast(DataTypes.StringType),
                                    dataset.col(operandFieldName).cast(DataTypes.StringType),
                                    dataset.col(operandFieldPreservedValueName).cast(DataTypes.StringType)
                            ).cast(targetDataType));
                }
                case LESS -> {
                    UserDefinedFunction lesserUdf = functions.udf((String a, String b, String c) -> provider.maskLess(a, b, c), DataTypes.StringType);
                    yield dataset.withColumn(target.getTargetPath(),
                            lesserUdf.apply(
                                    dataset.col(fieldName).cast(DataTypes.StringType),
                                    dataset.col(operandFieldName).cast(DataTypes.StringType),
                                    dataset.col(operandFieldPreservedValueName).cast(DataTypes.StringType)
                            ).cast(targetDataType));
                }
                case LINKED -> {
                    UserDefinedFunction linkedUdf = functions.udf((String a, String b, ProviderType t) -> provider.maskLinked(a, b, t), DataTypes.StringType);
                    yield dataset.withColumn(target.getTargetPath(),
                            linkedUdf.apply(
                                    dataset.col(fieldName).cast(DataTypes.StringType),
                                    dataset.col(operandFieldName).cast(DataTypes.StringType),
                                    lit(relationship.getOperands()[0].getType())
                            ).cast(targetDataType));
                }
                case RATIO -> {
                    UserDefinedFunction ratioUdf = functions.udf((String a, String b, String c) -> provider.maskWithRatio(a, b, c), DataTypes.StringType);
                    yield dataset.withColumn(target.getTargetPath(),
                            ratioUdf.apply(
                                    dataset.col(fieldName).cast(DataTypes.StringType),
                                    dataset.col(operandFieldName).cast(DataTypes.StringType),
                                    dataset.col(operandFieldPreservedValueName).cast(DataTypes.StringType)
                            ).cast(targetDataType));
                }
                default -> throw new UnsupportedOperationException();
            };
        }
    }

    private DataType retrieveDatatype(StructType schema, String fieldName) {
        return schema.fields()[
                schema.fieldIndex(fieldName)
                ].dataType();
    }

    private Dataset<Row> suppressFields(Dataset<Row> dataset, Collection<String> fieldsToSuppress, String prefix) {
        return dataset.select(
                findRemainingColumnNames(dataset.columns(), fieldsToSuppress, prefix)
        );
    }

    private Column[] findRemainingColumnNames(String[] columns, Collection<String> fieldsToSuppress, String prefix) {
        return Arrays.stream(columns).filter(
                ((Predicate<String>) fieldsToSuppress::contains).or(v -> v.startsWith(prefix)).negate()
        ).map(functions::col).toArray(Column[]::new);
    }

    private Collection<String> getFieldsToSuppress(Map<String, DataMaskingTarget> maskingTargets) {
        return maskingTargets.entrySet().stream()
                .filter(e -> e.getValue().getProviderType().equals(ProviderType.SUPPRESS_FIELD))
                .map(Map.Entry::getKey)
                .toList();
    }

    private boolean requiresOtherField(String fieldsToMask, Collection<String> alreadyMaskedFields) {
        FieldRelationship fieldRelationship = this.taskOptions.getPredefinedRelationships().get(fieldsToMask);

        if (fieldRelationship != null) {
            for (RelationshipOperand operand : fieldRelationship.getOperands()) {
                if (!alreadyMaskedFields.contains(operand.getName())) {
                    return true;
                }
            }
        }

        return false;
    }
}
