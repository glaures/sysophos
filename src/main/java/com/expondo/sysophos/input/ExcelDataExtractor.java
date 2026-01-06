package com.expondo.sysophos.input;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

/**
 * Service for extracting data from Excel files based on mapping configurations.
 * 
 * Supports extracting data from multiple sheets and merging by SKU.
 */
@Service
@Slf4j
public class ExcelDataExtractor {

    private final ExcelMappingRegistry mappingRegistry;
    private final DataFormatter dataFormatter = new DataFormatter();

    public ExcelDataExtractor(ExcelMappingRegistry mappingRegistry) {
        this.mappingRegistry = mappingRegistry;
    }

    /**
     * Extract data from an Excel file based on its InputDataType configuration.
     * 
     * @param inputStream The Excel file input stream
     * @param inputData The InputData entity (for linking extracted rows)
     * @return List of extracted rows (merged by SKU if multi-sheet)
     * @throws IOException if reading fails
     * @throws IllegalArgumentException if no config exists for the type
     */
    public List<ExtractedRow> extractData(InputStream inputStream, InputData inputData) throws IOException {
        InputTypeMappingConfig config = mappingRegistry.getConfigOrThrow(inputData.getInputType());
        return extractData(inputStream, inputData, config);
    }

    /**
     * Extract data from an Excel file using a specific configuration.
     * Handles single or multiple sheets and merges data by SKU.
     * 
     * @param inputStream The Excel file input stream
     * @param inputData The InputData entity (for linking extracted rows)
     * @param config The mapping configuration to use
     * @return List of extracted rows (merged by SKU if multi-sheet)
     * @throws IOException if reading fails
     */
    public List<ExtractedRow> extractData(InputStream inputStream, InputData inputData, InputTypeMappingConfig config) 
            throws IOException {
        
        try (Workbook workbook = new XSSFWorkbook(inputStream)) {
            
            if (config.isMultiSheet()) {
                return extractAndMergeMultiSheet(workbook, inputData, config);
            } else {
                return extractSingleSheet(workbook, inputData, config.getFirstSheetConfig());
            }
        }
    }

    /**
     * Extract data from multiple sheets and merge by SKU
     */
    private List<ExtractedRow> extractAndMergeMultiSheet(Workbook workbook, InputData inputData, 
            InputTypeMappingConfig config) {
        
        // Map to collect data by SKU across all sheets
        Map<String, ExtractedRow> rowsBySku = new LinkedHashMap<>();
        // Track which SKUs came from which sheet (for join strategy)
        Map<String, Set<Integer>> skuSheetPresence = new HashMap<>();
        
        int sheetIndex = 0;
        for (ExcelMappingConfig sheetConfig : config.getSheetConfigs()) {
            log.info("Extracting from {} (config {})", sheetConfig.getDisplayName(), sheetIndex + 1);
            
            Sheet sheet = resolveSheet(workbook, sheetConfig);
            if (sheet == null) {
                log.warn("Sheet not found for config: {}", sheetConfig.getDisplayName());
                sheetIndex++;
                continue;
            }
            
            // Extract rows from this sheet
            Map<String, Map<String, Object>> sheetData = extractSheetData(sheet, sheetConfig);
            
            // Merge into main collection
            final int currentSheetIndex = sheetIndex;
            for (Map.Entry<String, Map<String, Object>> entry : sheetData.entrySet()) {
                String sku = entry.getKey();
                Map<String, Object> data = entry.getValue();
                
                // Track sheet presence
                skuSheetPresence.computeIfAbsent(sku, k -> new HashSet<>()).add(currentSheetIndex);
                
                // Get or create row
                ExtractedRow row = rowsBySku.computeIfAbsent(sku, k -> {
                    ExtractedRow newRow = new ExtractedRow(inputData, sku, 0); // Row number set later
                    return newRow;
                });
                
                // Merge data according to strategy
                mergeData(row, data, config.getMergeStrategy());
            }
            
            sheetIndex++;
        }
        
        // Apply SKU join strategy
        List<ExtractedRow> result = applyJoinStrategy(rowsBySku, skuSheetPresence, 
                config.getSkuJoinStrategy(), config.getSheetConfigs().size());
        
        // Set row numbers
        int rowNum = 1;
        for (ExtractedRow row : result) {
            row.setSourceRowNumber(rowNum++);
        }
        
        log.info("Multi-sheet extraction complete: {} unique SKUs extracted from {} sheets", 
                result.size(), config.getSheetConfigs().size());
        
        return result;
    }

    /**
     * Extract data from a single sheet into a map by SKU
     */
    private Map<String, Map<String, Object>> extractSheetData(Sheet sheet, ExcelMappingConfig config) {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        
        int skuColumnIndex = columnLetterToIndex(config.getSkuColumn());
        int lastRowNum = sheet.getLastRowNum();
        int dataStartRow = config.getDataStartRow() - 1; // Convert to 0-based
        
        int processedRows = 0;
        int skippedRows = 0;
        
        for (int rowNum = dataStartRow; rowNum <= lastRowNum; rowNum++) {
            Row row = sheet.getRow(rowNum);
            
            if (row == null) {
                skippedRows++;
                continue;
            }
            
            // Extract SKU
            Cell skuCell = row.getCell(skuColumnIndex);
            String sku = getCellValueAsString(skuCell, config.isTrimValues());
            
            // Skip rows with empty SKU if configured
            if (config.isSkipEmptySkuRows() && (sku == null || sku.isBlank())) {
                skippedRows++;
                continue;
            }
            
            // Extract all mapped columns
            Map<String, Object> rowData = new HashMap<>();
            for (ColumnMapping mapping : config.getColumnMappings()) {
                int colIndex = columnLetterToIndex(mapping.getExcelColumn());
                Cell cell = row.getCell(colIndex);
                Object value = extractCellValue(cell, mapping, config.isTrimValues());
                
                if (value != null) {
                    rowData.put(mapping.getFieldName(), value);
                }
            }
            
            // Handle duplicate SKUs within same sheet (keep first or merge)
            if (result.containsKey(sku)) {
                // Merge with existing data for this SKU
                Map<String, Object> existing = result.get(sku);
                for (Map.Entry<String, Object> e : rowData.entrySet()) {
                    existing.putIfAbsent(e.getKey(), e.getValue());
                }
            } else {
                result.put(sku, rowData);
            }
            
            processedRows++;
            
            if (processedRows % 10000 == 0) {
                log.info("Processed {} rows from sheet '{}'...", processedRows, sheet.getSheetName());
            }
        }
        
        log.debug("Sheet '{}': {} rows processed, {} skipped, {} unique SKUs", 
                sheet.getSheetName(), processedRows, skippedRows, result.size());
        
        return result;
    }

    /**
     * Extract data from a single sheet (simple case, no merging)
     */
    private List<ExtractedRow> extractSingleSheet(Workbook workbook, InputData inputData, 
            ExcelMappingConfig config) {
        
        List<ExtractedRow> extractedRows = new ArrayList<>();
        
        Sheet sheet = resolveSheet(workbook, config);
        if (sheet == null) {
            throw new IllegalArgumentException("Could not find sheet for config: " + config.getDisplayName());
        }
        
        int skuColumnIndex = columnLetterToIndex(config.getSkuColumn());
        int lastRowNum = sheet.getLastRowNum();
        int dataStartRow = config.getDataStartRow() - 1; // Convert to 0-based
        
        log.info("Extracting from sheet '{}', rows {} to {} (SKU column: {})",
                sheet.getSheetName(), config.getDataStartRow(), lastRowNum + 1, config.getSkuColumn());
        
        int processedRows = 0;
        int skippedRows = 0;
        
        for (int rowNum = dataStartRow; rowNum <= lastRowNum; rowNum++) {
            Row row = sheet.getRow(rowNum);
            
            if (row == null) {
                skippedRows++;
                continue;
            }
            
            // Extract SKU
            Cell skuCell = row.getCell(skuColumnIndex);
            String sku = getCellValueAsString(skuCell, config.isTrimValues());
            
            // Skip rows with empty SKU if configured
            if (config.isSkipEmptySkuRows() && (sku == null || sku.isBlank())) {
                skippedRows++;
                continue;
            }
            
            // Create extracted row
            ExtractedRow extractedRow = new ExtractedRow(inputData, sku, rowNum + 1);
            
            // Extract all mapped columns
            for (ColumnMapping mapping : config.getColumnMappings()) {
                int colIndex = columnLetterToIndex(mapping.getExcelColumn());
                Cell cell = row.getCell(colIndex);
                Object value = extractCellValue(cell, mapping, config.isTrimValues());
                
                if (value != null) {
                    extractedRow.putValue(mapping.getFieldName(), value);
                } else if (mapping.isRequired()) {
                    log.warn("Required field '{}' is empty at row {}", mapping.getFieldName(), rowNum + 1);
                }
            }
            
            extractedRows.add(extractedRow);
            processedRows++;
            
            if (processedRows % 10000 == 0) {
                log.info("Processed {} rows...", processedRows);
            }
        }
        
        log.info("Extraction complete: {} rows extracted, {} rows skipped", processedRows, skippedRows);
        
        return extractedRows;
    }

    /**
     * Merge data into an existing row according to the merge strategy
     */
    private void mergeData(ExtractedRow row, Map<String, Object> newData, 
            InputTypeMappingConfig.MergeStrategy strategy) {
        
        for (Map.Entry<String, Object> entry : newData.entrySet()) {
            String field = entry.getKey();
            Object newValue = entry.getValue();
            Object existingValue = row.getValue(field);
            
            if (existingValue == null) {
                // No conflict, just set the value
                row.putValue(field, newValue);
            } else if (newValue != null) {
                // Both have values - apply strategy
                switch (strategy) {
                    case FIRST_WINS:
                        // Keep existing value (do nothing)
                        break;
                    case LAST_WINS:
                        row.putValue(field, newValue);
                        break;
                    case ERROR_ON_CONFLICT:
                        if (!existingValue.equals(newValue)) {
                            throw new IllegalStateException(
                                    String.format("Conflict for SKU '%s' field '%s': '%s' vs '%s'",
                                            row.getSku(), field, existingValue, newValue));
                        }
                        break;
                }
            }
        }
    }

    /**
     * Apply the SKU join strategy to filter results
     */
    private List<ExtractedRow> applyJoinStrategy(Map<String, ExtractedRow> rowsBySku,
            Map<String, Set<Integer>> skuSheetPresence,
            InputTypeMappingConfig.SkuJoinStrategy strategy,
            int totalSheets) {
        
        return switch (strategy) {
            case ANY_SHEET -> new ArrayList<>(rowsBySku.values());
            
            case ALL_SHEETS -> rowsBySku.entrySet().stream()
                    .filter(e -> skuSheetPresence.get(e.getKey()).size() == totalSheets)
                    .map(Map.Entry::getValue)
                    .toList();
            
            case FIRST_SHEET_ONLY -> rowsBySku.entrySet().stream()
                    .filter(e -> skuSheetPresence.get(e.getKey()).contains(0))
                    .map(Map.Entry::getValue)
                    .toList();
        };
    }

    /**
     * Resolve the sheet to read based on configuration
     */
    private Sheet resolveSheet(Workbook workbook, ExcelMappingConfig config) {
        if (config.hasSheetName()) {
            Sheet sheet = workbook.getSheet(config.getSheetName());
            if (sheet == null) {
                log.warn("Sheet '{}' not found, falling back to index", config.getSheetName());
            } else {
                return sheet;
            }
        }
        
        Integer index = config.getSheetIndex();
        if (index != null && index >= 0 && index < workbook.getNumberOfSheets()) {
            return workbook.getSheetAt(index);
        }
        
        return workbook.getSheetAt(0); // Default to first sheet
    }

    /**
     * Extract a cell value based on the column mapping's data type
     */
    private Object extractCellValue(Cell cell, ColumnMapping mapping, boolean trim) {
        if (cell == null) {
            return null;
        }
        
        try {
            return switch (mapping.getDataType()) {
                case STRING -> getCellValueAsString(cell, trim);
                case INTEGER -> getCellValueAsInteger(cell);
                case DECIMAL -> getCellValueAsDecimal(cell);
                case DATE -> getCellValueAsDateString(cell);
                case BOOLEAN -> getCellValueAsBoolean(cell);
            };
        } catch (Exception e) {
            log.warn("Error extracting {} value from cell {}{}: {}",
                    mapping.getDataType(), mapping.getExcelColumn(), cell.getRowIndex() + 1, e.getMessage());
            return getCellValueAsString(cell, trim);
        }
    }

    /**
     * Get cell value as string
     */
    private String getCellValueAsString(Cell cell, boolean trim) {
        if (cell == null) {
            return null;
        }
        
        String value = dataFormatter.formatCellValue(cell);
        
        if (trim && value != null) {
            value = value.trim();
        }
        
        return value.isEmpty() ? null : value;
    }

    /**
     * Get cell value as integer
     */
    private Integer getCellValueAsInteger(Cell cell) {
        if (cell == null) {
            return null;
        }
        
        return switch (cell.getCellType()) {
            case NUMERIC -> (int) cell.getNumericCellValue();
            case STRING -> {
                String str = cell.getStringCellValue().trim();
                yield str.isEmpty() ? null : Integer.parseInt(str.replaceAll("[^\\d-]", ""));
            }
            case FORMULA -> {
                try {
                    yield (int) cell.getNumericCellValue();
                } catch (Exception e) {
                    yield null;
                }
            }
            default -> null;
        };
    }

    /**
     * Get cell value as decimal (Double)
     */
    private Double getCellValueAsDecimal(Cell cell) {
        if (cell == null) {
            return null;
        }
        
        return switch (cell.getCellType()) {
            case NUMERIC -> cell.getNumericCellValue();
            case STRING -> {
                String str = cell.getStringCellValue().trim();
                yield str.isEmpty() ? null : Double.parseDouble(str.replaceAll("[^\\d.,-]", "").replace(",", "."));
            }
            case FORMULA -> {
                try {
                    yield cell.getNumericCellValue();
                } catch (Exception e) {
                    yield null;
                }
            }
            default -> null;
        };
    }

    /**
     * Get cell value as date string (ISO format)
     */
    private String getCellValueAsDateString(Cell cell) {
        if (cell == null) {
            return null;
        }
        
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate().toString();
        }
        
        return getCellValueAsString(cell, true);
    }

    /**
     * Get cell value as boolean
     */
    private Boolean getCellValueAsBoolean(Cell cell) {
        if (cell == null) {
            return null;
        }
        
        return switch (cell.getCellType()) {
            case BOOLEAN -> cell.getBooleanCellValue();
            case STRING -> {
                String str = cell.getStringCellValue().trim().toLowerCase();
                yield switch (str) {
                    case "true", "yes", "ja", "1", "x" -> true;
                    case "false", "no", "nein", "0", "" -> false;
                    default -> null;
                };
            }
            case NUMERIC -> cell.getNumericCellValue() != 0;
            default -> null;
        };
    }

    /**
     * Convert Excel column letter to 0-based index
     */
    private int columnLetterToIndex(String column) {
        return CellReference.convertColStringToIndex(column.toUpperCase());
    }
}
