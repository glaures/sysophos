package com.expondo.sysophos.input;

import lombok.Builder;
import lombok.Data;

/**
 * DTO representing an InputDataType with its metadata and latest upload status.
 * Used for the frontend overview of available input types.
 */
@Data
@Builder
public class InputDataTypeDTO {
    
    private String code;
    private String displayName;
    private String description;
    private LatestUploadDTO latestUpload;
    
    /**
     * Create DTO from InputDataType enum
     */
    public static InputDataTypeDTO fromEnum(InputDataType type, LatestUploadDTO latestUpload) {
        return InputDataTypeDTO.builder()
                .code(type.getCode())
                .displayName(type.getDisplayName())
                .description(type.getDescription())
                .latestUpload(latestUpload)
                .build();
    }
    
    /**
     * Check if this type has any uploads
     */
    public boolean hasUpload() {
        return latestUpload != null;
    }
    
    /**
     * Get the number of extracted rows from the latest upload, or 0 if no upload
     */
    public int getLatestRowCount() {
        return latestUpload != null && latestUpload.getExtractedRowCount() != null 
                ? latestUpload.getExtractedRowCount() 
                : 0;
    }
}
