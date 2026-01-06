package com.expondo.sysophos.input;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Configuration for parsing a single sheet within an Excel file.
 * 
 * Multiple SheetMappingConfigs can be combined in an ExcelMappingConfig
 * to extract data from different sheets and merge them by SKU.
 */
@Data
@Builder
public class ExcelMappingConfig {
    
    /**
     * Optional name for this sheet config (for logging/debugging)
     */
    private String name;
    
    /**
     * Sheet name to read from. Takes precedence over sheetIndex if set.
     */
    private String sheetName;
    
    /**
     * Sheet index (0-based) to read from. Used if sheetName is not set.
     */
    @Builder.Default
    private Integer sheetIndex = 0;
    
    /**
     * The Excel column containing the SKU (e.g., "A", "B")
     */
    private String skuColumn;
    
    /**
     * Row number where the header is located (1-based, like Excel)
     */
    @Builder.Default
    private int headerRow = 1;
    
    /**
     * Row number where data starts (1-based, like Excel)
     * Usually headerRow + 1, but could be different if there are sub-headers
     */
    @Builder.Default
    private int dataStartRow = 2;
    
    /**
     * List of column mappings defining which columns to extract from this sheet
     */
    private List<ColumnMapping> columnMappings;
    
    /**
     * Whether to skip rows where SKU is empty
     */
    @Builder.Default
    private boolean skipEmptySkuRows = true;
    
    /**
     * Whether to trim whitespace from extracted string values
     */
    @Builder.Default
    private boolean trimValues = true;
    
    /**
     * Check if sheet name is specified
     */
    public boolean hasSheetName() {
        return sheetName != null && !sheetName.isBlank();
    }
    
    /**
     * Get a display name for logging
     */
    public String getDisplayName() {
        if (name != null) return name;
        if (hasSheetName()) return "Sheet '" + sheetName + "'";
        return "Sheet #" + sheetIndex;
    }
}
