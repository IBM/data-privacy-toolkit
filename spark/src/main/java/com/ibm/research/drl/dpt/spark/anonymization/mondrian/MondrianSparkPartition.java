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

import com.ibm.research.drl.dpt.anonymization.*;
import com.ibm.research.drl.dpt.anonymization.hierarchies.MaterializedHierarchy;
import com.ibm.research.drl.dpt.anonymization.mondrian.CategoricalSplitStrategy;
import com.ibm.research.drl.dpt.anonymization.mondrian.Interval;
import com.ibm.research.drl.dpt.anonymization.mondrian.Mondrian;
import org.apache.spark.api.java.function.FilterFunction;
import org.apache.spark.api.java.function.MapFunction;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Encoders;
import com.ibm.research.drl.dpt.spark.utils.SparkEncoders;
import scala.Tuple2;
import scala.Tuple4;

import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Mondrian spark partition. */
public class MondrianSparkPartition implements Serializable {

    /** The member. */
    private final Dataset<String[]> member;
    /** The middle. */
    private final List<String> middle;
    /** The width. */
    private final List<Interval> width;
    /** The allow. */
    private final int[] allow;
    /** The qi len. */
    private final int qiLen;
    /** The column information list. */
    private final List<ColumnInformation> columnInformationList;
    /** The quasi columns. */
    private final List<Integer> quasiColumns;
    /** The non quasi columns. */
    private final List<Integer> nonQuasiColumns;
    /** The sensitive columns. */
    private final List<Integer> sensitiveColumns;
    /** The privacy constraints. */
    private final List<PrivacyConstraint> privacyConstraints;
    /** The is anon. */
    private boolean isAnon;
    /** The categorical split strategy. */
    private final CategoricalSplitStrategy categoricalSplitStrategy;
    /** The privacy metrics. */
    private final List<PrivacyMetric> privacyMetrics;
    /** The privacy constraints content requirements. */
    private final int privacyConstraintsContentRequirements;

    /**
     * Returns whether splittable.
     *
     * @return whether splittable
     */
    public boolean isSplittable() {
        int sum = 0;
        for (int anAllow : allow) {
            sum += anAllow;
        }
        return sum != 0;
    }

    /**
     * Returns the member.
     *
     * @return the member
     */
    public Dataset<String[]> getMember() {
        return this.member;
    }

    /**
     * Returns whether anonymous.
     *
     * @return whether anonymous
     */
    public boolean isAnonymous() {
        return isAnon;
    }

    /**
     * Sets the anonymous.
     *
     * @param value the value
     */
    public void setAnonymous(boolean value) {
        this.isAnon = value;
    }

    /**
     * Returns the middle.
     *
     * @return the middle
     */
    public List<String> getMiddle() {
        return middle;
    }

    /**
     * Performs size.
     *
     * @return the size
     */
    public long size() {
        return member.count();
    }

    /**
     * Performs disallow.
     *
     * @param quasiIndex the quasi index
     */
    public void disallow(int quasiIndex) {
        allow[quasiIndex] = 0;
    }

    /**
     * Performs length.
     *
     * @return the length
     */
    public long length() {
        return this.member.count();
    }

    private boolean checkConstraints(PrivacyMetric metric) {
        for (PrivacyConstraint privacyConstraint : privacyConstraints) {
            if (!privacyConstraint.check(metric)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Generates middle key.
     *
     * @param low the low
     * @param high the high
     * @return the generate middle key
     */
    public static String generateMiddleKey(double low, double high) {
        if (low == high) {
            return Double.toString(low);
        }
        return low + "-" + high;
    }

    private List<PrivacyMetric> createMapToPair(String[] s, List<ColumnInformation> columnInformationList,
                                                List<PrivacyMetric> privacyMetrics, List<Integer> quasiColumns,
                                                List<Integer> sensitiveColumns, int privacyConstraintsContentRequirements) throws IOException {
        List<String> sensitiveValues;

        if (privacyConstraintsContentRequirements == ContentRequirements.NONE) {
            sensitiveValues = Collections.emptyList();
        } else {
            sensitiveValues = new ArrayList<>();
            for (Integer sensitiveColumn : sensitiveColumns) {
                sensitiveValues.add(s[sensitiveColumn]);
            }
        }

        List<PrivacyMetric> metrics = new ArrayList<>();
        for (PrivacyMetric metric : privacyMetrics) {
            metrics.add(metric.getInstance(sensitiveValues));
        }

        return metrics;
    }

    private boolean checkPartitionForConstraints(Dataset<String[]> input) {
        List<PrivacyMetric> metrics = input
                .map((MapFunction<String[], List<PrivacyMetric>>) s ->
                        createMapToPair(s, columnInformationList, privacyMetrics, quasiColumns, sensitiveColumns, privacyConstraintsContentRequirements),
                        SparkEncoders.javaSerOf(List.class))
                .reduce((org.apache.spark.api.java.function.ReduceFunction<List<PrivacyMetric>>) (p1, p2) -> {
                    for (int i = 0; i < p1.size(); i++) {
                        PrivacyMetric m1 = p1.get(i);
                        PrivacyMetric m2 = p2.get(i);
                        m1.update(m2);
                    }
                    return p1;
                });

        for (int i = 0; i < privacyConstraints.size(); i++) {
            PrivacyMetric metric = metrics.get(i);
            if (!privacyConstraints.get(i).check(metric)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Splits numerical mondrian like.
     *
     * @param quasiIndex the quasi index
     * @param level the level
     * @return the split numerical mondrian like
     */
    public List<MondrianSparkPartition> splitNumericalMondrianLike(int quasiIndex, int level) {
        int columnIndex = this.quasiColumns.get(quasiIndex);

        List<PrivacyMetric> privacyMetrics = new ArrayList<>();
        for (PrivacyConstraint constraint : privacyConstraints) {
            privacyMetrics.add(constraint.getMetricInstance());
        }

        List<Tuple2<String, List<PrivacyMetric>>> valueMetricPairs = this.member
                .map((MapFunction<String[], Tuple2<String, List<PrivacyMetric>>>) record -> {
                    String value = record[columnIndex];
                    List<PrivacyMetric> pMetrics = createMapToPair(record, columnInformationList, privacyMetrics, quasiColumns, sensitiveColumns, privacyConstraintsContentRequirements);
                    return new Tuple2<>(value, pMetrics);
                }, SparkEncoders.javaSerOf(Tuple2.class))
                .groupByKey((MapFunction<Tuple2<String, List<PrivacyMetric>>, String>) Tuple2::_1, Encoders.STRING())
                .reduceGroups((org.apache.spark.api.java.function.ReduceFunction<Tuple2<String, List<PrivacyMetric>>>) (p1, p2) -> {
                    for (int i = 0; i < p1._2().size(); i++) {
                        p1._2().get(i).update(p2._2().get(i));
                    }
                    return p1;
                })
                .map((MapFunction<Tuple2<String, Tuple2<String, List<PrivacyMetric>>>, Tuple2<String, List<PrivacyMetric>>>) kv -> kv._2(),
                        SparkEncoders.javaSerOf(Tuple2.class))
                .sort(org.apache.spark.sql.functions.col("value"))
                .collectAsList();

        return null;
    }

    /**
     * Splits numerical.
     *
     * @param quasiIndex the quasi index
     * @param level the level
     * @return the split numerical
     */
    public List<MondrianSparkPartition> splitNumerical(int quasiIndex, int level) {
        int columnIndex = this.quasiColumns.get(quasiIndex);

        Interval partitionWidthInfo = width.get(columnIndex);

        double median = partitionWidthInfo.getMedian();

        middle.set(columnIndex, generateMiddleKey(partitionWidthInfo.getLow(), partitionWidthInfo.getHigh()));
        width.set(columnIndex, new Interval(partitionWidthInfo.getLow(), partitionWidthInfo.getHigh(), median));

        Tuple2<Tuple4<Dataset<String[]>, Double, Double, Double>, Tuple4<Dataset<String[]>, Double, Double, Double>> subPartitions =
                MondrianSparkUtils.splitNumericalByMedian(this.member, columnIndex, median);

        if (subPartitions._1._1().isEmpty() || subPartitions._2._1().isEmpty()) {
            return Collections.emptyList();
        }

        if (!checkPartitionForConstraints(subPartitions._1._1()) || !checkPartitionForConstraints(subPartitions._2._1())) {
            return Collections.emptyList();
        }

        subPartitions._1._1().cache();
        subPartitions._2._1().cache();
        this.member.unpersist();

        double leftMin = subPartitions._1._2();
        double leftMax = subPartitions._1._3();
        double leftMedian = subPartitions._1._4();

        double rightMin = subPartitions._2._2();
        double rightMax = subPartitions._2._3();
        double rightMedian = subPartitions._2._4();

        List<String> leftMiddle = new ArrayList<>(middle);
        leftMiddle.set(columnIndex, generateMiddleKey(leftMin, leftMax));

        List<String> rightMiddle = new ArrayList<>(middle);
        rightMiddle.set(columnIndex, generateMiddleKey(rightMin, rightMax));

        List<Interval> leftWidth = copyList(width);
        leftWidth.set(columnIndex, new Interval(leftMin, leftMax, leftMedian));

        List<Interval> rightWidth = copyList(width);
        rightWidth.set(columnIndex, new Interval(rightMin, rightMax, rightMedian));

        MondrianSparkPartition lhs = new MondrianSparkPartition(subPartitions._1._1(), leftMiddle, leftWidth, columnInformationList, privacyConstraints, categoricalSplitStrategy);
        MondrianSparkPartition rhs = new MondrianSparkPartition(subPartitions._2._1(), rightMiddle, rightWidth, columnInformationList, privacyConstraints, categoricalSplitStrategy);

        return Arrays.asList(lhs, rhs);
    }

    private List<Interval> copyList(List<Interval> w) {
        List<Interval> newList = new ArrayList<>(w.size());
        for (Interval interval : w) {
            if (interval == null) {
                newList.add(null);
            } else {
                newList.add(interval.clone());
            }
        }
        return newList;
    }

    private List<MondrianSparkPartition> splitCategorical(int quasiIndex, int level) {
        switch (categoricalSplitStrategy) {
            case ORDER_BASED:
                return splitCategoricalOrderBased(quasiIndex, level);
            case HIERARCHY_BASED:
            default:
                return splitCategoricalHierarchyBased(quasiIndex);
        }
    }

    private List<MondrianSparkPartition> splitCategoricalOrderBased(int quasiIndex, int level) {
        int columnIndex = this.quasiColumns.get(quasiIndex);
        MaterializedHierarchy materializedHierarchy = (MaterializedHierarchy)
                ((CategoricalInformation) this.columnInformationList.get(columnIndex)).getHierarchy();

        Dataset<Double> categoricalIndices = MondrianSparkUtils.extractCategoricalIndices(this.member, columnIndex, materializedHierarchy);
        categoricalIndices = categoricalIndices.sort(org.apache.spark.sql.functions.col("value").asc());

        double median = MondrianSparkUtils.findMedian(categoricalIndices)._3();

        Tuple2<Tuple4<Dataset<String[]>, Double, Double, Double>, Tuple4<Dataset<String[]>, Double, Double, Double>> subPartitions =
                MondrianSparkUtils.splitCategoricalByOrder(this.member, columnIndex, median, materializedHierarchy);

        if (subPartitions._1._1().isEmpty() || subPartitions._2._1().isEmpty()) {
            return Collections.emptyList();
        }

        if (!checkPartitionForConstraints(subPartitions._1._1()) || !checkPartitionForConstraints(subPartitions._2._1())) {
            return Collections.emptyList();
        }

        double leftMin = subPartitions._1._2();
        double leftMax = subPartitions._1._3();

        double rightMin = subPartitions._2._2();
        double rightMax = subPartitions._2._3();

        List<String> leftMiddle = new ArrayList<>(middle);
        leftMiddle.set(columnIndex, null);

        List<String> rightMiddle = new ArrayList<>(middle);
        rightMiddle.set(columnIndex, null);

        List<Interval> leftWidth = copyList(width);
        leftWidth.set(columnIndex, new Interval(leftMin, leftMax));

        List<Interval> rightWidth = copyList(width);
        rightWidth.set(columnIndex, new Interval(rightMin, rightMax));

        MondrianSparkPartition lhs = new MondrianSparkPartition(subPartitions._1._1(), leftMiddle, leftWidth, columnInformationList, privacyConstraints, categoricalSplitStrategy);
        MondrianSparkPartition rhs = new MondrianSparkPartition(subPartitions._2._1(), rightMiddle, rightWidth, columnInformationList, privacyConstraints, categoricalSplitStrategy);

        return Arrays.asList(lhs, rhs);
    }

    private List<MondrianSparkPartition> splitCategoricalHierarchyBased(int quasiIndex) {
        throw new RuntimeException("not implemented yet");
    }

    /**
     * Performs split.
     *
     * @param quasiIndex the quasi index
     * @param level the level
     * @return the split
     */
    public List<MondrianSparkPartition> split(int quasiIndex, int level) {
        ColumnInformation columnInformation = columnInformationList.get(this.quasiColumns.get(quasiIndex));

        if (!columnInformation.isCategorical()) {
            return splitNumerical(quasiIndex, level);
        } else {
            return splitCategorical(quasiIndex, level);
        }
    }

    /**
     * Returns the normalized width.
     *
     * @param columnIndex the column index
     * @return the normalized width
     */
    public double getNormalizedWidth(int columnIndex) {
        ColumnInformation columnInformation = columnInformationList.get(columnIndex);
        double dividend;

        if (columnInformation.isCategorical()) {
            CategoricalInformation categoricalInformation = (CategoricalInformation) columnInformation;
            String topTerm = categoricalInformation.getHierarchy().getTopTerm();
            dividend = ((MaterializedHierarchy) categoricalInformation.getHierarchy()).getNode(topTerm).length();
        } else {
            NumericalRange numericalInformation = (NumericalRange) columnInformation;
            dividend = numericalInformation.getRange();
        }

        return width.get(columnIndex).getRange() / dividend;
    }

    /**
     * Performs choose dimension.
     *
     * @return the choose dimension
     */
    public int chooseDimension() {
        int maxWidth = -1;
        int maxDim = -1;

        for (int i = 0; i < qiLen; i++) {
            if (allow[i] == 0) {
                continue;
            }

            int normalizedWidth = (int) getNormalizedWidth(this.quasiColumns.get(i));
            if (normalizedWidth > maxWidth) {
                maxWidth = normalizedWidth;
                maxDim = i;
            }
        }

        if (maxWidth > 1) {
            throw new RuntimeException("maxWidth > 1");
        }

        if (maxDim == -1) {
            throw new RuntimeException("maxDim == -1");
        }

        return maxDim;
    }

    /**
     * Constructs a MondrianSparkPartition.
     *
     * @param data the data
     * @param middle the middle
     * @param width the width
     * @param columnInformationList the column information list
     * @param privacyConstraints the privacy constraints
     * @param categoricalSplitStrategy the categorical split strategy
     */
    public MondrianSparkPartition(Dataset<String[]> data, List<String> middle, List<Interval> width,
                                  List<ColumnInformation> columnInformationList,
                                  List<PrivacyConstraint> privacyConstraints, CategoricalSplitStrategy categoricalSplitStrategy) {
        this.member = data;
        this.middle = middle;
        this.width = width;
        this.quasiColumns = AnonymizationUtils.getColumnsByType(columnInformationList, ColumnType.QUASI);
        this.nonQuasiColumns = Mondrian.getNonQuasiColumns(columnInformationList.size(), this.quasiColumns);
        this.sensitiveColumns = AnonymizationUtils.getColumnsByType(columnInformationList, ColumnType.SENSITIVE);

        this.qiLen = quasiColumns.size();
        this.columnInformationList = columnInformationList;
        this.privacyConstraints = privacyConstraints;
        this.categoricalSplitStrategy = categoricalSplitStrategy;
        this.privacyConstraintsContentRequirements = AnonymizationUtils.buildPrivacyConstraintContentRequirements(privacyConstraints);

        this.allow = new int[qiLen];
        Arrays.fill(allow, 1);

        this.privacyMetrics = new ArrayList<>();
        for (PrivacyConstraint constraint : privacyConstraints) {
            this.privacyMetrics.add(constraint.getMetricInstance());
        }
    }
}
