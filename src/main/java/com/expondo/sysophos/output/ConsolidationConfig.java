package com.expondo.sysophos.output;

import com.expondo.sysophos.input.InputDataType;
import lombok.Builder;
import lombok.Data;
import lombok.Singular;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Complete configuration for generating a consolidated output file.
 *
 * Defines:
 * - Which columns to include in the output
 * - Where each column's data comes from
 * - How to join/merge data across different input types
 */
@Data
@Builder
public class ConsolidationConfig {

    /**
     * Name of this consolidation configuration
     */
    private String name;

    /**
     * Description of what this consolidation produces
     */
    private String description;

    /**
     * The columns to include in the output, in order
     */
    @Singular
    private List<OutputColumnConfig> columns;

    /**
     * Which InputDataType provides the primary/master SKU list.
     * Only SKUs present in this type will be included in output.
     * If null, uses union of all SKUs from all sources.
     */
    private InputDataType primarySkuSource;

    /**
     * Strategy for handling SKUs across different input types
     */
    @Builder.Default
    private SkuStrategy skuStrategy = SkuStrategy.UNION;

    /**
     * Whether to include a SKU column in the output (usually yes)
     */
    @Builder.Default
    private boolean includeSkuColumn = true;

    /**
     * Header name for the SKU column
     */
    @Builder.Default
    private String skuColumnHeader = "SKU";

    /**
     * Strategy for determining which SKUs to include in output
     */
    public enum SkuStrategy {
        /**
         * Include all SKUs from any input type (OUTER JOIN)
         */
        UNION,

        /**
         * Only include SKUs present in all input types (INNER JOIN)
         */
        INTERSECTION,

        /**
         * Only include SKUs from the primary source
         */
        PRIMARY_ONLY
    }

    /**
     * Get all InputDataTypes that are referenced by this configuration
     */
    public Set<InputDataType> getRequiredInputTypes() {
        Set<InputDataType> types = new HashSet<>();

        if (primarySkuSource != null) {
            types.add(primarySkuSource);
        }

        for (OutputColumnConfig column : columns) {
            for (OutputColumnSource source : column.getSources()) {
                // Skip computed sources - they don't reference InputDataTypes
                if (!source.isComputed() && source.getInputDataType() != null) {
                    types.add(source.getInputDataType());
                }
            }
        }

        return types;
    }

    /**
     * Validate this configuration
     */
    public void validate() {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Configuration name is required");
        }
        if (columns == null || columns.isEmpty()) {
            throw new IllegalArgumentException("At least one column is required");
        }

        // Check for duplicate field names
        Set<String> fieldNames = new HashSet<>();
        for (OutputColumnConfig column : columns) {
            column.validate();
            if (!fieldNames.add(column.getFieldName())) {
                throw new IllegalArgumentException(
                        "Duplicate field name: " + column.getFieldName());
            }
        }

        // If using PRIMARY_ONLY strategy, primary source must be set
        if (skuStrategy == SkuStrategy.PRIMARY_ONLY && primarySkuSource == null) {
            throw new IllegalArgumentException(
                    "PRIMARY_ONLY strategy requires a primarySkuSource");
        }
    }

    /**
     * Get a column by field name
     */
    public OutputColumnConfig getColumn(String fieldName) {
        return columns.stream()
                .filter(c -> c.getFieldName().equals(fieldName))
                .findFirst()
                .orElse(null);
    }
}