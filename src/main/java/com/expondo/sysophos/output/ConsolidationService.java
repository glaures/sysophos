package com.expondo.sysophos.output;

import com.expondo.sysophos.input.ExtractedRow;
import com.expondo.sysophos.input.ExtractedRowRepository;
import com.expondo.sysophos.input.InputDataType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Service for consolidating data from multiple input types into a unified view.
 *
 * This service:
 * 1. Loads the latest data from each required InputDataType
 * 2. Joins data by SKU according to the configuration
 * 3. Applies formulas to calculate derived columns
 * 4. Returns consolidated rows ready for export
 */
@Service
@Slf4j
public class ConsolidationService {

    private final ExtractedRowRepository extractedRowRepository;
    private final ConsolidationConfigRegistry configRegistry;
    private final FormulaEvaluator formulaEvaluator;

    public ConsolidationService(ExtractedRowRepository extractedRowRepository,
                                ConsolidationConfigRegistry configRegistry,
                                FormulaEvaluator formulaEvaluator) {
        this.extractedRowRepository = extractedRowRepository;
        this.configRegistry = configRegistry;
        this.formulaEvaluator = formulaEvaluator;
    }

    /**
     * Generate consolidated data using a named configuration.
     *
     * @param configName The name of the consolidation configuration
     * @return List of consolidated rows, each as a map of fieldName -> value
     */
    public List<ConsolidatedRow> consolidate(String configName) {
        ConsolidationConfig config = configRegistry.getConfigOrThrow(configName);
        return consolidate(config);
    }

    /**
     * Generate consolidated data using a specific configuration.
     *
     * @param config The consolidation configuration
     * @return List of consolidated rows
     */
    public List<ConsolidatedRow> consolidate(ConsolidationConfig config) {
        log.info("Starting consolidation: '{}'", config.getName());

        // Step 1: Load data from all required input types
        Map<InputDataType, Map<String, ExtractedRow>> dataByType = loadDataByType(config);

        // Step 2: Determine the set of SKUs to include
        Set<String> skus = determineSkus(dataByType, config);
        log.info("Consolidating {} unique SKUs", skus.size());

        // Step 3: Generate consolidated rows
        List<ConsolidatedRow> results = new ArrayList<>();
        int rowNum = 1;

        for (String sku : skus) {
            ConsolidatedRow row = consolidateRow(sku, dataByType, config);
            row.setRowNumber(rowNum++);
            results.add(row);
        }

        log.info("Consolidation complete: {} rows generated", results.size());
        return results;
    }

    /**
     * Load the latest data for each required InputDataType, indexed by SKU.
     */
    private Map<InputDataType, Map<String, ExtractedRow>> loadDataByType(ConsolidationConfig config) {
        Map<InputDataType, Map<String, ExtractedRow>> result = new EnumMap<>(InputDataType.class);

        Set<InputDataType> requiredTypes = config.getRequiredInputTypes();
        log.debug("Loading data from {} input types: {}", requiredTypes.size(), requiredTypes);

        for (InputDataType type : requiredTypes) {
            List<ExtractedRow> rows = extractedRowRepository.findByLatestUploadOfType(type);

            // Index by SKU
            Map<String, ExtractedRow> rowsBySku = new LinkedHashMap<>();
            for (ExtractedRow row : rows) {
                rowsBySku.put(row.getSku(), row);
            }

            result.put(type, rowsBySku);
            log.debug("Loaded {} rows from {}", rowsBySku.size(), type);
        }

        return result;
    }

    /**
     * Determine which SKUs to include based on the join strategy.
     */
    private Set<String> determineSkus(Map<InputDataType, Map<String, ExtractedRow>> dataByType,
                                      ConsolidationConfig config) {

        return switch (config.getSkuStrategy()) {
            case UNION -> {
                // All SKUs from any type
                Set<String> allSkus = new LinkedHashSet<>();
                for (Map<String, ExtractedRow> typeData : dataByType.values()) {
                    allSkus.addAll(typeData.keySet());
                }
                yield allSkus;
            }

            case INTERSECTION -> {
                // Only SKUs present in ALL types
                Set<String> intersection = null;
                for (Map<String, ExtractedRow> typeData : dataByType.values()) {
                    if (intersection == null) {
                        intersection = new LinkedHashSet<>(typeData.keySet());
                    } else {
                        intersection.retainAll(typeData.keySet());
                    }
                }
                yield intersection != null ? intersection : Set.of();
            }

            case PRIMARY_ONLY -> {
                // Only SKUs from the primary source
                InputDataType primaryType = config.getPrimarySkuSource();
                if (primaryType == null) {
                    throw new IllegalStateException("PRIMARY_ONLY strategy requires primarySkuSource");
                }
                Map<String, ExtractedRow> primaryData = dataByType.get(primaryType);
                yield primaryData != null ? new LinkedHashSet<>(primaryData.keySet()) : Set.of();
            }
        };
    }

    /**
     * Consolidate data for a single SKU.
     */
    private ConsolidatedRow consolidateRow(String sku,
                                           Map<InputDataType, Map<String, ExtractedRow>> dataByType,
                                           ConsolidationConfig config) {

        ConsolidatedRow row = new ConsolidatedRow(sku);

        // Process each output column
        for (OutputColumnConfig column : config.getColumns()) {
            Object value = evaluateColumn(sku, column, dataByType, row);

            // Convert to target type
            value = formulaEvaluator.convertToType(value, column.getDataType());

            row.setValue(column.getFieldName(), value);
        }

        return row;
    }

    /**
     * Evaluate a single column for a given SKU.
     */
    private Object evaluateColumn(String sku, OutputColumnConfig column,
                                  Map<InputDataType, Map<String, ExtractedRow>> dataByType,
                                  ConsolidatedRow currentRow) {

        // Gather source values
        List<Object> sourceValues = new ArrayList<>();

        for (OutputColumnSource source : column.getSources()) {
            Object value = getSourceValue(sku, source, dataByType, currentRow);
            sourceValues.add(value);
        }

        // Apply formula
        return formulaEvaluator.evaluate(column.getFormulaType(), sourceValues, column);
    }

    /**
     * Get a value from a specific source for a given SKU.
     */
    private Object getSourceValue(String sku, OutputColumnSource source,
                                  Map<InputDataType, Map<String, ExtractedRow>> dataByType,
                                  ConsolidatedRow currentRow) {

        // If this is a computed field, get it from the current row
        if (source.isComputed()) {
            return currentRow.getValue(source.getFieldName());
        }

        Map<String, ExtractedRow> typeData = dataByType.get(source.getInputDataType());
        if (typeData == null) {
            return source.getDefaultValue();
        }

        ExtractedRow row = typeData.get(sku);
        if (row == null) {
            return source.getDefaultValue();
        }

        Object value = row.getValue(source.getFieldName());
        return value != null ? value : source.getDefaultValue();
    }

    /**
     * Get available consolidation configurations.
     */
    public Set<String> getAvailableConfigurations() {
        return configRegistry.getAvailableConfigs();
    }

    /**
     * Get a specific configuration (for inspection).
     */
    public Optional<ConsolidationConfig> getConfiguration(String name) {
        return configRegistry.getConfig(name);
    }

    /**
     * Get all configurations.
     */
    public Collection<ConsolidationConfig> getAllConfigurations() {
        return configRegistry.getAllConfigs();
    }
}