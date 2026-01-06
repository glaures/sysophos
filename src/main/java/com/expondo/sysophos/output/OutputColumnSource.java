package com.expondo.sysophos.output;

import com.expondo.sysophos.input.InputDataType;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class OutputColumnSource {

    private InputDataType inputDataType;
    private String fieldName;
    private Object defaultValue;

    @Builder.Default
    private double multiplier = 1.0;

    @Builder.Default
    private boolean computed = false;

    public static OutputColumnSource from(InputDataType type, String fieldName) {
        return OutputColumnSource.builder()
                .inputDataType(type)
                .fieldName(fieldName)
                .multiplier(1.0)
                .computed(false)
                .build();
    }

    public static OutputColumnSource from(InputDataType type, String fieldName, Object defaultValue) {
        return OutputColumnSource.builder()
                .inputDataType(type)
                .fieldName(fieldName)
                .defaultValue(defaultValue)
                .multiplier(1.0)
                .computed(false)
                .build();
    }

    public static OutputColumnSource subtract(InputDataType type, String fieldName) {
        return OutputColumnSource.builder()
                .inputDataType(type)
                .fieldName(fieldName)
                .multiplier(-1.0)
                .computed(false)
                .build();
    }

    public static OutputColumnSource subtract(InputDataType type, String fieldName, Object defaultValue) {
        return OutputColumnSource.builder()
                .inputDataType(type)
                .fieldName(fieldName)
                .defaultValue(defaultValue)
                .multiplier(-1.0)
                .computed(false)
                .build();
    }

    public static OutputColumnSource withMultiplier(InputDataType type, String fieldName, double multiplier) {
        return OutputColumnSource.builder()
                .inputDataType(type)
                .fieldName(fieldName)
                .multiplier(multiplier)
                .computed(false)
                .build();
    }

    public static OutputColumnSource fromComputed(String computedFieldName) {
        return OutputColumnSource.builder()
                .fieldName(computedFieldName)
                .multiplier(1.0)
                .computed(true)
                .build();
    }

    public static OutputColumnSource fromComputed(String computedFieldName, double multiplier) {
        return OutputColumnSource.builder()
                .fieldName(computedFieldName)
                .multiplier(multiplier)
                .computed(true)
                .build();
    }

    public String getSourceKey() {
        if (computed) {
            return "COMPUTED:" + fieldName;
        }
        return inputDataType.name() + ":" + fieldName;
    }
}