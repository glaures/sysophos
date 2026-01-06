package com.expondo.sysophos.input;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entity representing an uploaded input file.
 *
 * Note: The actual file content is no longer stored as a blob.
 * Instead, the relevant data is extracted at upload time and stored
 * in ExtractedRow entities linked to this InputData.
 */
@Entity
@Table(name = "input_data", indexes = {
        @Index(name = "idx_input_data_type", columnList = "inputType"),
        @Index(name = "idx_input_data_timestamp", columnList = "uploadTimestamp")
})
@Data
public class InputData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InputDataType inputType;

    @Column(nullable = false)
    private String originalFilename;

    @Column(nullable = false)
    private String contentType; // MIME type

    @Column(nullable = false)
    private Long fileSize; // Original file size in bytes

    @Column(nullable = false)
    private String versionTag;

    @Column(nullable = false)
    private LocalDateTime uploadTimestamp;

    private String uploadedBy; // Optional: username/email of uploader

    // --- Extraction metadata ---

    /**
     * Number of rows extracted from the file
     */
    @Column
    private Integer extractedRowCount;

    /**
     * Number of rows skipped (empty SKU, invalid data, etc.)
     */
    @Column
    private Integer skippedRowCount;

    /**
     * Timestamp when extraction completed
     */
    @Column
    private LocalDateTime extractionTimestamp;

    /**
     * Any warnings or notes from the extraction process
     */
    @Column(columnDefinition = "TEXT")
    private String extractionNotes;

    // --- Relationships ---

    /**
     * The extracted rows from this file.
     * Cascade delete: when InputData is deleted, all extracted rows are also deleted.
     */
    @OneToMany(mappedBy = "inputData", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ExtractedRow> extractedRows = new ArrayList<>();

    /**
     * Helper method to add an extracted row
     */
    public void addExtractedRow(ExtractedRow row) {
        extractedRows.add(row);
        row.setInputData(this);
    }

    /**
     * Helper method to set extraction statistics
     */
    public void setExtractionStats(int extractedCount, int skippedCount, String notes) {
        this.extractedRowCount = extractedCount;
        this.skippedRowCount = skippedCount;
        this.extractionNotes = notes;
        this.extractionTimestamp = LocalDateTime.now();
    }
}