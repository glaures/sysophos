package com.expondo.sysophos.input;

import lombok.Builder;
import lombok.Data;
import lombok.Singular;

import java.util.List;

/**
 * Complete mapping configuration for an InputDataType.
 * 
 * Can contain multiple ExcelMappingConfigs to extract data from different sheets.
 * Data from all sheets is merged by SKU into a single ExtractedRow per SKU.
 */
@Data
@Builder
public class InputTypeMappingConfig {
    
    /**
     * The InputDataType this config applies to
     */
    private InputDataType inputDataType;
    
    /**
     * List of sheet configurations.
     * Each config defines which sheet to read and which columns to extract.
     * Data from all sheets is merged by SKU.
     */
    @Singular
    private List<ExcelMappingConfig> sheetConfigs;
    
    /**
     * Strategy for handling conflicts when the same field is extracted from multiple sheets.
     * Default: FIRST_WINS (keep the value from the first sheet that has it)
     */
    @Builder.Default
    private MergeStrategy mergeStrategy = MergeStrategy.FIRST_WINS;
    
    /**
     * Whether SKUs must exist in all sheets (INNER join) or any sheet (OUTER join).
     * Default: ANY_SHEET (include SKU if it exists in at least one sheet)
     */
    @Builder.Default
    private SkuJoinStrategy skuJoinStrategy = SkuJoinStrategy.ANY_SHEET;
    
    /**
     * Strategy for handling field conflicts when merging data from multiple sheets
     */
    public enum MergeStrategy {
        /** Keep the first non-null value encountered */
        FIRST_WINS,
        /** Keep the last non-null value encountered */
        LAST_WINS,
        /** Throw an error if conflicting values are found */
        ERROR_ON_CONFLICT
    }
    
    /**
     * Strategy for joining SKUs across sheets
     */
    public enum SkuJoinStrategy {
        /** Include SKU if it exists in at least one sheet (UNION) */
        ANY_SHEET,
        /** Include SKU only if it exists in all sheets (INTERSECTION) */
        ALL_SHEETS,
        /** Include SKU only if it exists in the first sheet */
        FIRST_SHEET_ONLY
    }
    
    /**
     * Check if this config has multiple sheets
     */
    public boolean isMultiSheet() {
        return sheetConfigs != null && sheetConfigs.size() > 1;
    }
    
    /**
     * Get the first sheet config (convenience for single-sheet configs)
     */
    public ExcelMappingConfig getFirstSheetConfig() {
        if (sheetConfigs == null || sheetConfigs.isEmpty()) {
            throw new IllegalStateException("No sheet configs defined for " + inputDataType);
        }
        return sheetConfigs.get(0);
    }
}
