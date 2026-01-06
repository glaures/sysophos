package com.expondo.sysophos.input;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface ExtractedRowRepository extends JpaRepository<ExtractedRow, Long> {

    /**
     * Find all rows belonging to a specific InputData upload
     */
    List<ExtractedRow> findByInputDataId(Long inputDataId);

    /**
     * Find all rows belonging to a specific InputData, ordered by source row number
     */
    List<ExtractedRow> findByInputDataIdOrderBySourceRowNumber(Long inputDataId);

    /**
     * Find rows by SKU across all uploads of a specific type
     */
    @Query("SELECT er FROM ExtractedRow er WHERE er.sku = :sku AND er.inputData.inputType = :inputType")
    List<ExtractedRow> findBySkuAndInputType(@Param("sku") String sku, @Param("inputType") InputDataType inputType);

    /**
     * Find all rows for the latest upload of a specific type.
     * Uses native query for MySQL compatibility with subquery LIMIT.
     */
    @Query(value = """
            SELECT er.* FROM extracted_row er 
            WHERE er.input_data_id = (
                SELECT id.id FROM input_data id 
                WHERE id.input_type = :#{#inputType.name()}
                ORDER BY id.upload_timestamp DESC 
                LIMIT 1
            )
            ORDER BY er.source_row_number
            """, nativeQuery = true)
    List<ExtractedRow> findByLatestUploadOfType(@Param("inputType") InputDataType inputType);

    /**
     * Get all unique SKUs from the latest upload of a specific type.
     * Uses native query for MySQL compatibility with subquery LIMIT.
     */
    @Query(value = """
            SELECT DISTINCT er.sku FROM extracted_row er 
            WHERE er.input_data_id = (
                SELECT id.id FROM input_data id 
                WHERE id.input_type = :#{#inputType.name()}
                ORDER BY id.upload_timestamp DESC 
                LIMIT 1
            )
            """, nativeQuery = true)
    Set<String> findDistinctSkusByLatestUploadOfType(@Param("inputType") InputDataType inputType);

    /**
     * Count rows for a specific InputData upload
     */
    long countByInputDataId(Long inputDataId);

    /**
     * Delete all rows belonging to a specific InputData upload
     */
    @Modifying
    @Query("DELETE FROM ExtractedRow er WHERE er.inputData.id = :inputDataId")
    void deleteByInputDataId(@Param("inputDataId") Long inputDataId);

    /**
     * Check if any rows exist for a specific InputData upload
     */
    boolean existsByInputDataId(Long inputDataId);

    /**
     * Find a single row by SKU for the latest upload of a specific type
     */
    @Query(value = """
            SELECT er.* FROM extracted_row er 
            WHERE er.sku = :sku
            AND er.input_data_id = (
                SELECT id.id FROM input_data id 
                WHERE id.input_type = :#{#inputType.name()}
                ORDER BY id.upload_timestamp DESC 
                LIMIT 1
            )
            LIMIT 1
            """, nativeQuery = true)
    Optional<ExtractedRow> findBySkuAndLatestUploadOfType(@Param("sku") String sku, @Param("inputType") InputDataType inputType);
}