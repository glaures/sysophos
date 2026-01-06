package com.expondo.sysophos.output;

/**
 * Types of formulas that can be applied when consolidating data from multiple sources.
 */
public enum FormulaType {

    /**
     * No formula - direct value from a single source
     */
    DIRECT,

    /**
     * Sum of multiple numeric values
     */
    SUM,

    /**
     * Sum with signs: add positive sources, subtract negative ones.
     * Sources can be marked as negative via OutputColumnSource.multiplier.
     * Example: A + B - C - D
     */
    SUM_WITH_SIGNS,

    /**
     * Difference between two values (first - second)
     */
    SUBTRACT,

    /**
     * Product of multiple numeric values
     */
    MULTIPLY,

    /**
     * Division of two values (first / second)
     */
    DIVIDE,

    /**
     * Average of multiple numeric values
     */
    AVERAGE,

    /**
     * Minimum of multiple numeric values
     */
    MIN,

    /**
     * Maximum of multiple numeric values
     */
    MAX,

    /**
     * Concatenate string values with a separator
     */
    CONCAT,

    /**
     * Return the first non-null value from the sources
     */
    COALESCE,

    /**
     * Conditional: IF source1 > 0 THEN source2 ELSE source3
     */
    IF_POSITIVE,

    /**
     * Clamp value to minimum: MAX(value, min)
     * First source is the value, second source (or default) is the minimum
     */
    CLAMP_MIN,

    /**
     * Custom formula expression (for future extension)
     */
    CUSTOM
}