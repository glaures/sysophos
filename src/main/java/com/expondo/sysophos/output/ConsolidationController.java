package com.expondo.sysophos.output;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * REST Controller for data consolidation operations.
 * 
 * Provides endpoints to:
 * - List available consolidation configurations
 * - Preview consolidated data (as JSON)
 * - Export consolidated data to Excel
 */
@RestController
@RequestMapping("/api/consolidation")
@Slf4j
public class ConsolidationController {
    
    private final ConsolidationService consolidationService;
    private final ExcelExportService excelExportService;
    private final ConsolidationConfigRegistry configRegistry;
    
    public ConsolidationController(ConsolidationService consolidationService,
                                   ExcelExportService excelExportService,
                                   ConsolidationConfigRegistry configRegistry) {
        this.consolidationService = consolidationService;
        this.excelExportService = excelExportService;
        this.configRegistry = configRegistry;
    }
    
    /**
     * Get list of available consolidation configurations.
     */
    @GetMapping("/configs")
    public ResponseEntity<List<ConsolidationConfigDTO>> getAvailableConfigs() {
        Collection<ConsolidationConfig> configs = consolidationService.getAllConfigurations();
        List<ConsolidationConfigDTO> dtos = configs.stream()
                .map(ConsolidationConfigDTO::fromConfig)
                .toList();
        return ResponseEntity.ok(dtos);
    }
    
    /**
     * Get details of a specific configuration.
     */
    @GetMapping("/configs/{name}")
    public ResponseEntity<?> getConfigDetails(@PathVariable String name) {
        return consolidationService.getConfiguration(name)
                .map(config -> ResponseEntity.ok(ConsolidationConfigDetailDTO.fromConfig(config)))
                .orElse(ResponseEntity.notFound().build());
    }
    
    /**
     * Preview consolidated data (returns JSON).
     */
    @GetMapping("/preview/{configName}")
    public ResponseEntity<?> previewConsolidation(@PathVariable String configName) {
        log.info("Preview consolidation request for config: {}", configName);
        
        if (!configRegistry.hasConfig(configName)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Configuration not found: " + configName));
        }
        
        try {
            List<ConsolidatedRow> rows = consolidationService.consolidate(configName);
            ConsolidationConfig config = configRegistry.getConfigOrThrow(configName);
            
            List<ConsolidatedRowDTO> dtos = rows.stream()
                    .map(ConsolidatedRowDTO::fromRow)
                    .toList();
            
            ConsolidationPreviewDTO preview = new ConsolidationPreviewDTO(
                    configName,
                    config.getDescription(),
                    dtos.size(),
                    config.getColumns().stream().map(OutputColumnConfig::getHeaderName).toList(),
                    dtos
            );
            
            return ResponseEntity.ok(preview);
            
        } catch (Exception e) {
            log.error("Error previewing consolidation '{}': {}", configName, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Consolidation failed: " + e.getMessage()));
        }
    }
    
    /**
     * Export consolidated data to Excel file.
     */
    @GetMapping("/export/{configName}")
    public ResponseEntity<?> exportToExcel(@PathVariable String configName) {
        log.info("Export consolidation request for config: {}", configName);
        
        if (!configRegistry.hasConfig(configName)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Configuration not found: " + configName));
        }
        
        try {
            ConsolidationConfig config = configRegistry.getConfigOrThrow(configName);
            List<ConsolidatedRow> rows = consolidationService.consolidate(configName);
            
            byte[] excelData = excelExportService.exportToExcel(rows, config);
            String filename = excelExportService.generateFilename(config);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", filename);
            headers.setContentLength(excelData.length);
            
            log.info("Export complete: {} rows, {} bytes", rows.size(), excelData.length);
            
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelData);
            
        } catch (IOException e) {
            log.error("Error exporting consolidation '{}': {}", configName, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Export failed: " + e.getMessage()));
        }
    }
    
    // ========== DTO Classes ==========
    
    /**
     * DTO for configuration list view.
     */
    public record ConsolidationConfigDTO(
            String name,
            String description,
            int columnCount,
            List<String> requiredInputTypes
    ) {
        public static ConsolidationConfigDTO fromConfig(ConsolidationConfig config) {
            return new ConsolidationConfigDTO(
                    config.getName(),
                    config.getDescription(),
                    config.getColumns().size(),
                    config.getRequiredInputTypes().stream()
                            .map(Enum::name)
                            .toList()
            );
        }
    }
    
    /**
     * DTO for configuration details.
     */
    public record ConsolidationConfigDetailDTO(
            String name,
            String description,
            boolean includeSkuColumn,
            String skuColumnHeader,
            String skuStrategy,
            String primarySkuSource,
            List<ColumnDetailDTO> columns
    ) {
        public static ConsolidationConfigDetailDTO fromConfig(ConsolidationConfig config) {
            return new ConsolidationConfigDetailDTO(
                    config.getName(),
                    config.getDescription(),
                    config.isIncludeSkuColumn(),
                    config.getSkuColumnHeader(),
                    config.getSkuStrategy().name(),
                    config.getPrimarySkuSource() != null ? config.getPrimarySkuSource().name() : null,
                    config.getColumns().stream()
                            .map(ColumnDetailDTO::fromColumn)
                            .toList()
            );
        }
    }
    
    /**
     * DTO for column details.
     */
    public record ColumnDetailDTO(
            String headerName,
            String fieldName,
            String dataType,
            String formulaType,
            List<SourceDTO> sources
    ) {
        public static ColumnDetailDTO fromColumn(OutputColumnConfig column) {
            return new ColumnDetailDTO(
                    column.getHeaderName(),
                    column.getFieldName(),
                    column.getDataType().name(),
                    column.getFormulaType().name(),
                    column.getSources().stream()
                            .map(SourceDTO::fromSource)
                            .toList()
            );
        }
    }
    
    /**
     * DTO for source details.
     */
    public record SourceDTO(
            String inputDataType,
            String fieldName
    ) {
        public static SourceDTO fromSource(OutputColumnSource source) {
            return new SourceDTO(
                    source.getInputDataType().name(),
                    source.getFieldName()
            );
        }
    }
    
    /**
     * DTO for consolidated row.
     */
    public record ConsolidatedRowDTO(
            String sku,
            int rowNumber,
            Map<String, Object> values
    ) {
        public static ConsolidatedRowDTO fromRow(ConsolidatedRow row) {
            return new ConsolidatedRowDTO(
                    row.getSku(),
                    row.getRowNumber(),
                    row.getValues()
            );
        }
    }
    
    /**
     * DTO for consolidation preview.
     */
    public record ConsolidationPreviewDTO(
            String configName,
            String description,
            int rowCount,
            List<String> headers,
            List<ConsolidatedRowDTO> rows
    ) {}
}
