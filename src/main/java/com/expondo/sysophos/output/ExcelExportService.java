package com.expondo.sysophos.output;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service for exporting consolidated data to Excel files.
 */
@Service
@Slf4j
public class ExcelExportService {

    /**
     * Export consolidated rows to an Excel file.
     *
     * @param rows The consolidated rows to export
     * @param config The consolidation configuration (for column definitions)
     * @return Byte array containing the Excel file
     * @throws IOException if export fails
     */
    public byte[] exportToExcel(List<ConsolidatedRow> rows, ConsolidationConfig config) throws IOException {
        log.info("Exporting {} rows to Excel using config '{}'", rows.size(), config.getName());

        try (Workbook workbook = new SXSSFWorkbook(100); // Streaming mit 100 rows im memory
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet(config.getName());

            // Track columns for autoSizeColumn (required for SXSSFWorkbook)
            if (sheet instanceof org.apache.poi.xssf.streaming.SXSSFSheet) {
                ((org.apache.poi.xssf.streaming.SXSSFSheet) sheet).trackAllColumnsForAutoSizing();
            }

            // Create styles
            Map<String, CellStyle> styles = createStyles(workbook);

            // Create header row
            int currentRow = 0;
            Row headerRow = sheet.createRow(currentRow++);
            createHeaderRow(headerRow, config, styles.get("header"));

            // Create data rows
            CellStyle dateStyle = styles.get("date");
            CellStyle numberStyle = styles.get("number");
            CellStyle textStyle = styles.get("text");

            for (ConsolidatedRow dataRow : rows) {
                Row excelRow = sheet.createRow(currentRow++);
                createDataRow(excelRow, dataRow, config, textStyle, numberStyle, dateStyle);
            }

            // Set column widths (fixed width for performance with large files)
            int columnCount = getVisibleColumnCount(config);

            for (int i = 0; i < columnCount; i++) {
                // Set reasonable default widths instead of autoSize for better performance
                if (config.isIncludeSkuColumn() && i == 0) {
                    sheet.setColumnWidth(i, 20 * 256); // SKU column wider
                } else {
                    sheet.setColumnWidth(i, 15 * 256); // Data columns
                }
            }

            // Alternative: Use autoSizeColumn (slower but prettier)
            // Uncomment if performance is acceptable:
            /*
            for (int i = 0; i < columnCount; i++) {
                try {
                    sheet.autoSizeColumn(i);
                    int currentWidth = sheet.getColumnWidth(i);
                    sheet.setColumnWidth(i, Math.min(currentWidth + 512, 255 * 256));
                } catch (Exception e) {
                    log.warn("Could not auto-size column {}: {}", i, e.getMessage());
                    sheet.setColumnWidth(i, 15 * 256);
                }
            }
            */

            // Freeze header row
            sheet.createFreezePane(0, 1);

            // Enable auto-filter
            sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(
                    0, 0, 0, columnCount - 1));

            workbook.write(out);
            log.info("Excel export complete: {} bytes", out.size());
            return out.toByteArray();
        }
    }

    /**
     * Create cell styles for the workbook.
     */
    private Map<String, CellStyle> createStyles(Workbook workbook) {
        Map<String, CellStyle> styles = new HashMap<>();

        // Header style
        CellStyle headerStyle = workbook.createCellStyle();
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerStyle.setFont(headerFont);
        headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        headerStyle.setBorderBottom(BorderStyle.THIN);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        styles.put("header", headerStyle);

        // Text style
        CellStyle textStyle = workbook.createCellStyle();
        styles.put("text", textStyle);

        // Number style
        CellStyle numberStyle = workbook.createCellStyle();
        DataFormat format = workbook.createDataFormat();
        numberStyle.setDataFormat(format.getFormat("#,##0.00"));
        styles.put("number", numberStyle);

        // Date style
        CellStyle dateStyle = workbook.createCellStyle();
        dateStyle.setDataFormat(format.getFormat("yyyy-mm-dd"));
        styles.put("date", dateStyle);

        // Integer style
        CellStyle integerStyle = workbook.createCellStyle();
        integerStyle.setDataFormat(format.getFormat("#,##0"));
        styles.put("integer", integerStyle);

        return styles;
    }

    /**
     * Create the header row.
     */
    private void createHeaderRow(Row row, ConsolidationConfig config, CellStyle style) {
        int colIndex = 0;

        // SKU column first (if enabled)
        if (config.isIncludeSkuColumn()) {
            Cell cell = row.createCell(colIndex++);
            cell.setCellValue(config.getSkuColumnHeader());
            cell.setCellStyle(style);
        }

        // Data columns (skip hidden)
        for (OutputColumnConfig column : config.getColumns()) {
            if (!column.isHidden()) {
                Cell cell = row.createCell(colIndex++);
                cell.setCellValue(column.getHeaderName());
                cell.setCellStyle(style);
            }
        }
    }

    /**
     * Create a data row.
     */
    private void createDataRow(Row row, ConsolidatedRow data, ConsolidationConfig config,
                               CellStyle textStyle, CellStyle numberStyle, CellStyle dateStyle) {
        int colIndex = 0;

        // SKU column first (if enabled)
        if (config.isIncludeSkuColumn()) {
            Cell cell = row.createCell(colIndex++);
            cell.setCellValue(data.getSku());
            cell.setCellStyle(textStyle);
        }

        // Data columns (skip hidden)
        for (OutputColumnConfig column : config.getColumns()) {
            if (!column.isHidden()) {
                Cell cell = row.createCell(colIndex++);
                Object value = data.getValue(column.getFieldName());
                setCellValue(cell, value, column, textStyle, numberStyle, dateStyle);
            }
        }
    }

    /**
     * Set a cell value with appropriate type and style.
     */
    private void setCellValue(Cell cell, Object value, OutputColumnConfig column,
                              CellStyle textStyle, CellStyle numberStyle, CellStyle dateStyle) {
        if (value == null) {
            cell.setBlank();
            return;
        }

        switch (column.getDataType()) {
            case STRING -> {
                cell.setCellValue(value.toString());
                cell.setCellStyle(textStyle);
            }
            case INTEGER -> {
                if (value instanceof Number) {
                    cell.setCellValue(((Number) value).intValue());
                } else {
                    try {
                        cell.setCellValue(Integer.parseInt(value.toString()));
                    } catch (NumberFormatException e) {
                        cell.setCellValue(value.toString());
                    }
                }
            }
            case DECIMAL -> {
                if (value instanceof Number) {
                    cell.setCellValue(((Number) value).doubleValue());
                    cell.setCellStyle(numberStyle);
                } else {
                    try {
                        cell.setCellValue(Double.parseDouble(value.toString()));
                        cell.setCellStyle(numberStyle);
                    } catch (NumberFormatException e) {
                        cell.setCellValue(value.toString());
                    }
                }
            }
            case DATE -> {
                cell.setCellStyle(dateStyle);
                if (value instanceof LocalDate) {
                    cell.setCellValue((LocalDate) value);
                } else if (value instanceof LocalDateTime) {
                    cell.setCellValue(((LocalDateTime) value).toLocalDate());
                } else {
                    // Try to parse as date string
                    try {
                        LocalDate date = LocalDate.parse(value.toString(),
                                DateTimeFormatter.ISO_LOCAL_DATE);
                        cell.setCellValue(date);
                    } catch (Exception e) {
                        cell.setCellValue(value.toString());
                    }
                }
            }
            case BOOLEAN -> {
                if (value instanceof Boolean) {
                    cell.setCellValue((Boolean) value ? "Yes" : "No");
                } else {
                    cell.setCellValue(value.toString());
                }
            }
        }
    }

    /**
     * Generate a filename for the export.
     */
    public String generateFilename(ConsolidationConfig config) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        return String.format("%s_%s.xlsx", config.getName(), timestamp);
    }

    /**
     * Count visible columns (excluding hidden ones)
     */
    private int getVisibleColumnCount(ConsolidationConfig config) {
        int count = 0;

        if (config.isIncludeSkuColumn()) {
            count++;
        }

        for (OutputColumnConfig column : config.getColumns()) {
            if (!column.isHidden()) {
                count++;
            }
        }

        return count;
    }
}