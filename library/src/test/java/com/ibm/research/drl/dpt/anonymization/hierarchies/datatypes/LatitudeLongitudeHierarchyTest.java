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
package com.ibm.research.drl.dpt.anonymization.hierarchies.datatypes;

import com.ibm.research.drl.dpt.models.LatitudeLongitude;
import com.ibm.research.drl.dpt.providers.identifiers.LatitudeLongitudeIdentifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class LatitudeLongitudeHierarchyTest {

    @Test
    public void testLatLonHierarchy() throws NumberFormatException {
        LatitudeLongitudeHierarchy hierarchy = new LatitudeLongitudeHierarchy();

        //7 decimal places precision 
        String value = "53.3984136,-6.3862464";


        assertEquals(value, hierarchy.encode(value, 0, true));
        assertEquals(hierarchy.getTopTerm(), hierarchy.encode(value, 9, true));
        assertEquals(hierarchy.getTopTerm(), hierarchy.encode(value, 10, true));

        String level8 = hierarchy.encode(value, 8, true);
        String[] toks = level8.split(",");
        assertEquals(53.0, Double.parseDouble(toks[0]), 0.00000001);
        assertEquals(-6.0, Double.parseDouble(toks[1]), 0.00000001);

        //at level 1 we still get the same value, since we begin with precision = 8
        String level1 = hierarchy.encode(value, 1, true);
        toks = level1.split(",");
        assertEquals(53.3984136, Double.parseDouble(toks[0]), 0.00000001);
        assertEquals(-6.3862464, Double.parseDouble(toks[1]), 0.00000001);

        String level2 = hierarchy.encode(value, 2, true);
        toks = level2.split(",");
        assertEquals(53.398413, Double.parseDouble(toks[0]), 0.00000001);
        assertEquals(-6.386246, Double.parseDouble(toks[1]), 0.00000001);

        String level4 = hierarchy.encode(value, 4, true);
        toks = level4.split(",");
        assertEquals(53.3984, Double.parseDouble(toks[0]), 0.00000001);
        assertEquals(-6.3862, Double.parseDouble(toks[1]), 0.00000001);
        //assertEquals(value, ;
    }

    @Test
    public void testEncodeNearZeroLongitude() throws Exception {
        LatitudeLongitudeHierarchy hierarchy = new LatitudeLongitudeHierarchy();

        for (int level = 1; level <= 8; level++) {
            String encoded = hierarchy.encode("51.4779,-0.0005123", level, false);

            LatitudeLongitude result = new LatitudeLongitudeIdentifier().parseCoordinate(encoded);
            assertNotNull(result, "level " + level + ": " + encoded);
            // the value is only quantized: never the ~5 degree jump the
            // scientific-notation bug produced
            double tolerance = quantizationTolerance(level);
            assertEquals(51.4779, result.getLatitude(), tolerance, "level " + level);
            assertEquals(-0.0005123, result.getLongitude(), tolerance, "level " + level);
        }
    }

    @Test
    public void testEncodeNearZeroLatitude() throws Exception {
        LatitudeLongitudeHierarchy hierarchy = new LatitudeLongitudeHierarchy();

        for (int level = 1; level <= 8; level++) {
            String encoded = hierarchy.encode("0.00049,30.1234", level, false);

            LatitudeLongitude result = new LatitudeLongitudeIdentifier().parseCoordinate(encoded);
            assertNotNull(result, "level " + level + ": " + encoded);
            double tolerance = quantizationTolerance(level);
            assertEquals(0.00049, result.getLatitude(), tolerance, "level " + level);
            assertEquals(30.1234, result.getLongitude(), tolerance, "level " + level);
        }
    }

    /** Error bound of trimming to the decimals a level keeps (level 8 keeps none). */
    private static double quantizationTolerance(int level) {
        return (level >= 8) ? 1.0 : Math.pow(10.0, -(8 - level));
    }
}

