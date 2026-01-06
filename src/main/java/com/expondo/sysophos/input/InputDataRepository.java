package com.expondo.sysophos.input;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InputDataRepository extends JpaRepository<InputData, Long> {

    /**
     * Find the most recent upload for a given input type
     * @param inputType The input data type
     * @return Optional of the most recent InputData
     */
    Optional<InputData> findFirstByInputTypeOrderByUploadTimestampDesc(InputDataType inputType);
}