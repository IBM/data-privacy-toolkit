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
package com.ibm.research.drl.dpt.util;

import java.io.Serializable;
import java.security.SecureRandom;
import java.util.*;

/**
 * A map that supports random key/value selection.
 *
 * @param <K> the type parameter for keys
 * @param <V> the type parameter for values
 */
public class MapWithRandomPick<K, V> implements Serializable {
    /** The underlying map. */
    private final Map<K, V> map;
    /** Ordered list of keys used for random selection. */
    private final List<K> keyList = new ArrayList<K>();
    /** Secure random source. */
    private final SecureRandom random;

    /**
     * Instantiates a new Map with random pick.
     *
     * @param map the map
     */
    public MapWithRandomPick(Map<K, V> map) {
        this.map = map;
        this.random = new SecureRandom();
    }

    /**
     * Sets key list.
     */
    public void setKeyList() {
        Iterator<K> iterator = map.keySet().iterator();

        keyList.clear();
        while (iterator.hasNext()) {
            K item = iterator.next();
            keyList.add(item);
        }
    }

    /**
     * Returns an unmodifiable view of the underlying map.
     *
     * @return the map
     */
    public Map<K, V> getMap() {
        return Collections.unmodifiableMap(this.map);
    }

    /**
     * Returns the value mapped to the given key.
     *
     * @param key the key
     * @return the value, or {@code null}
     */
    public V get(Object key) {
        return this.map.get(key);
    }

    /**
     * Returns whether the given key is present.
     *
     * @param key the key
     * @return true if the key is present
     */
    public boolean containsKey(Object key) {
        return this.map.containsKey(key);
    }

    /**
     * Associates the given value with the given key.
     *
     * @param key   the key
     * @param value the value
     * @return the previous value, or {@code null}
     */
    public V put(K key, V value) {
        return this.map.put(key, value);
    }

    /**
     * Copies all the mappings of the given map.
     *
     * @param mappings the mappings to copy
     */
    public void putAll(Map<? extends K, ? extends V> mappings) {
        this.map.putAll(mappings);
    }

    /**
     * Returns the values of the underlying map.
     *
     * @return the values
     */
    public Collection<V> values() {
        return this.map.values();
    }

    /**
     * Gets random key.
     *
     * @return the random key
     */
    public K getRandomKey() {
        int index = random.nextInt(keyList.size());
        return keyList.get(index);
    }

    /**
     * Gets random value.
     *
     * @return the random value
     */
    public V getRandomValue() {
        K key = getRandomKey();
        return map.get(key);
    }
}
