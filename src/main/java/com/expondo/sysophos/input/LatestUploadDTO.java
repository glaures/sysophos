package com.expondo.sysophos.input;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * DTO for latest upload information.
 * Used in InputDataTypeDTO to show upload status without loading full entity.
 */
@Data
@Builder
public class LatestUploadDTO {
    
    private Long id;
    private String originalFilename;
    private Long fileSize;
    private String versionTag;
    private LocalDateTime uploadTimestamp;
    private String uploadedBy;
    private Integer extractedRowCount;
    private Integer skippedRowCount;
    private LocalDateTime extractionTimestamp;
    
    /**
     * Create DTO from InputData entity
     */
    public static LatestUploadDTO fromEntity(InputData entity) {
        return LatestUploadDTO.builder()
                .id(entity.getId())
                .originalFilename(entity.getOriginalFilename())
                .fileSize(entity.getFileSize())
                .versionTag(entity.getVersionTag())
                .uploadTimestamp(entity.getUploadTimestamp())
                .uploadedBy(entity.getUploadedBy())
                .extractedRowCount(entity.getExtractedRowCount())
                .skippedRowCount(entity.getSkippedRowCount())
                .extractionTimestamp(entity.getExtractionTimestamp())
                .build();
    }
}
