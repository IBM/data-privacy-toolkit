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
package com.ibm.research.drl.dpt.anonymization.ola;

import com.ibm.research.drl.dpt.anonymization.AnonymizationAlgorithm;
import com.ibm.research.drl.dpt.anonymization.AnonymizationAlgorithmOptions;
import com.ibm.research.drl.dpt.anonymization.AnonymizationUtils;
import com.ibm.research.drl.dpt.anonymization.CategoricalInformation;
import com.ibm.research.drl.dpt.anonymization.ColumnInformation;
import com.ibm.research.drl.dpt.anonymization.ColumnInformationGenerator;
import com.ibm.research.drl.dpt.anonymization.ColumnType;
import com.ibm.research.drl.dpt.anonymization.DatasetGeneralizer;
import com.ibm.research.drl.dpt.anonymization.DefaultColumnInformation;
import com.ibm.research.drl.dpt.anonymization.Partition;
import com.ibm.research.drl.dpt.anonymization.PrivacyConstraint;
import com.ibm.research.drl.dpt.anonymization.SensitiveColumnInformation;
import com.ibm.research.drl.dpt.anonymization.TransformationType;
import com.ibm.research.drl.dpt.anonymization.hierarchies.GeneralizationHierarchy;
import com.ibm.research.drl.dpt.anonymization.hierarchies.GeneralizationHierarchyFactory;
import com.ibm.research.drl.dpt.datasets.IPVDataset;
import com.ibm.research.drl.dpt.providers.ProviderType;
import com.ibm.research.drl.dpt.providers.TypeClass;
import com.ibm.research.drl.dpt.util.Tuple;
import com.ibm.research.drl.dpt.vulnerability.IPVVulnerability;
import com.ibm.research.drl.dpt.datasets.schema.IPVSchema;
import com.ibm.research.drl.dpt.datasets.schema.IPVSchemaField;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * OLA (Optimal Lattice Anonymization) algorithm implementation.
 */
public class OLA implements AnonymizationAlgorithm {
    /** Constructs an OLA algorithm instance. */
    public OLA() {}
    private IPVDataset original;
    private BooleanSupplier cancellation;
    private double suppressionRate;
    private List<ColumnInformation> columnInformationList;

    private List<Partition> originalPartitions;
    private List<Partition> anonymizedPartitions;

    private Lattice lattice;
    private LatticeNode bestNode;
    private List<PrivacyConstraint> privacyConstraints;
    private List<Integer> sensitiveColumns;

    @Override
    public TransformationType getTransformationType() {
        return TransformationType.GLOBAL_RECODING;
    }

    private List<ColumnInformation> buildColumnInformationList(IPVDataset dataset, Collection<IPVVulnerability> vulnerabilities,
                                                               Collection<String> sensitiveFields, Map<String, ProviderType> fieldTypes) {
        List<ColumnInformation> columnInformationList = new ArrayList<>(dataset.getNumberOfColumns());

        IPVSchema schema = dataset.getSchema();
        List<? extends IPVSchemaField> fields = schema.getFields();

        IPVVulnerability vulnerability = AnonymizationUtils.mergeVulnerabilities(vulnerabilities);

        for (int i = 0; i < dataset.getNumberOfColumns(); i++) {
            String fieldName = fields.get(i).getName();

            if (sensitiveFields.contains(fieldName)) {
                columnInformationList.add(new SensitiveColumnInformation());
                continue;
            }

            boolean isQuasi = vulnerability.contains(i);
            if (!isQuasi) {
                columnInformationList.add(new DefaultColumnInformation());
                continue;
            }

            ProviderType fieldType = fieldTypes.get(fieldName);
            if (fieldType == null) {
                columnInformationList.add(ColumnInformationGenerator.generateCategoricalFromData(dataset, i, ColumnType.QUASI));
                continue;
            }

            if (fieldType.getTypeClass() == TypeClass.NUMERICAL) {
                GeneralizationHierarchy hierarchy = IntervalGenerator.generateHierarchy(dataset, i);
                columnInformationList.add(new CategoricalInformation(hierarchy, ColumnType.QUASI));
            } else {
                GeneralizationHierarchy hierarchy = GeneralizationHierarchyFactory.getDefaultHierarchy(fieldType);
                if (hierarchy == null) {
                    columnInformationList.add(ColumnInformationGenerator.generateCategoricalFromData(dataset, i, ColumnType.QUASI));
                } else {
                    columnInformationList.add(new CategoricalInformation(hierarchy, ColumnType.QUASI));
                }
            }
        }

        return columnInformationList;
    }

    @Override
    public AnonymizationAlgorithm initialize(IPVDataset dataset, Collection<IPVVulnerability> vulnerabilities,
                                             Collection<String> sensitiveFields, Map<String, ProviderType> fieldTypes,
                                             List<PrivacyConstraint> privacyConstraints, AnonymizationAlgorithmOptions options) {
        return initialize(dataset, buildColumnInformationList(dataset, vulnerabilities, sensitiveFields, fieldTypes), privacyConstraints, options);
    }

    @Override
    public AnonymizationAlgorithm initialize(IPVDataset dataset, List<ColumnInformation> columnInformationList, List<PrivacyConstraint> privacyConstraints,
                                             AnonymizationAlgorithmOptions options) {
        if (!(options instanceof OLAOptions)) throw new IllegalArgumentException("Expecting instance of OLAOptions");
        if (columnInformationList.size() != dataset.getNumberOfColumns())
            throw new IllegalArgumentException("Number of column information not matching number of columns of the dataset");

        this.original = dataset;
        this.suppressionRate = ((OLAOptions) options).getSuppressionRate();
        this.columnInformationList = columnInformationList;
        this.privacyConstraints = privacyConstraints;

        AnonymizationUtils.initializeConstraints(dataset, columnInformationList, privacyConstraints);

        return this;
    }

    @Override
    public String getName() {
        return "OLA";
    }

    /**
     * Sets the condition that stops the lattice search.
     *
     * @param cancellation when it returns true, the search stops with {@link SearchCancelledException};
     *                     may be null, in which case only an interruption of the running thread stops it
     * @return this
     */
    public OLA setCancellation(BooleanSupplier cancellation) {
        this.cancellation = cancellation;
        return this;
    }

    @Override
    public String getDescription() {
        return "Optimal Lattice Anonymization";
    }

    private boolean checkConstraints(Partition partition) {
        for (PrivacyConstraint privacyConstraint : privacyConstraints) {
            if (!privacyConstraint.check(partition, sensitiveColumns)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Generate partitions list.
     *
     * @param anonymized the anonymized
     * @return the list
     */

    // bestLevel is a collection with the generalization levels for the quasi-identifiers
    private IPVDataset createAnonymizedDataset(IPVDataset anonymized) {

        IPVDataset finalDataset = new IPVDataset(new ArrayList<>(), anonymized.getSchema(), anonymized.hasColumnNames());

        int numPartitions = this.originalPartitions.size();

        for (int n = 0; n < numPartitions; n++) {
            Partition p = this.originalPartitions.get(n);
            Partition anonP = this.anonymizedPartitions.get(n);

            if (!checkConstraints(p)) {
                p.setAnonymous(false);
                anonP.setAnonymous(false);
                continue;
            }

            IPVDataset member = anonP.getMember();
            int memberRows = member.getNumberOfRows();

            for (int i = 0; i < memberRows; i++) {
                finalDataset.addRow(member.getRow(i));
            }

            p.setAnonymous(true);
            anonP.setAnonymous(true);
        }

        return finalDataset;
    }

    @Override
    public List<ColumnInformation> getColumnInformationList() {
        return this.columnInformationList;
    }

    /**
     * Gets partitions.
     *
     * @return the partitions
     */

    @Override
    public List<Partition> getOriginalPartitions() {
        return this.originalPartitions;
    }

    @Override
    public List<Partition> getAnonymizedPartitions() {
        return this.anonymizedPartitions;
    }

    /**
     * Gets total nodes.
     *
     * @return the total nodes
     */
    public int getTotalNodes() {
        return lattice.getTotalNodes();
    }

    /**
     * Gets nodes checked.
     *
     * @return the nodes checked
     */
    public int getNodesChecked() {
        return lattice.getNodesChecked();
    }


    /**
     * Selects the lattice node with the lowest information loss from the given list.
     *
     * @param nodes the candidate nodes
     * @return the node with the lowest information loss, or {@code null} if none have a computed loss
     */
    public static LatticeNode selectLowestLossOnLevel(List<LatticeNode> nodes) {

        double lowestLoss = Double.MAX_VALUE;
        LatticeNode matchNode = null;

        for (LatticeNode n : nodes) {
            Double informationLoss = n.getInformationLoss();
            if (informationLoss == null) { //these came from predictive tagging
                continue;
            }

            if (informationLoss < lowestLoss) {
                lowestLoss = informationLoss;
                matchNode = n;
            }
        }

        return matchNode;
    }

    @Override
    public IPVDataset apply() {
        if (null == original
                || null == columnInformationList
                || null == privacyConstraints) throw new RuntimeException("Not initialized yet");

        if (columnInformationList.stream().noneMatch(columnInformation -> columnInformation.getColumnType().equals(ColumnType.QUASI)))
            return original;

        AnonymityChecker anonymityChecker = new SimpleAnonymityChecker(original, this.columnInformationList, this.privacyConstraints);
        lattice = new Lattice(anonymityChecker, this.columnInformationList, this.suppressionRate, this.cancellation);
        lattice.explore();


        List<LatticeNode> kMinimalNodes = lattice.getKMinimal();

        if (!kMinimalNodes.isEmpty()) {
            bestNode = selectLowestLossOnLevel(kMinimalNodes);
        } else {
            throw new NoSuitableGeneralizationException();
        }

        // the generalization and the partitioning sweep the dataset again: do not start them when already cancelled
        if (Thread.currentThread().isInterrupted() || (null != cancellation && cancellation.getAsBoolean())) {
            throw new SearchCancelledException();
        }

        IPVDataset anonymized = DatasetGeneralizer.generalize(original, this.columnInformationList, bestNode.getValues());
        Tuple<List<Partition>, List<Partition>> bothPartitions =
                OLAUtils.generatePartitions(original, anonymized, this.columnInformationList);

        this.originalPartitions = bothPartitions.getFirst();
        this.anonymizedPartitions = bothPartitions.getSecond();

        this.sensitiveColumns = AnonymizationUtils.getColumnsByType(this.columnInformationList, ColumnType.SENSITIVE);

        //we need to suppress the non-k-anonymous values at this stage
        return createAnonymizedDataset(anonymized);
    }

    @Override
    public double reportSuppressionRate() {
        return bestNode.getSuppressionRate();
    }

    /**
     * Returns the best (minimal-information-loss) anonymous lattice node found.
     *
     * @return the best lattice node
     */
    public LatticeNode reportBestNode() {
        return bestNode;
    }

    /**
     * Returns the maximum node in the lattice.
     *
     * @return the maximum lattice node
     */
    public LatticeNode reportMaxNode() {
        return lattice.getMaxNode();
    }

    /**
     * Returns all anonymous lattice nodes with their information loss values.
     *
     * @return the list of anonymous lattice nodes
     */
    public List<LatticeNode> reportLossOnAllNodes() {
        return lattice.reportLossOnAllNodes();
    }

    /**
     * Returns the number of tagging operations performed during lattice exploration.
     *
     * @return the number of tags performed
     */
    public int getTagsPerformed() {
        return lattice.getTagsPerformed();
    }
}
