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
package com.ibm.research.drl.dpt.providers.masking.fhir.datatypes;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.NullNode;
import com.ibm.research.drl.dpt.configuration.MaskingConfiguration;
import com.ibm.research.drl.dpt.managers.CityManager;
import com.ibm.research.drl.dpt.managers.CountryManager;
import com.ibm.research.drl.dpt.managers.StreetNameManager;
import com.ibm.research.drl.dpt.models.City;
import com.ibm.research.drl.dpt.models.fhir.datatypes.FHIRAddress;
import com.ibm.research.drl.dpt.providers.ProviderType;
import com.ibm.research.drl.dpt.providers.masking.AbstractComplexMaskingProvider;
import com.ibm.research.drl.dpt.providers.masking.MaskingProvider;
import com.ibm.research.drl.dpt.providers.masking.MaskingProviderFactory;
import com.ibm.research.drl.dpt.util.JsonUtils;

import java.io.Serializable;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Collections;
import java.util.Set;

/** FHIRAddressMaskingProvider FHIR datatype. */
public class FHIRAddressMaskingProvider extends AbstractComplexMaskingProvider<JsonNode> implements Serializable {
    /** Shared city manager instance. */
    private final static CityManager cityManager = CityManager.getInstance();
    /** Shared country manager instance. */
    private final static CountryManager countryManager = CountryManager.getInstance();

    /** Masking provider for the city component. */
    private final MaskingProvider cityMaskingProvider;
    /** Masking provider for the postal code component. */
    private final MaskingProvider postalCodeMaskingProvider;
    /** Shared street name manager instance. */
    private static final StreetNameManager streetNameManager = StreetNameManager.getInstance();
    /** Whether to preserve only the state/region component. */
    private final boolean preserveStateOnly;
    /** Whether to remove extensions from the address. */
    private final boolean removeExtensions;
    /** Secure random source. */
    private final SecureRandom random;

    /**
     * Constructs a FHIRAddressMaskingProvider.
     *
     * @param maskingConfiguration the masking configuration
     * @param maskedFields         the set of already-masked fields
     * @param fieldPath            the field path
     * @param factory              the masking provider factory
     */
    public FHIRAddressMaskingProvider(MaskingConfiguration maskingConfiguration, Set<String> maskedFields, String fieldPath, MaskingProviderFactory factory) {
        super("fhir", maskingConfiguration, maskedFields, factory);

        this.removeExtensions = maskingConfiguration.getBooleanValue("fhir.address.removeExtensions");
        this.preserveStateOnly = maskingConfiguration.getBooleanValue("fhir.address.preserveStateOnly");

        this.cityMaskingProvider = this.factory.get(ProviderType.CITY, maskingConfiguration);
        this.postalCodeMaskingProvider = this.factory.get(ProviderType.RANDOM, maskingConfiguration);
        this.random = new SecureRandom();
    }

    @Override
    /**
     * Masks a JsonNode object.
     * @param node the JsonNode to mask
     * @return the masked JsonNode
     */
    public JsonNode mask(JsonNode node) {
        try {
            FHIRAddress obj = JsonUtils.MAPPER.treeToValue(node, FHIRAddress.class);
            FHIRAddress maskedObj = mask(obj);
            return JsonUtils.MAPPER.valueToTree(maskedObj);
        } catch (Exception e) {
            return NullNode.getInstance();
        }
    }

    /**
     * Masks the given FHIR address.
     *
     * @param address the address to mask
     * @return the masked address
     */
    public FHIRAddress mask(FHIRAddress address) {
        if (address == null) {
            return null;
        }

        if (preserveStateOnly) {
            FHIRAddress newAddress = new FHIRAddress();
            newAddress.setState(address.getState());
            newAddress.setLine(Collections.singletonList(address.getState()));
            newAddress.setText(address.getState());

            address = newAddress;
        } else {
            String city = address.getCity();
            String randomCity;
            String randomCountry;

            if (city != null) {
                randomCity = cityMaskingProvider.mask(city);
            } else {
                randomCity = cityManager.getRandomKey();
            }

            City maskedCity = cityManager.getKey(randomCity);
            if (maskedCity != null) {
                randomCountry = maskedCity.getCountryCode();
            } else {
                randomCountry = countryManager.getRandomKey();
            }

            address.setCity(randomCity);
            address.setCountry(randomCountry);
            address.setDistrict("");
            address.setState("");

            String postalCode = address.getPostalCode();
            if (postalCode != null) {
                address.setPostalCode(postalCodeMaskingProvider.mask(postalCode));
            }

            String randomStreetName = streetNameManager.getRandomKey();
            String randomStreetNumber = Integer.toString(random.nextInt(1000));


            address.setLine(Arrays.asList(randomStreetNumber + " " + randomStreetName, randomCity, randomCountry));
            address.setText(randomStreetNumber + " " + randomStreetName + ", " + randomCity + " " + randomCountry);
        }

        if (this.removeExtensions) {
            address.setExtension(null);
        }

        return address;
    }
}

