package com.fanout.config;

import java.util.List;

/**
 * Fixed-width file configuration.
 */
public class FixedWidthConfig {
    private List<Integer> fieldLengths;
    private List<String> fieldNames;

    public List<Integer> getFieldLengths() {
        return fieldLengths;
    }

    public void setFieldLengths(List<Integer> fieldLengths) {
        this.fieldLengths = fieldLengths;
    }

    public List<String> getFieldNames() {
        return fieldNames;
    }

    public void setFieldNames(List<String> fieldNames) {
        this.fieldNames = fieldNames;
    }
}
