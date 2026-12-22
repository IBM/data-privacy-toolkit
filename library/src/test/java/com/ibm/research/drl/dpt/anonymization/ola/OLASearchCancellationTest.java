/*
Licensed to the Apache Software Foundation (ASF) under one or more
contributor license agreements.  See the NOTICE file distributed with
this work for additional information regarding copyright ownership.
The ASF licenses this file to you under the Apache License, Version 2.0
(the "License"); you may not use this file except in compliance with
the License.  You may obtain a copy of the License at

  http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/
package com.ibm.research.drl.dpt.anonymization.ola;

import com.ibm.research.drl.dpt.anonymization.CategoricalInformation;
import com.ibm.research.drl.dpt.anonymization.ColumnInformation;
import com.ibm.research.drl.dpt.anonymization.ColumnType;
import com.ibm.research.drl.dpt.anonymization.constraints.KAnonymity;
import com.ibm.research.drl.dpt.anonymization.hierarchies.MaterializedHierarchy;
import com.ibm.research.drl.dpt.datasets.IPVDataset;
import org.junit.jupiter.api.Test;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThan;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The lattice search must stop when the caller says so, in the middle of the search and not only between runs. */
public class OLASearchCancellationTest {
    private final MaterializedHierarchy dateHierarchy = new MaterializedHierarchy();
    private final MaterializedHierarchy genderHierarchy = new MaterializedHierarchy();
    private final MaterializedHierarchy ageHierarchy = new MaterializedHierarchy();

    public OLASearchCancellationTest() throws Exception {
        SimpleDateFormat dayMonthYear = new SimpleDateFormat("dd/MM/yyyy");
        SimpleDateFormat monthYear = new SimpleDateFormat("MM/yyyy");
        SimpleDateFormat year = new SimpleDateFormat("yyyy");

        Calendar calendar = Calendar.getInstance();
        calendar.setTime(dayMonthYear.parse("01/01/2008"));

        for (int i = 0; i < 1000; i++) {
            calendar.add(Calendar.DATE, 1);
            dateHierarchy.add(new String[] {
                    dayMonthYear.format(calendar.getTime()), monthYear.format(calendar.getTime()),
                    year.format(calendar.getTime()), "2000-2100"});
        }

        genderHierarchy.add("M", "Person");
        genderHierarchy.add("F", "Person");

        for (int age = 0; age < 99; age++) {
            int age5low = age - age % 5;
            int age10low = age - age % 10;
            ageHierarchy.add(new String[] {
                    "" + age,
                    age5low + "-" + (age5low + 5),
                    age10low + "-" + (age10low + 10),
                    (age < 50) ? "0-49" : "50-100",
                    "0-100"});
        }
    }

    /** A three-column dataset of the given size, drawing values from the leaves of the hierarchies. */
    private IPVDataset dataset(int numberOfRows) {
        IPVDataset dataset = new IPVDataset(new ArrayList<>(), IPVDataset.generateSchemaWithoutColumnNames(3), false);

        List<List<String>> dateTerms = dateHierarchy.getTerms();
        List<List<String>> genderTerms = genderHierarchy.getTerms();
        List<List<String>> ageTerms = ageHierarchy.getTerms();

        Random random = new Random();

        for (int i = 0; i < numberOfRows; i++) {
            List<String> row = new ArrayList<>(3);
            row.add(dateTerms.get(random.nextInt(dateTerms.size())).get(0));
            row.add(genderTerms.get(random.nextInt(genderTerms.size())).get(0));
            row.add(ageTerms.get(random.nextInt(ageTerms.size())).get(0));
            dataset.addRow(row);
        }

        return dataset;
    }

    private List<ColumnInformation> columns() {
        return List.of(
                new CategoricalInformation(dateHierarchy, ColumnType.QUASI),
                new CategoricalInformation(genderHierarchy, ColumnType.QUASI),
                new CategoricalInformation(ageHierarchy, ColumnType.QUASI));
    }

    @Test
    public void stopsInTheMiddleOfTheSearchWhenTheConditionFires() {
        // fires at the third check, so a couple of nodes are evaluated and the rest are not
        AtomicInteger checks = new AtomicInteger();
        OLA ola = new OLA().setCancellation(() -> checks.incrementAndGet() > 2);

        assertThrows(SearchCancelledException.class, () ->
                ola.initialize(dataset(1000), columns(), List.of(new KAnonymity(2)), new OLAOptions(0.0)).apply());

        assertThat(ola.getNodesChecked(), greaterThan(0));
        assertThat(ola.getNodesChecked(), lessThan(ola.getTotalNodes()));
    }

    @Test
    public void stopsInTheMiddleOfTheSearchWhenTheThreadIsInterrupted() {
        OLA ola = new OLA();

        Thread.currentThread().interrupt();
        try {
            assertThrows(SearchCancelledException.class, () ->
                    ola.initialize(dataset(1000), columns(), List.of(new KAnonymity(2)), new OLAOptions(0.0)).apply());
        } finally {
            // consume the flag, and prove the search left it alone
            assertThat(Thread.interrupted(), is(true));
        }
    }
}
