package com.expondo.sysophos.output;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Evaluates formulas for consolidated output columns.
 *
 * Takes a list of source values and applies the formula to produce a result.
 */
@Component
@Slf4j
public class FormulaEvaluator {

    /**
     * Evaluate a formula with the given source values.
     *
     * @param formulaType The type of formula to apply
     * @param sourceValues The values from each source, in order
     * @param config Additional configuration (e.g., concat separator)
     * @return The calculated result
     */
    public Object evaluate(FormulaType formulaType, List<Object> sourceValues, OutputColumnConfig config) {
        if (sourceValues == null || sourceValues.isEmpty()) {
            return null;
        }

        return switch (formulaType) {
            case DIRECT -> evaluateDirect(sourceValues);
            case SUM -> evaluateSum(sourceValues);
            case SUM_WITH_SIGNS -> evaluateSumWithSigns(sourceValues, config);
            case SUBTRACT -> evaluateSubtract(sourceValues);
            case MULTIPLY -> evaluateMultiply(sourceValues);
            case DIVIDE -> evaluateDivide(sourceValues);
            case AVERAGE -> evaluateAverage(sourceValues);
            case MIN -> evaluateMin(sourceValues);
            case MAX -> evaluateMax(sourceValues);
            case CONCAT -> evaluateConcat(sourceValues, config.getConcatSeparator());
            case COALESCE -> evaluateCoalesce(sourceValues);
            case IF_POSITIVE -> evaluateIfPositive(sourceValues);
            case CLAMP_MIN -> evaluateClampMin(sourceValues);
            case CUSTOM -> throw new UnsupportedOperationException("Custom formulas not yet implemented");
        };
    }

    /**
     * Direct value - return the first (and only) source value
     */
    private Object evaluateDirect(List<Object> values) {
        return values.isEmpty() ? null : values.get(0);
    }

    /**
     * Sum all numeric values
     */
    private Object evaluateSum(List<Object> values) {
        List<Double> numbers = toDoubles(values);
        if (numbers.isEmpty()) {
            return null;
        }
        return numbers.stream().mapToDouble(Double::doubleValue).sum();
    }

    /**
     * Sum with signs - applies multiplier from each source.
     * This allows complex formulas like A + B + C - D - E
     */
    private Object evaluateSumWithSigns(List<Object> values, OutputColumnConfig config) {
        if (config.getSources() == null || config.getSources().isEmpty()) {
            log.warn("SUM_WITH_SIGNS requires sources with multipliers");
            return null;
        }

        double result = 0.0;
        boolean hasAnyValue = false;

        for (int i = 0; i < values.size() && i < config.getSources().size(); i++) {
            Object value = values.get(i);
            Double numValue = toDouble(value);

            if (numValue != null) {
                double multiplier = config.getSources().get(i).getMultiplier();
                result += numValue * multiplier;
                hasAnyValue = true;

                log.trace("SUM_WITH_SIGNS: {} * {} = {}, running total = {}",
                        numValue, multiplier, numValue * multiplier, result);
            }
        }

        return hasAnyValue ? result : null;
    }

    /**
     * Subtract: first value minus all others
     */
    private Object evaluateSubtract(List<Object> values) {
        List<Double> numbers = toDoubles(values);
        if (numbers.size() < 2) {
            return numbers.isEmpty() ? null : numbers.get(0);
        }

        double result = numbers.get(0);
        for (int i = 1; i < numbers.size(); i++) {
            result -= numbers.get(i);
        }
        return result;
    }

    /**
     * Multiply all numeric values
     */
    private Object evaluateMultiply(List<Object> values) {
        List<Double> numbers = toDoubles(values);
        if (numbers.isEmpty()) {
            return null;
        }
        return numbers.stream().reduce(1.0, (a, b) -> a * b);
    }

    /**
     * Divide: first value divided by second
     */
    private Object evaluateDivide(List<Object> values) {
        List<Double> numbers = toDoubles(values);
        if (numbers.size() < 2) {
            return numbers.isEmpty() ? null : numbers.get(0);
        }

        double divisor = numbers.get(1);
        if (divisor == 0) {
            log.warn("Division by zero attempted");
            return null;
        }
        return numbers.get(0) / divisor;
    }

    /**
     * Average of all numeric values
     */
    private Object evaluateAverage(List<Object> values) {
        List<Double> numbers = toDoubles(values);
        if (numbers.isEmpty()) {
            return null;
        }
        return numbers.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    /**
     * Minimum of all numeric values
     */
    private Object evaluateMin(List<Object> values) {
        List<Double> numbers = toDoubles(values);
        if (numbers.isEmpty()) {
            return null;
        }
        return numbers.stream().mapToDouble(Double::doubleValue).min().orElse(0);
    }

    /**
     * Maximum of all numeric values
     */
    private Object evaluateMax(List<Object> values) {
        List<Double> numbers = toDoubles(values);
        if (numbers.isEmpty()) {
            return null;
        }
        return numbers.stream().mapToDouble(Double::doubleValue).max().orElse(0);
    }

    /**
     * Concatenate string values
     */
    private Object evaluateConcat(List<Object> values, String separator) {
        String sep = separator != null ? separator : " ";
        return values.stream()
                .filter(Objects::nonNull)
                .map(Object::toString)
                .filter(s -> !s.isBlank())
                .collect(Collectors.joining(sep));
    }

    /**
     * Return first non-null value
     */
    private Object evaluateCoalesce(List<Object> values) {
        return values.stream()
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    /**
     * IF_POSITIVE: if first value > 0, return second, else return third
     */
    private Object evaluateIfPositive(List<Object> values) {
        if (values.size() < 3) {
            return null;
        }

        Double condition = toDouble(values.get(0));
        if (condition != null && condition > 0) {
            return values.get(1);
        } else {
            return values.get(2);
        }
    }

    /**
     * CLAMP_MIN: return max(value, min)
     * First value is the value to clamp, second value (or 0.0) is the minimum
     */
    private Object evaluateClampMin(List<Object> values) {
        if (values.isEmpty()) {
            return null;
        }

        Double value = toDouble(values.get(0));
        if (value == null) {
            return null;
        }

        double min = 0.0;
        if (values.size() > 1) {
            Double minValue = toDouble(values.get(1));
            if (minValue != null) {
                min = minValue;
            }
        }

        return Math.max(value, min);
    }

    /**
     * Convert a list of values to doubles, filtering out nulls and non-numeric values
     */
    private List<Double> toDoubles(List<Object> values) {
        return values.stream()
                .map(this::toDouble)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * Convert a single value to Double
     */
    private Double toDouble(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        try {
            String str = value.toString().trim();
            if (str.isEmpty()) {
                return null;
            }
            // Handle comma as decimal separator
            str = str.replace(",", ".");
            // Remove any non-numeric characters except minus and dot
            str = str.replaceAll("[^\\d.\\-]", "");
            return Double.parseDouble(str);
        } catch (NumberFormatException e) {
            log.trace("Could not convert '{}' to number", value);
            return null;
        }
    }

    /**
     * Convert result to the appropriate type based on output column config
     */
    public Object convertToType(Object value, OutputColumnConfig.OutputDataType targetType) {
        if (value == null) {
            return null;
        }

        return switch (targetType) {
            case STRING -> value.toString();
            case INTEGER -> {
                Double d = toDouble(value);
                yield d != null ? d.intValue() : null;
            }
            case DECIMAL -> toDouble(value);
            case DATE -> value.toString(); // Keep as string for dates
            case BOOLEAN -> {
                if (value instanceof Boolean) {
                    yield value;
                }
                String str = value.toString().toLowerCase().trim();
                yield switch (str) {
                    case "true", "yes", "ja", "1" -> true;
                    case "false", "no", "nein", "0" -> false;
                    default -> null;
                };
            }
        };
    }
}