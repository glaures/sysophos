package com.expondo.sysophos.output;

import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a single consolidated row in the output.
 * 
 * Contains the SKU and all calculated/extracted values for that SKU.
 */
@Data
public class ConsolidatedRow {
    
    /**
     * The SKU for this row
     */
    private final String sku;
    
    /**
     * Row number in the output (1-based)
     */
    private int rowNumber;
    
    /**
     * All values for this row, keyed by field name.
     * Uses LinkedHashMap to preserve insertion order.
     */
    private final Map<String, Object> values = new LinkedHashMap<>();
    
    public ConsolidatedRow(String sku) {
        this.sku = sku;
    }
    
    /**
     * Set a value for a field
     */
    public void setValue(String fieldName, Object value) {
        values.put(fieldName, value);
    }
    
    /**
     * Get a value by field name
     */
    public Object getValue(String fieldName) {
        return values.get(fieldName);
    }
    
    /**
     * Get a string value
     */
    public String getStringValue(String fieldName) {
        Object value = values.get(fieldName);
        return value != null ? value.toString() : null;
    }
    
    /**
     * Get an integer value
     */
    public Integer getIntegerValue(String fieldName) {
        Object value = values.get(fieldName);
        if (value == null) return null;
        if (value instanceof Number) return ((Number) value).intValue();
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    /**
     * Get a decimal value
     */
    public Double getDecimalValue(String fieldName) {
        Object value = values.get(fieldName);
        if (value == null) return null;
        if (value instanceof Number) return ((Number) value).doubleValue();
        try {
            return Double.parseDouble(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    /**
     * Check if this row has a value for a field
     */
    public boolean hasValue(String fieldName) {
        return values.containsKey(fieldName) && values.get(fieldName) != null;
    }
    
    /**
     * Get all field names
     */
    public java.util.Set<String> getFieldNames() {
        return values.keySet();
    }
}
