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
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** Options for the distribution extractor task. */
public final class DistributionExtractorOptions {
    /** Projected expression. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class ProjectedExpression {

        /** Constructs a ProjectedExpression. */
        public ProjectedExpression() {}
        private AggregationType aggregationType;
        private String columnName;
        private String tableName;
        private String query;

        /**
         * Sets the aggregation type.
         *
         * @param aggregationType the aggregation type
         */
        public void setAggregationType(AggregationType aggregationType) {
            this.aggregationType = aggregationType;
        }

        /**
         * Sets the column name.
         *
         * @param columnName the column name
         */
        public void setColumnName(String columnName) {
            this.columnName = columnName;
        }

        /**
         * Returns the table name.
         *
         * @return the table name
         */
        public String getTableName() {
            return tableName;
        }

        /**
         * Sets the table name.
         *
         * @param tableName the table name
         */
        public void setTableName(String tableName) {
            this.tableName = tableName;
        }

        /**
         * Returns the query.
         *
         * @return the query
         */
        public String getQuery() {
            return query;
        }

        /**
         * Sets the query.
         *
         * @param query the query
         */
        public void setQuery(String query) {
            this.query = query;
        }

        /**
         * Returns the aggregation type.
         *
         * @return the aggregation type
         */
        public AggregationType getAggregationType() {
            return aggregationType;
        }

        /**
         * Returns the column name.
         *
         * @return the column name
         */
        public String getColumnName() {
            return columnName;
        }
    }

    /** Binning condition. */
    public static final class BinningCondition {

        /** Constructs a BinningCondition. */
        public BinningCondition() {}
        private BinningType type;
        private double binSize;
        private long binNumber;
        private boolean returnMidPoint;

        /**
         * Returns the type.
         *
         * @return the type
         */
        public BinningType getType() {
            return type;
        }

        /**
         * Sets the type.
         *
         * @param type the type
         */
        public void setType(BinningType type) {
            this.type = type;
        }

        /**
         * Returns the bin size.
         *
         * @return the bin size
         */
        public double getBinSize() {
            return binSize;
        }

        /**
         * Sets the bin size.
         *
         * @param binSize the bin size
         */
        public void setBinSize(double binSize) {
            this.binSize = binSize;
        }

        /**
         * Returns the bin number.
         *
         * @return the bin number
         */
        public long getBinNumber() {
            return binNumber;
        }

        /**
         * Sets the bin number.
         *
         * @param binNumber the bin number
         */
        public void setBinNumber(long binNumber) {
            this.binNumber = binNumber;
        }

        /**
         * Returns whether return mid point.
         *
         * @return whether return mid point
         */
        public boolean isReturnMidPoint() {
            return returnMidPoint;
        }

        /**
         * Sets the return mid point.
         *
         * @param returnMidPoint the return mid point
         */
        public void setReturnMidPoint(boolean returnMidPoint) {
            this.returnMidPoint = returnMidPoint;
        }

        /** Binning type. */
        public enum BinningType {
            /** SIZE. */
            SIZE,
            /** NUMBER. */
            NUMBER,
            /** NONE. */
            NONE
        }
    }

    private final List<String> identityFields;
    private final List<ProjectedExpression> thresholds;
    private final String dimensionDescription;
    private final String principalDescription;
    private final BinningCondition binningCondition;
    
    /**
     * Performs distribution extractor options.
     *
     * @param identityFields the identity fields
     * @param thresholds the thresholds
     * @param principalDescription the principal description
     * @param dimensionDescription the dimension description
     * @param binningCondition the binning condition
     */
    @JsonCreator
    public DistributionExtractorOptions(
            @JsonProperty(value="identityFields", required = true) final List<String> identityFields,
            @JsonProperty(value = "thresholds", required = true) final List<ProjectedExpression> thresholds,
            @JsonProperty(value = "principalDescription", required = true) final String principalDescription,
            @JsonProperty(value = "dimensionDescription", required = true) final String dimensionDescription,
            @JsonProperty(value = "binningCondition") final BinningCondition binningCondition ) {
        this.identityFields = identityFields;
        this.thresholds = thresholds;
        this.principalDescription = principalDescription;
        this.dimensionDescription = dimensionDescription;
        this.binningCondition = binningCondition;
    }

    /**
     * Returns the identity fields.
     *
     * @return the identity fields
     */
    public List<String> getIdentityFields() {
        return identityFields;
    }

    /**
     * Returns the thresholds.
     *
     * @return the thresholds
     */
    public List<ProjectedExpression> getThresholds() {
        return thresholds;
    }

    /**
     * Returns the dimension description.
     *
     * @return the dimension description
     */
    public String getDimensionDescription() {
        return dimensionDescription;
    }

    /**
     * Returns the principal description.
     *
     * @return the principal description
     */
    public String getPrincipalDescription() {
        return principalDescription;
    }

    /**
     * Returns the binning condition.
     *
     * @return the binning condition
     */
    public BinningCondition getBinningCondition() {
        return binningCondition;
    }
}
