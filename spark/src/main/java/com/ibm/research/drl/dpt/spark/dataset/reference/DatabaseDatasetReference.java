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
package com.ibm.research.drl.dpt.spark.dataset.reference;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ibm.research.drl.dpt.configuration.DataTypeFormat;
import com.ibm.research.drl.dpt.datasets.DatasetOptions;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;

/** Reference to a database dataset dataset. */
public class DatabaseDatasetReference extends DatasetReference {
    /** The datasource URL. */
    private final String datasourceURL;
    /** The credentials. */
    private final AuthenticationCredential credentials;
    /** The table reference. */
    private final String tableReference;

    /**
     * Constructs a DatabaseDatasetReference.
     *
     * @param datasourceURL the datasource URL
     * @param credentials the credentials
     * @param tableReference the table reference
     */
    @JsonCreator
    public DatabaseDatasetReference(
            @JsonProperty("datasourceURL") String datasourceURL,
            @JsonProperty("credentials") AuthenticationCredential credentials,
            @JsonProperty("tableReference") String tableReference) {
        this.datasourceURL = datasourceURL;
        this.credentials = credentials;
        this.tableReference = tableReference;
    }

    /**
     * Returns the datasource URL.
     *
     * @return the datasource URL
     */
    public String getDatasourceURL() {
        return datasourceURL;
    }

    /**
     * Returns the credentials.
     *
     * @return the credentials
     */
    public AuthenticationCredential getCredentials() {
        return credentials;
    }

    /**
     * Returns the table reference.
     *
     * @return the table reference
     */
    public String getTableReference() {
        return tableReference;
    }

    /**
     * Returns the format.
     *
     * @return the format
     */
    @JsonIgnore
    public DataTypeFormat getFormat() { throw new UnsupportedOperationException(); }

    /**
     * Returns the options.
     *
     * @return the options
     */
    @JsonIgnore
    public DatasetOptions getOptions() { throw new UnsupportedOperationException(); }

    @Override
    public Dataset<Row> readDataset(SparkSession sparkSession, String inputReference) {
        throw new UnsupportedOperationException();
    }

    public void writeDataset(Dataset<Row> outputDataset, String path) {
        throw new UnsupportedOperationException();
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
                .append("datasourceURL", datasourceURL)
                .append("credentials", credentials)
                .append("tableReference", tableReference)
                .toString();
    }
}
