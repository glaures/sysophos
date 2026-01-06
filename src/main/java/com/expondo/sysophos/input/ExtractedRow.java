package com.expondo.sysophos.input;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.HashMap;
import java.util.Map;

/**
 * Entity representing a single extracted row from an Excel file.
 *
 * The SKU is stored separately for efficient querying and indexing.
 * All other extracted values are stored as a JSON map for flexibility.
 */
@Entity
@Table(name = "extracted_row", indexes = {
        @Index(name = "idx_extracted_row_input_data", columnList = "input_data_id"),
        @Index(name = "idx_extracted_row_sku", columnList = "sku"),
        @Index(name = "idx_extracted_row_input_sku", columnList = "input_data_id, sku")
})
@Data
@NoArgsConstructor
public class ExtractedRow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Reference to the InputData (upload metadata) this row belongs to
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "input_data_id", nullable = false)
    private InputData inputData;

    /**
     * The SKU from this row - stored separately for efficient querying
     */
    @Column(nullable = false)
    private String sku;

    /**
     * The original row number in the Excel file (1-based, like Excel)
     */
    @Column(nullable = false)
    private int sourceRowNumber;

    /**
     * All extracted data as a JSON map.
     * Keys are the fieldNames from ColumnMapping.
     * Values are the extracted cell values (as strings for simplicity,
     * type conversion happens at query time if needed).
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSON")
    private Map<String, Object> data = new HashMap<>();

    /**
     * Constructor for creating a new extracted row
     */
    public ExtractedRow(InputData inputData, String sku, int sourceRowNumber) {
        this.inputData = inputData;
        this.sku = sku;
        this.sourceRowNumber = sourceRowNumber;
    }

    /**
     * Add a value to the data map
     */
    public void putValue(String fieldName, Object value) {
        if (value != null) {
            this.data.put(fieldName, value);
        }
    }

    /**
     * Get a value from the data map
     */
    public Object getValue(String fieldName) {
        return this.data.get(fieldName);
    }

    /**
     * Get a string value from the data map
     */
    public String getStringValue(String fieldName) {
        Object value = this.data.get(fieldName);
        return value != null ? value.toString() : null;
    }

    /**
     * Get an integer value from the data map
     */
    public Integer getIntegerValue(String fieldName) {
        Object value = this.data.get(fieldName);
        if (value == null) return null;
        if (value instanceof Number) return ((Number) value).intValue();
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Get a decimal value from the data map
     */
    public Double getDecimalValue(String fieldName) {
        Object value = this.data.get(fieldName);
        if (value == null) return null;
        if (value instanceof Number) return ((Number) value).doubleValue();
        try {
            return Double.parseDouble(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}