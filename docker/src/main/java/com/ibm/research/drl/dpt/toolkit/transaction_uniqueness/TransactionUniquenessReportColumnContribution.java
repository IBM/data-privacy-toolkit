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
package com.ibm.research.drl.dpt.toolkit.transaction_uniqueness;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Transaction uniqueness report column contribution. */
public class TransactionUniquenessReportColumnContribution {
    private final String column;
    private final int uniqueTransactions;
    private final int uniqueIDs;

    /**
     * Constructs a TransactionUniquenessReportColumnContribution.
     *
     * @param column the column
     * @param uniqueTransactions the unique transactions
     * @param uniqueIDs the unique IDs
     */
    @JsonCreator
    public TransactionUniquenessReportColumnContribution(
            @JsonProperty("column") String column,
            @JsonProperty("uniqueTransactions") int uniqueTransactions,
            @JsonProperty("uniqueIDs") int uniqueIDs) {
        this.column = column;
        this.uniqueTransactions = uniqueTransactions;
        this.uniqueIDs = uniqueIDs;
    }

    /**
     * Returns the column.
     *
     * @return the column
     */
    public String getColumn() { return column; }

    /**
     * Returns the unique transactions.
     *
     * @return the unique transactions
     */
    public int getUniqueTransactions() {
        return uniqueTransactions;
    }

    /**
     * Returns the unique IDs.
     *
     * @return the unique IDs
     */
    public int getUniqueIDs() {
        return uniqueIDs;
    }
}
