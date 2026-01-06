package com.expondo.sysophos.output;

import com.expondo.sysophos.input.InputDataType;
import lombok.Builder;
import lombok.Data;
import lombok.Singular;

import java.util.List;

/**
 * Configuration for a single column in the consolidated output Excel file.
 *
 * Each column can either:
 * - Pull data directly from one source (DIRECT formula)
 * - Calculate a value from multiple sources (SUM, SUBTRACT, etc.)
 */
@Data
@Builder
public class OutputColumnConfig {

    /**
     * The header name displayed in the Excel file
     */
    private String headerName;

    /**
     * Internal field name (used for referencing this column)
     */
    private String fieldName;

    /**
     * The data type of this column
     */
    private OutputDataType dataType;

    /**
     * The formula type to apply
     */
    @Builder.Default
    private FormulaType formulaType = FormulaType.DIRECT;

    /**
     * The data sources for this column.
     * - For DIRECT: exactly one source
     * - For formulas: multiple sources as needed
     */
    @Singular
    private List<OutputColumnSource> sources;

    /**
     * Optional: separator for CONCAT formula
     */
    private String concatSeparator;

    /**
     * Optional: Excel column width (in characters)
     */
    private Integer columnWidth;

    /**
     * Optional: Number format pattern for Excel (e.g., "#,##0.00")
     */
    private String numberFormat;

    /**
     * Whether this column should be hidden in the output (used for intermediate calculations)
     */
    @Builder.Default
    private boolean hidden = false;

    /**
     * Supported data types for output columns
     */
    public enum OutputDataType {
        STRING,
        INTEGER,
        DECIMAL,
        DATE,
        BOOLEAN
    }

    // ========== Factory Methods for Common Patterns ==========

    /**
     * Create a direct string column from a single source
     */
    public static OutputColumnConfig directString(String header, String fieldName,
                                                  InputDataType sourceType, String sourceField) {
        return OutputColumnConfig.builder()
                .headerName(header)
                .fieldName(fieldName)
                .dataType(OutputDataType.STRING)
                .formulaType(FormulaType.DIRECT)
                .source(OutputColumnSource.from(sourceType, sourceField))
                .build();
    }

    /**
     * Create a direct integer column from a single source
     */
    public static OutputColumnConfig directInteger(String header, String fieldName,
                                                   InputDataType sourceType, String sourceField) {
        return OutputColumnConfig.builder()
                .headerName(header)
                .fieldName(fieldName)
                .dataType(OutputDataType.INTEGER)
                .formulaType(FormulaType.DIRECT)
                .source(OutputColumnSource.from(sourceType, sourceField))
                .build();
    }

    /**
     * Create a direct decimal column from a single source
     */
    public static OutputColumnConfig directDecimal(String header, String fieldName,
                                                   InputDataType sourceType, String sourceField) {
        return OutputColumnConfig.builder()
                .headerName(header)
                .fieldName(fieldName)
                .dataType(OutputDataType.DECIMAL)
                .formulaType(FormulaType.DIRECT)
                .source(OutputColumnSource.from(sourceType, sourceField))
                .build();
    }

    /**
     * Create a SUM column from multiple sources
     */
    public static OutputColumnConfig sum(String header, String fieldName,
                                         List<OutputColumnSource> sources) {
        return OutputColumnConfig.builder()
                .headerName(header)
                .fieldName(fieldName)
                .dataType(OutputDataType.DECIMAL)
                .formulaType(FormulaType.SUM)
                .sources(sources)
                .build();
    }

    /**
     * Create a SUM column from sources of the same field across different types
     */
    public static OutputColumnConfig sumField(String header, String fieldName,
                                              String sourceField, InputDataType... types) {
        OutputColumnConfig.OutputColumnConfigBuilder builder = OutputColumnConfig.builder()
                .headerName(header)
                .fieldName(fieldName)
                .dataType(OutputDataType.DECIMAL)
                .formulaType(FormulaType.SUM);

        for (InputDataType type : types) {
            builder.source(OutputColumnSource.from(type, sourceField));
        }

        return builder.build();
    }

    /**
     * Create a SUBTRACT column (first - second)
     */
    public static OutputColumnConfig subtract(String header, String fieldName,
                                              OutputColumnSource minuend, OutputColumnSource subtrahend) {
        return OutputColumnConfig.builder()
                .headerName(header)
                .fieldName(fieldName)
                .dataType(OutputDataType.DECIMAL)
                .formulaType(FormulaType.SUBTRACT)
                .source(minuend)
                .source(subtrahend)
                .build();
    }

    /**
     * Create a COALESCE column (first non-null value)
     */
    public static OutputColumnConfig coalesce(String header, String fieldName,
                                              OutputDataType dataType, List<OutputColumnSource> sources) {
        return OutputColumnConfig.builder()
                .headerName(header)
                .fieldName(fieldName)
                .dataType(dataType)
                .formulaType(FormulaType.COALESCE)
                .sources(sources)
                .build();
    }

    /**
     * Create a formula with additions and subtractions.
     * Example: totalStock + inbound - forecast
     *
     * @param header The column header
     * @param fieldName The field name
     * @param addSources Sources to add (positive)
     * @param subtractSources Sources to subtract (negative)
     */
    public static OutputColumnConfig addSubtract(String header, String fieldName,
                                                 List<OutputColumnSource> addSources, List<OutputColumnSource> subtractSources) {

        OutputColumnConfigBuilder builder = OutputColumnConfig.builder()
                .headerName(header)
                .fieldName(fieldName)
                .dataType(OutputDataType.DECIMAL)
                .formulaType(FormulaType.SUM_WITH_SIGNS);

        // Add positive sources (multiplier = 1.0)
        for (OutputColumnSource source : addSources) {
            builder.source(OutputColumnSource.builder()
                    .inputDataType(source.getInputDataType())
                    .fieldName(source.getFieldName())
                    .defaultValue(source.getDefaultValue())
                    .multiplier(1.0)
                    .computed(source.isComputed())
                    .build());
        }

        // Add negative sources (multiplier = -1.0)
        for (OutputColumnSource source : subtractSources) {
            builder.source(OutputColumnSource.builder()
                    .inputDataType(source.getInputDataType())
                    .fieldName(source.getFieldName())
                    .defaultValue(source.getDefaultValue())
                    .multiplier(-1.0)
                    .computed(source.isComputed())
                    .build());
        }

        return builder.build();
    }

    /**
     * Create a CLAMP_MIN column: MAX(value, min)
     */
    public static OutputColumnConfig clampToMin(String header, String fieldName,
                                                String computedSourceField, double minValue) {
        return OutputColumnConfig.builder()
                .headerName(header)
                .fieldName(fieldName)
                .dataType(OutputDataType.DECIMAL)
                .formulaType(FormulaType.CLAMP_MIN)
                .source(OutputColumnSource.fromComputed(computedSourceField))
                .source(OutputColumnSource.builder()
                        .computed(false)
                        .fieldName("minValue")
                        .defaultValue(minValue)
                        .build())
                .build();
    }

    /**
     * Validate this configuration
     */
    public void validate() {
        if (headerName == null || headerName.isBlank()) {
            throw new IllegalArgumentException("Header name is required");
        }
        if (fieldName == null || fieldName.isBlank()) {
            throw new IllegalArgumentException("Field name is required");
        }
        if (dataType == null) {
            throw new IllegalArgumentException("Data type is required");
        }
        if (sources == null || sources.isEmpty()) {
            throw new IllegalArgumentException("At least one source is required");
        }

        // Validate source count based on formula type
        switch (formulaType) {
            case DIRECT, COALESCE, SUM_WITH_SIGNS, CLAMP_MIN -> {
                // Any number of sources OK
            }
            case SUBTRACT, DIVIDE -> {
                if (sources.size() != 2) {
                    throw new IllegalArgumentException(
                            formulaType + " requires exactly 2 sources, got " + sources.size());
                }
            }
            case IF_POSITIVE -> {
                if (sources.size() != 3) {
                    throw new IllegalArgumentException(
                            "IF_POSITIVE requires exactly 3 sources (condition, then, else)");
                }
            }
            default -> {
                // SUM, MULTIPLY, AVERAGE, MIN, MAX, CONCAT can have any number
            }
        }
    }
}