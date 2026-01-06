package com.expondo.sysophos.input;

import lombok.Builder;
import lombok.Data;

/**
 * Defines the mapping of a single Excel column to a data field.
 * 
 * Example: Column "C" contains "Quantity" data
 */
@Data
@Builder
public class ColumnMapping {
    
    /**
     * The Excel column letter (e.g., "A", "B", "AA")
     */
    private String excelColumn;
    
    /**
     * The target field name in the extracted data (used as key in the data map)
     */
    private String fieldName;
    
    /**
     * Human-readable display name for this field
     */
    private String displayName;
    
    /**
     * The expected data type for validation and conversion
     */
    private DataType dataType;
    
    /**
     * Whether this field is required (non-empty)
     */
    private boolean required;
    
    /**
     * Supported data types for extracted values
     */
    public enum DataType {
        STRING,
        INTEGER,
        DECIMAL,
        DATE,
        BOOLEAN
    }
    
    /**
     * Convenience factory for simple string columns
     */
    public static ColumnMapping string(String excelColumn, String fieldName, String displayName) {
        return ColumnMapping.builder()
                .excelColumn(excelColumn)
                .fieldName(fieldName)
                .displayName(displayName)
                .dataType(DataType.STRING)
                .required(false)
                .build();
    }
    
    /**
     * Convenience factory for required string columns
     */
    public static ColumnMapping requiredString(String excelColumn, String fieldName, String displayName) {
        return ColumnMapping.builder()
                .excelColumn(excelColumn)
                .fieldName(fieldName)
                .displayName(displayName)
                .dataType(DataType.STRING)
                .required(true)
                .build();
    }
    
    /**
     * Convenience factory for integer columns
     */
    public static ColumnMapping integer(String excelColumn, String fieldName, String displayName) {
        return ColumnMapping.builder()
                .excelColumn(excelColumn)
                .fieldName(fieldName)
                .displayName(displayName)
                .dataType(DataType.INTEGER)
                .required(false)
                .build();
    }
    
    /**
     * Convenience factory for decimal columns
     */
    public static ColumnMapping decimal(String excelColumn, String fieldName, String displayName) {
        return ColumnMapping.builder()
                .excelColumn(excelColumn)
                .fieldName(fieldName)
                .displayName(displayName)
                .dataType(DataType.DECIMAL)
                .required(false)
                .build();
    }
}
