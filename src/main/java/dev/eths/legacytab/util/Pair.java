package dev.eths.legacytab.util;

import lombok.Value;

import java.io.Serializable;

@Value
public class Pair<K, V> implements Serializable {

    K key;
    V value;

    @Override
    public String toString() {
        return key + "=" + value;
    }
}
