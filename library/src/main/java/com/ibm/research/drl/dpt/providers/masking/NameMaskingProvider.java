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
package com.ibm.research.drl.dpt.providers.masking;

import com.ibm.research.drl.dpt.configuration.DefaultMaskingConfiguration;
import com.ibm.research.drl.dpt.configuration.MaskingConfiguration;
import com.ibm.research.drl.dpt.managers.NamesManager;
import com.ibm.research.drl.dpt.models.FirstName;
import com.ibm.research.drl.dpt.models.LastName;
import com.ibm.research.drl.dpt.util.FormatUtils;

import java.security.SecureRandom;
import java.util.Collections;
import java.util.Set;

/**
 * The type Name masking provider.
 */
public class NameMaskingProvider extends AbstractComplexMaskingProvider<String> {
    /** The names dataset used for masking. */
    private final NamesManager.Names names;
    /** Whether to allow names of any gender when masking. */
    private final boolean allowAnyGender;
    /** The separator string between name components. */
    private final String separator;
    /** The whitespace string used between name tokens. */
    private final String whitespace;
    /** Virtual field name for the masking sub-provider. */
    private final String virtualField;
    /** Masking provider for the virtual field. */
    private final MaskingProvider virtualFieldMaskingProvider;
    /** Whether to apply pseudorandom (hash-based) masking. */
    private final boolean getPseudorandom;
    /** Secure random source. */
    private final SecureRandom random;

    /**
     * Constructs a NameMaskingProvider with explicit complex type, configuration, masked fields, and factory.
     *
     * @param complexType  the complex type identifier
     * @param configuration the masking configuration
     * @param maskedFields  already masked fields (for virtual-field support)
     * @param factory       the masking provider factory
     */
    public NameMaskingProvider(String complexType, MaskingConfiguration configuration, Set<String> maskedFields, MaskingProviderFactory factory) {
        this(new SecureRandom(), complexType, configuration, maskedFields, factory);
    }

    /**
     * Constructs a NameMaskingProvider with an explicit random source.
     *
     * @param random               the secure random source
     * @param complexType          the complex type name
     * @param configuration        the masking configuration
     * @param maskedFields         the set of fields already masked
     * @param factory              the masking provider factory
     */
    public NameMaskingProvider(SecureRandom random, String complexType, MaskingConfiguration configuration, Set<String> maskedFields, MaskingProviderFactory factory) {
        super(complexType, configuration, maskedFields, factory);

        names = NamesManager.instance();
        this.allowAnyGender = configuration.getBooleanValue("names.masking.allowAnyGender");
        this.separator = configuration.getStringValue("names.masking.separator");
        this.whitespace = configuration.getStringValue("names.masking.whitespace");
        this.getPseudorandom = configuration.getBooleanValue("names.mask.pseudorandom");
        this.virtualField = configuration.getStringValue("names.mask.virtualField");

        this.random = random;

        if (this.virtualField != null) {
            MaskingConfiguration subConf = getConfigurationForSubfield(this.virtualField, configuration);
            this.virtualFieldMaskingProvider = getMaskingProvider(this.virtualField, subConf, this.factory);
        } else {
            this.virtualFieldMaskingProvider = null;
        }
    }

    /**
     * Constructs a NameMaskingProvider using a default configuration.
     *
     * @param factory the masking provider factory
     */
    public NameMaskingProvider(MaskingProviderFactory factory) {
        this("name", new DefaultMaskingConfiguration(), Collections.emptySet(), factory);
    }

    /**
     * Constructs a NameMaskingProvider with a custom configuration.
     *
     * @param maskingConfiguration the masking configuration
     * @param factory              the masking provider factory
     */
    public NameMaskingProvider(MaskingConfiguration maskingConfiguration, MaskingProviderFactory factory) {
        this("name", maskingConfiguration, Collections.emptySet(), factory);
    }

    /**
     * Constructs a NameMaskingProvider with an explicit random source.
     *
     * @param random               the secure random source
     * @param maskingConfiguration the masking configuration
     * @param factory              the masking provider factory
     */
    public NameMaskingProvider(SecureRandom random, MaskingConfiguration maskingConfiguration, MaskingProviderFactory factory) {
        this(random, "name", maskingConfiguration, Collections.emptySet(), factory);
    }

    @Override
    public String mask(String identifier) {
        StringBuilder builder = new StringBuilder();

        String[] tokens = identifier.split(this.separator);

        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i].trim();

            if (token.isEmpty()) continue;

            final String maskedToken;

            if (1 == token.length()) {
                if (Character.isAlphabetic(token.charAt(0))) {
                    // initial: randomize it
                    maskedToken = "" + ('A' + random.nextInt(26));
                } else {
                    // preserve it
                    maskedToken = token;
                }
            } else {
                FirstName lookup = names.getFirstName(token);
                if (lookup != null) {
                    if (getPseudorandom) {
                        maskedToken = names.getPseudoRandomFirstName(lookup.getGender(), allowAnyGender, token);
                    } else if (virtualField != null) {
                        maskedToken = virtualFieldMaskingProvider.mask(token);
                    } else {
                        maskedToken = names.getRandomFirstName(lookup.getGender(), allowAnyGender, lookup.getNameCountryCode());
                    }
                } else {
                    LastName lookupLastName = names.getLastName(token);
                    if (lookupLastName != null) {
                        if (getPseudorandom) {
                            maskedToken = names.getPseudoRandomLastName(token);
                        } else if (virtualField != null) {
                            maskedToken = virtualFieldMaskingProvider.mask(token);
                        } else {
                            maskedToken = names.getRandomLastName(lookupLastName.getNameCountryCode());
                        }
                    } else {
                        if (getPseudorandom) {
                            maskedToken = names.getPseudoRandomLastName(token);
                        } else if (virtualField != null) {
                            maskedToken = virtualFieldMaskingProvider.mask(token);
                        } else {
                            maskedToken = names.getRandomLastName();
                        }
                    }
                }
            }

            builder.append(this.virtualField == null ? FormatUtils.makeTitleCase(maskedToken) : maskedToken);

            if (i < (tokens.length - 1)) {
                builder.append(this.whitespace);
            }
        }

        return builder.toString().trim();
    }
}
