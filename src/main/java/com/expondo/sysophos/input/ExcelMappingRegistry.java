package com.expondo.sysophos.input;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Central registry for Excel mapping configurations.
 *
 * This class holds the mapping definitions for all InputDataTypes.
 * Each InputDataType can have multiple sheet configurations to extract
 * data from different sheets and merge them by SKU.
 *
 * In the future, these configurations could be loaded from a database
 * or configuration file to allow runtime changes.
 */
@Component
@Slf4j
public class ExcelMappingRegistry {

    private final Map<InputDataType, InputTypeMappingConfig> configs = new EnumMap<>(InputDataType.class);

    @PostConstruct
    public void init() {
        registerDefaultConfigs();
        log.info("ExcelMappingRegistry initialized with {} configurations", configs.size());
    }

    /**
     * Register all default configurations.
     *
     * TODO: In the future, load these from database or external config
     */
    private void registerDefaultConfigs() {

        // STOCK_SKU_INFO - Example with multiple sheets
        register(InputTypeMappingConfig.builder()
                .inputDataType(InputDataType.STOCK_SKU_INFO)
                .sheetConfig(ExcelMappingConfig.builder()
                        .name("Master Data")
                        .sheetIndex(2)  // First sheet
                        .skuColumn("B")
                        .headerRow(1)
                        .dataStartRow(2)
                        .columnMappings(List.of(
                                ColumnMapping.requiredString("B", "sku", "SKU"),
                                ColumnMapping.string("E", "productName", "Product"),
                                ColumnMapping.decimal("N", "stockKisielin", "Stock Kisielin")
                        ))
                        .build())
                .mergeStrategy(InputTypeMappingConfig.MergeStrategy.FIRST_WINS)
                .skuJoinStrategy(InputTypeMappingConfig.SkuJoinStrategy.ANY_SHEET)
                .build());
        register(InputTypeMappingConfig.builder()
                .inputDataType(InputDataType.SALES_FORECAST)
                .sheetConfig(ExcelMappingConfig.builder()
                        .name("Sales Forecast")
                        .sheetIndex(1)  // First sheet
                        .skuColumn("B")
                        .headerRow(1)
                        .dataStartRow(2)
                        .columnMappings(List.of(
                                ColumnMapping.integer("C", "2025M12", "Forecast MTD"),
                                ColumnMapping.integer("D", "2025M01", "Forecast MTD1"),
                                ColumnMapping.integer("E", "2025M02", "Forecast MTD2"),
                                ColumnMapping.integer("F", "2025M03", "Forecast MTD3"),
                                ColumnMapping.integer("G", "2025M04", "Forecast MTD4"),
                                ColumnMapping.integer("H", "2025M05", "Forecast MTD5"),
                                ColumnMapping.integer("I", "2025M06", "Forecast MTD6")
                        ))
                        .build())
                .mergeStrategy(InputTypeMappingConfig.MergeStrategy.FIRST_WINS)
                .skuJoinStrategy(InputTypeMappingConfig.SkuJoinStrategy.ANY_SHEET)
                .build());
        register(InputTypeMappingConfig.builder()
                .inputDataType(InputDataType.COUPA_ITEM_LIST)
                .sheetConfig(ExcelMappingConfig.builder()
                        .name("Coupa Item List")
                        .sheetIndex(0)  // First sheet
                        .skuColumn("I")
                        .headerRow(1)
                        .dataStartRow(2)
                        .columnMappings(List.of(
                                ColumnMapping.integer("U", "price", "Price"),
                                ColumnMapping.integer("V", "currency", "Currency")
                        ))
                        .build())
                .mergeStrategy(InputTypeMappingConfig.MergeStrategy.FIRST_WINS)
                .skuJoinStrategy(InputTypeMappingConfig.SkuJoinStrategy.ANY_SHEET)
                .build());
        register(InputTypeMappingConfig.builder()
                .inputDataType(InputDataType.FBA_STOCK)
                .sheetConfig(ExcelMappingConfig.builder()
                        .name("FBA Stock")
                        .sheetIndex(0)  // First sheet
                        .skuColumn("A")
                        .headerRow(1)
                        .dataStartRow(2)
                        .columnMappings(List.of(
                                ColumnMapping.integer("J", "fbaStock", "Total FBA Stock")
                        ))
                        .build())
                .mergeStrategy(InputTypeMappingConfig.MergeStrategy.FIRST_WINS)
                .skuJoinStrategy(InputTypeMappingConfig.SkuJoinStrategy.ANY_SHEET)
                .build());

        register(InputTypeMappingConfig.builder()
                .inputDataType(InputDataType.INCOMING_STOCK)
                .sheetConfig(ExcelMappingConfig.builder()
                        .name("Incoming Stock")
                        .sheetIndex(0)
                        .skuColumn("B")
                        .headerRow(1)
                        .dataStartRow(2)
                        .columnMappings(List.of(
                                ColumnMapping.integer("C", "inboundMTD", "Inbound MTD"),
                                ColumnMapping.integer("D", "inboundMTD1", "Inbound MTD+1"),
                                ColumnMapping.integer("E", "inboundMTD2", "Inbound MTD+2"),
                                ColumnMapping.integer("F", "inboundMTD3", "Inbound MTD+3"),
                                ColumnMapping.integer("G", "inboundMTD4", "Inbound MTD+4"),
                                ColumnMapping.integer("H", "inboundMTD5", "Inbound MTD+5"),
                                ColumnMapping.integer("I", "inboundMTD6", "Inbound MTD+6")
                        ))
                        .build())
                .mergeStrategy(InputTypeMappingConfig.MergeStrategy.FIRST_WINS)
                .skuJoinStrategy(InputTypeMappingConfig.SkuJoinStrategy.ANY_SHEET)
                .build());
    }

    /**
     * Register a configuration for an InputDataType
     */
    public void register(InputTypeMappingConfig config) {
        configs.put(config.getInputDataType(), config);
        int sheetCount = config.getSheetConfigs() != null ? config.getSheetConfigs().size() : 0;
        log.debug("Registered mapping config for {} with {} sheet(s)",
                config.getInputDataType(), sheetCount);
    }

    /**
     * Get the configuration for a specific InputDataType
     */
    public Optional<InputTypeMappingConfig> getConfig(InputDataType inputDataType) {
        return Optional.ofNullable(configs.get(inputDataType));
    }

    /**
     * Get the configuration for a specific InputDataType, throwing if not found
     */
    public InputTypeMappingConfig getConfigOrThrow(InputDataType inputDataType) {
        return getConfig(inputDataType)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No Excel mapping configuration found for: " + inputDataType));
    }

    /**
     * Check if a configuration exists for the given type
     */
    public boolean hasConfig(InputDataType inputDataType) {
        return configs.containsKey(inputDataType);
    }

    /**
     * Get all registered configurations
     */
    public Map<InputDataType, InputTypeMappingConfig> getAllConfigs() {
        return Map.copyOf(configs);
    }
}