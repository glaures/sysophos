package com.expondo.sysophos.input;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/input-data")
@Slf4j
public class InputDataController {

    private final InputDataService inputDataService;

    public InputDataController(InputDataService inputDataService) {
        this.inputDataService = inputDataService;
    }

    /**
     * Get all available input data types with their metadata and latest upload info
     */
    @GetMapping("/types")
    public ResponseEntity<List<InputDataTypeDTO>> getAllInputDataTypes() {
        List<InputDataTypeDTO> types = inputDataService.getAllInputDataTypes();
        return ResponseEntity.ok(types);
    }

    /**
     * Get all uploaded input data records (metadata only)
     */
    @GetMapping
    public ResponseEntity<List<InputDataListDTO>> getAllInputData() {
        List<InputData> allData = inputDataService.findAllSorted();
        List<InputDataListDTO> dtos = allData.stream()
                .map(InputDataListDTO::fromEntity)
                .toList();
        return ResponseEntity.ok(dtos);
    }

    /**
     * Get a single input data record by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<InputDataDetailDTO> getInputDataById(@PathVariable Long id) {
        InputData inputData = inputDataService.findById(id);
        long rowCount = inputDataService.getExtractedRowCount(id);
        return ResponseEntity.ok(InputDataDetailDTO.fromEntity(inputData, rowCount));
    }

    /**
     * Get extracted rows for a specific input data upload
     */
    @GetMapping("/{id}/rows")
    public ResponseEntity<List<ExtractedRowDTO>> getExtractedRows(@PathVariable Long id) {
        List<ExtractedRow> rows = inputDataService.getExtractedRows(id);
        List<ExtractedRowDTO> dtos = rows.stream()
                .map(ExtractedRowDTO::fromEntity)
                .toList();
        return ResponseEntity.ok(dtos);
    }

    /**
     * Get extracted rows for the latest upload of a specific type
     */
    @GetMapping("/types/{typeCode}/latest/rows")
    public ResponseEntity<List<ExtractedRowDTO>> getLatestExtractedRows(@PathVariable String typeCode) {
        InputDataType inputType = InputDataType.valueOf(typeCode.toUpperCase());
        List<ExtractedRow> rows = inputDataService.getLatestExtractedRows(inputType);
        List<ExtractedRowDTO> dtos = rows.stream()
                .map(ExtractedRowDTO::fromEntity)
                .toList();
        return ResponseEntity.ok(dtos);
    }

    /**
     * Upload a new input file
     */
    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("inputType") String inputTypeCode) {

        log.info("Received upload request: file='{}', type='{}'",
                file.getOriginalFilename(), inputTypeCode);

        // Validate file
        if (file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "File is empty"));
        }

        // Validate input type
        InputDataType inputType;
        try {
            inputType = InputDataType.valueOf(inputTypeCode.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Invalid input type: " + inputTypeCode));
        }

        // Validate file type (Excel only)
        String filename = file.getOriginalFilename();
        if (filename == null || (!filename.endsWith(".xlsx") && !filename.endsWith(".xls"))) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Only Excel files (.xlsx, .xls) are supported"));
        }

        try {
            InputData savedData = inputDataService.handleFileUpload(file, inputType);

            log.info("Successfully processed upload: id={}, extractedRows={}",
                    savedData.getId(), savedData.getExtractedRowCount());

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(InputDataDetailDTO.fromEntity(savedData,
                            savedData.getExtractedRowCount() != null ? savedData.getExtractedRowCount() : 0));

        } catch (IOException e) {
            log.error("Failed to process upload: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to process file: " + e.getMessage()));
        } catch (IllegalArgumentException e) {
            log.error("Configuration error during upload: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Delete an input data record and all its extracted rows
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInputData(@PathVariable Long id) {
        log.info("Deleting input data with id: {}", id);
        inputDataService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // --- DTO Classes ---

    /**
     * DTO for list view (without extracted rows)
     */
    public record InputDataListDTO(
            Long id,
            String inputType,
            String inputTypeDisplayName,
            String originalFilename,
            Long fileSize,
            String versionTag,
            String uploadTimestamp,
            String uploadedBy,
            Integer extractedRowCount,
            Integer skippedRowCount
    ) {
        public static InputDataListDTO fromEntity(InputData entity) {
            return new InputDataListDTO(
                    entity.getId(),
                    entity.getInputType().getCode(),
                    entity.getInputType().getDisplayName(),
                    entity.getOriginalFilename(),
                    entity.getFileSize(),
                    entity.getVersionTag(),
                    entity.getUploadTimestamp().toString(),
                    entity.getUploadedBy(),
                    entity.getExtractedRowCount(),
                    entity.getSkippedRowCount()
            );
        }
    }

    /**
     * DTO for detail view
     */
    public record InputDataDetailDTO(
            Long id,
            String inputType,
            String inputTypeDisplayName,
            String inputTypeDescription,
            String originalFilename,
            String contentType,
            Long fileSize,
            String versionTag,
            String uploadTimestamp,
            String uploadedBy,
            Integer extractedRowCount,
            Integer skippedRowCount,
            String extractionTimestamp,
            String extractionNotes,
            long totalRowsInDatabase
    ) {
        public static InputDataDetailDTO fromEntity(InputData entity, long totalRows) {
            return new InputDataDetailDTO(
                    entity.getId(),
                    entity.getInputType().getCode(),
                    entity.getInputType().getDisplayName(),
                    entity.getInputType().getDescription(),
                    entity.getOriginalFilename(),
                    entity.getContentType(),
                    entity.getFileSize(),
                    entity.getVersionTag(),
                    entity.getUploadTimestamp().toString(),
                    entity.getUploadedBy(),
                    entity.getExtractedRowCount(),
                    entity.getSkippedRowCount(),
                    entity.getExtractionTimestamp() != null ? entity.getExtractionTimestamp().toString() : null,
                    entity.getExtractionNotes(),
                    totalRows
            );
        }
    }

    /**
     * DTO for extracted row data
     */
    public record ExtractedRowDTO(
            Long id,
            String sku,
            int sourceRowNumber,
            Map<String, Object> data
    ) {
        public static ExtractedRowDTO fromEntity(ExtractedRow entity) {
            return new ExtractedRowDTO(
                    entity.getId(),
                    entity.getSku(),
                    entity.getSourceRowNumber(),
                    entity.getData()
            );
        }
    }
}