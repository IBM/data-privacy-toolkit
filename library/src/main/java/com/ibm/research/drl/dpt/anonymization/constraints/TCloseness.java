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
package com.ibm.research.drl.dpt.anonymization.constraints;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ibm.research.drl.dpt.anonymization.CategoricalInformation;
import com.ibm.research.drl.dpt.anonymization.ColumnInformation;
import com.ibm.research.drl.dpt.anonymization.ColumnType;
import com.ibm.research.drl.dpt.anonymization.ContentRequirements;
import com.ibm.research.drl.dpt.anonymization.NumericalRange;
import com.ibm.research.drl.dpt.anonymization.Partition;
import com.ibm.research.drl.dpt.anonymization.PrivacyConstraint;
import com.ibm.research.drl.dpt.anonymization.PrivacyMetric;
import com.ibm.research.drl.dpt.datasets.IPVDataset;
import com.ibm.research.drl.dpt.util.Histogram;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Privacy constraint enforcing t-closeness: the distribution of sensitive values in each partition must be close to the global distribution. */
public class TCloseness implements PrivacyConstraint {

    /** The maximum permitted distance between partition and global distributions. */
    private final double t;

    /** Column information list, set during {@link #initialize}. */
    private List<ColumnInformation> columnInformationList;
    /** Per-column global frequency histograms for numerical sensitive columns. */
    private List<Histogram<Double>> histograms;
    /** Per-column global frequency histograms for categorical sensitive columns. */
    private List<Histogram<String>> categoricalHistograms;
    /** Per-column sorted lists of all values for numerical sensitive columns. */
    private List<List<Double>> totalOrdered;
    /** Total record count, set during {@link #initialize}. */
    private Long totalCount;

    /**
     * Computes the order-based Earth-mover distance between the partition and global distributions.
     *
     * @param partitionValues  the sensitive values in the partition
     * @param totalOrdered     globally ordered list of sensitive values
     * @param totalHistogram   frequency histogram for the global distribution
     * @param totalCount       total record count in the global dataset
     * @return the order-based distance
     */
    public static double orderBasedDistance(List<Double> partitionValues, List<Double> totalOrdered,
                                            Histogram<Double> totalHistogram, long totalCount) {

        double sum = 0.0;
        double distance = 0.0;

        // the ordered distance is defined over the distinct values of the attribute;
        // with a single distinct value both distributions are the same point mass
        if (totalOrdered.size() <= 1) {
            return 0.0;
        }

        Histogram<Double> partitionHistogram = Histogram.createHistogram(partitionValues);
        long partitionCount = partitionValues.size();

        for (Double q : totalOrdered) {

            double qFreq = (double) totalHistogram.get(q) / (double) totalCount;
            double pFreq = (double) partitionHistogram.getOrDefault(q, 0L) / (double) partitionCount;

            sum += (pFreq - qFreq);
            distance += Math.abs(sum);
        }

        return distance / (double) (totalOrdered.size() - 1);
    }

    /**
     * Computes the equal (variational) distance between the partition and global categorical distributions.
     *
     * @param partitionValues the categorical sensitive values in the partition
     * @param totalHistogram  frequency histogram for the global distribution
     * @param totalCount      total record count in the global dataset
     * @return the equal distance
     */
    public static double equalDistance(List<String> partitionValues, Histogram<String> totalHistogram, long totalCount) {

        double sum = 0.0;

        Histogram<String> partitionHistogram = Histogram.createHistogram(partitionValues);
        int partitionSize = partitionValues.size();

        for (Map.Entry<String, Long> entry : totalHistogram.entrySet()) {
            String key = entry.getKey();
            Long count = entry.getValue();
            double qFreq = (double) count / (double) totalCount;
            double pFreq = (double) partitionHistogram.getOrDefault(key, 0L) / (double) partitionSize;

            sum += Math.abs(pFreq - qFreq);
        }

        return sum / 2.0;
    }

    /**
     * Constructs a TCloseness constraint.
     *
     * @param t the maximum permitted distance between partition and global distributions
     */
    @JsonCreator
    public TCloseness(
            @JsonProperty("t") double t
    ) {
        this.t = t;
    }

    /**
     * Returns the t threshold.
     *
     * @return t
     */
    public double getT() {
        return t;
    }

    @Override
    public void initialize(IPVDataset dataset, List<ColumnInformation> columnInformationList) {
        this.columnInformationList = columnInformationList;
        this.totalCount = (long) dataset.getNumberOfRows();

        this.histograms = new ArrayList<>();
        this.categoricalHistograms = new ArrayList<>();
        this.totalOrdered = new ArrayList<>();

        initializeNumericalInformation(dataset, columnInformationList);
        initializeCategoricalInformation(dataset, columnInformationList);
    }

    @Override
    public PrivacyMetric getMetricInstance() {
        throw new UnsupportedOperationException();
    }

    private void initializeCategoricalInformation(IPVDataset dataset, List<ColumnInformation> columnInformationList) {

        for (int i = 0; i < columnInformationList.size(); i++) {
            ColumnInformation columnInformation = columnInformationList.get(i);

            if (columnInformation instanceof CategoricalInformation && columnInformation.getColumnType() == ColumnType.SENSITIVE) {
                List<String> values = new ArrayList<>();

                for (int row = 0; row < dataset.getNumberOfRows(); row++) {
                    values.add(dataset.get(row, i));
                }

                Histogram<String> histogram = Histogram.createHistogram(values);
                this.categoricalHistograms.add(histogram);
            } else {
                this.categoricalHistograms.add(null);
            }
        }
    }

    private void initializeNumericalInformation(IPVDataset dataset, List<ColumnInformation> columnInformationList) throws NumberFormatException {

        for (int i = 0; i < columnInformationList.size(); i++) {
            ColumnInformation columnInformation = columnInformationList.get(i);

            if (columnInformation instanceof NumericalRange && columnInformation.getColumnType() == ColumnType.SENSITIVE) {
                List<Double> values = new ArrayList<>();

                for (int row = 0; row < dataset.getNumberOfRows(); row++) {
                    String value = dataset.get(row, i);
                    try {
                        values.add(Double.parseDouble(value));
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException("Column " + i + " is marked as a numerical sensitive attribute, but row "
                                + row + " holds '" + value + "', which is not a number", e);
                    }
                }

                Histogram<Double> histogram = Histogram.createHistogram(values);
                this.histograms.add(histogram);

                this.totalOrdered.add(values.stream().distinct().sorted().toList());
            } else {
                this.histograms.add(null);
                this.totalOrdered.add(null);
            }
        }

    }

    @Override
    public boolean check(PrivacyMetric metric) {
        return false;
    }

    private boolean checkNumerical(IPVDataset members, Integer column) throws NumberFormatException {
        List<Double> partitionValues = new ArrayList<>();

        for (int i = 0; i < members.getNumberOfRows(); i++) {
            Double value = Double.parseDouble(members.get(i, column));
            partitionValues.add(value);
        }

        List<Double> totalOrdered = this.totalOrdered.get(column);
        Histogram<Double> totalHistogram = this.histograms.get(column);

        double distance = orderBasedDistance(partitionValues, totalOrdered, totalHistogram, this.totalCount);
        return distance <= this.t;
    }

    private boolean checkCategorical(IPVDataset members, Integer column) {
        List<String> partitionValues = new ArrayList<>();

        for (int i = 0; i < members.getNumberOfRows(); i++) {
            partitionValues.add(members.get(i, column));
        }

        Histogram<String> totalHistogram = this.categoricalHistograms.get(column);

        double distance = equalDistance(partitionValues, totalHistogram, this.totalCount);
        return distance <= this.t;
    }

    private boolean checkPartition(Partition partition, Integer column) {
        IPVDataset members = partition.getMember();
        ColumnInformation columnInformation = this.columnInformationList.get(column);

        if (columnInformation instanceof NumericalRange) {
            return checkNumerical(members, column);
        } else {
            return checkCategorical(members, column);
        }
    }


    @Override
    public boolean check(Partition partition, List<Integer> sensitiveColumns) {

        for (Integer column : sensitiveColumns) {
            if (!checkPartition(partition, column)) {
                return false;
            }
        }

        return true;
    }


    @Override
    public boolean requiresAnonymizedPartition() {
        return false;
    }

    @Override
    public int contentRequirements() {
        return ContentRequirements.SENSITIVE;
    }

    @Override
    public void sanityChecks(IPVDataset originalDataset) {
    }
}
