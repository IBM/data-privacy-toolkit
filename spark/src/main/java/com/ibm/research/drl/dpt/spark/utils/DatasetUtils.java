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
package com.ibm.research.drl.dpt.spark.utils;

import com.ibm.research.drl.dpt.datasets.CSVDatasetOptions;
import com.ibm.research.drl.dpt.datasets.DatasetOptions;

/** Dataset utils. */
public class DatasetUtils {

    /** Constructs a DatasetUtils. */
    public DatasetUtils() {}

    /**
     * Checks for header.
     *
     * @param datasetOptions the dataset options
     * @return the check for header
     */
    public static boolean checkForHeader(DatasetOptions datasetOptions) {
        if (datasetOptions instanceof CSVDatasetOptions) {
            CSVDatasetOptions csvDatasetOptions = (CSVDatasetOptions) datasetOptions;
            return csvDatasetOptions.isHasHeader();
        }

        return false;
    }
}
