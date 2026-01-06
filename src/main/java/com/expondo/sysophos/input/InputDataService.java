package com.expondo.sysophos.input;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Slf4j
public class InputDataService {

    private final InputDataRepository repository;
    private final ExtractedRowRepository extractedRowRepository;
    private final ExcelDataExtractor dataExtractor;

    public InputDataService(InputDataRepository repository,
                            ExtractedRowRepository extractedRowRepository,
                            ExcelDataExtractor dataExtractor) {
        this.repository = repository;
        this.extractedRowRepository = extractedRowRepository;
        this.dataExtractor = dataExtractor;
    }

    @PostConstruct
    public void init() {
        log.info("InputDataService initialized - using extracted data storage");
    }

    /**
     * Get all available input data types with their metadata and latest upload
     */
    public List<InputDataTypeDTO> getAllInputDataTypes() {
        return Arrays.stream(InputDataType.values())
                .map(type -> {
                    Optional<InputData> latestUpload = repository.findFirstByInputTypeOrderByUploadTimestampDesc(type);
                    LatestUploadDTO latestUploadDTO = latestUpload.map(LatestUploadDTO::fromEntity).orElse(null);
                    return InputDataTypeDTO.fromEnum(type, latestUploadDTO);
                })
                .collect(Collectors.toList());
    }

    /**
     * Get all uploaded input data, sorted by type and upload timestamp
     */
    public List<InputData> findAllSorted() {
        Sort sort = Sort.by(
                Sort.Order.asc("inputType"),
                Sort.Order.desc("uploadTimestamp")
        );
        return repository.findAll(sort);
    }

    /**
     * Handle file upload: extract data and store in database.
     * 
     * This method:
     * 1. Creates InputData metadata record
     * 2. Extracts data from the Excel file based on mapping configuration
     * 3. Saves all extracted rows to the database
     * 
     * @param file The uploaded Excel file
     * @param inputType The type of input data
     * @return The saved InputData entity with extraction statistics
     * @throws IOException if file reading fails
     */
    @Transactional
    public InputData handleFileUpload(MultipartFile file, InputDataType inputType) throws IOException {
        log.info("Processing upload: '{}' ({} bytes) for type {}",
                file.getOriginalFilename(), file.getSize(), inputType);

        // Create InputData metadata record
        InputData inputData = new InputData();
        inputData.setInputType(inputType);
        inputData.setOriginalFilename(file.getOriginalFilename());
        inputData.setContentType(file.getContentType());
        inputData.setFileSize(file.getSize());
        inputData.setUploadTimestamp(LocalDateTime.now());
        inputData.setVersionTag("v_" + System.currentTimeMillis());

        // Save first to get ID (needed for extracted rows foreign key)
        inputData = repository.save(inputData);
        
        // Extract data from Excel
        List<ExtractedRow> extractedRows;
        int skippedRows = 0;
        String notes = null;
        
        try {
            extractedRows = dataExtractor.extractData(file.getInputStream(), inputData);
            
            // Save extracted rows in batches for better performance
            extractedRows = saveExtractedRowsInBatches(extractedRows, 1000);
            
            log.info("Successfully extracted {} rows from '{}'", extractedRows.size(), file.getOriginalFilename());
            
        } catch (Exception e) {
            log.error("Error extracting data from '{}': {}", file.getOriginalFilename(), e.getMessage(), e);
            notes = "Extraction error: " + e.getMessage();
            extractedRows = List.of();
        }
        
        // Update extraction statistics
        inputData.setExtractionStats(extractedRows.size(), skippedRows, notes);
        inputData = repository.save(inputData);

        return inputData;
    }

    /**
     * Save extracted rows in batches for better performance with large datasets
     */
    private List<ExtractedRow> saveExtractedRowsInBatches(List<ExtractedRow> rows, int batchSize) {
        List<ExtractedRow> savedRows = new java.util.ArrayList<>();
        
        for (int i = 0; i < rows.size(); i += batchSize) {
            int end = Math.min(i + batchSize, rows.size());
            List<ExtractedRow> batch = rows.subList(i, end);
            savedRows.addAll(extractedRowRepository.saveAll(batch));
            
            if (end < rows.size()) {
                log.debug("Saved batch {}-{} of {} rows", i + 1, end, rows.size());
            }
        }
        
        return savedRows;
    }

    /**
     * Get a single InputData record by ID
     */
    public InputData findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("InputData not found with id: " + id));
    }

    /**
     * Get extracted rows for a specific InputData upload
     */
    public List<ExtractedRow> getExtractedRows(Long inputDataId) {
        return extractedRowRepository.findByInputDataIdOrderBySourceRowNumber(inputDataId);
    }

    /**
     * Get extracted rows for the latest upload of a specific type
     */
    public List<ExtractedRow> getLatestExtractedRows(InputDataType inputType) {
        return extractedRowRepository.findByLatestUploadOfType(inputType);
    }

    /**
     * Get row count for a specific InputData upload
     */
    public long getExtractedRowCount(Long inputDataId) {
        return extractedRowRepository.countByInputDataId(inputDataId);
    }

    /**
     * Delete an InputData record and all its extracted rows
     */
    @Transactional
    public void deleteById(Long id) {
        // ExtractedRows are deleted automatically via cascade
        repository.deleteById(id);
        log.info("Deleted InputData with id {} and all associated extracted rows", id);
    }
}
