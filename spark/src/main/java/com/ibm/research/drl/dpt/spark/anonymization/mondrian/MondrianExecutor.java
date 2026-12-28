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

import com.ibm.research.drl.dpt.exceptions.MisconfigurationException;
import com.ibm.research.drl.dpt.spark.utils.SparkUtils;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Encoders;
import org.apache.spark.sql.SparkSession;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;


/** Executor for the mondrian task. */
public class MondrianExecutor {

    /** Constructs a MondrianExecutor. */
    public MondrianExecutor() {}

    /**
     * Entry point of MondrianExecutor: runs it from the command line arguments.
     *
     * @param args the command line arguments
     * @throws IOException if an I/O error occurs
     */
    public static void main(String[] args) throws IOException, MisconfigurationException {
        String confFile = args[0];
        String input = args[1];
        String output = args[2];

        InputStream confStream;

        if (args.length >= 4 && args[3].equals("remoteConf")) {
            confStream = SparkUtils.createHDFSInputStream(confFile);
        } else {
            confStream = new FileInputStream(confFile);
        }

        SparkSession spark = SparkUtils.createSparkSession("Mondrian");

        Dataset<String> inputRDD = spark.read().textFile(input).as(Encoders.STRING());
        inputRDD.cache();

        System.out.println("rdd partition size: " + inputRDD.rdd().getNumPartitions());

        Dataset<String> outputRDD = MondrianSpark.run(confStream, inputRDD);

        if (!output.equals("/dev/null")) {
            outputRDD.write().text(output);
        } else {
            System.out.println("rdd size after anon: " + outputRDD.count());
        }

        confStream.close();
        spark.stop();
    }
}
