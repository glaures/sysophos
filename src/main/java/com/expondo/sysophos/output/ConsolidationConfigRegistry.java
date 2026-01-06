package com.expondo.sysophos.output;

import com.expondo.sysophos.input.InputDataType;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@Slf4j
public class ConsolidationConfigRegistry {

    private final Map<String, ConsolidationConfig> configs = new LinkedHashMap<>();

    @PostConstruct
    public void init() {
        registerDefaultConfigs();
        log.info("ConsolidationConfigRegistry initialized with {} configurations", configs.size());
    }

    private void registerDefaultConfigs() {

        register(ConsolidationConfig.builder()
                .name("Iteration 0.1")
                .description("Consolidated view based on definitions from Bea in Confluence")
                .includeSkuColumn(true)
                .skuColumnHeader("SKU")
                .skuStrategy(ConsolidationConfig.SkuStrategy.UNION)

                .column(OutputColumnConfig.directString(
                        "Product Name", "productName",
                        InputDataType.STOCK_SKU_INFO, "productName"))

                .column(OutputColumnConfig.directInteger(
                        "Price", "price",
                        InputDataType.COUPA_ITEM_LIST, "price"))

                .column(OutputColumnConfig.directInteger(
                        "Currency", "currency",
                        InputDataType.COUPA_ITEM_LIST, "currency"))

                .column(OutputColumnConfig.directDecimal(
                        "Stock Kisielin", "stockKisielin",
                        InputDataType.STOCK_SKU_INFO, "stockKisielin"))

                .column(OutputColumnConfig.directInteger(
                        "FBA Stock", "fbaStock",
                        InputDataType.FBA_STOCK, "fbaStock"))

                .column(OutputColumnConfig.sum(
                        "Total Stock", "totalStock",
                        List.of(
                                OutputColumnSource.from(InputDataType.STOCK_SKU_INFO, "stockKisielin"),
                                OutputColumnSource.from(InputDataType.FBA_STOCK, "fbaStock")
                        )))

                .column(OutputColumnConfig.directInteger(
                        "Forecast M12/2025", "forecast2025M12",
                        InputDataType.SALES_FORECAST, "2025M12"))

                .column(OutputColumnConfig.directInteger(
                        "Forecast M01/2026", "forecast2025M01",
                        InputDataType.SALES_FORECAST, "2025M01"))

                .column(OutputColumnConfig.directInteger(
                        "Forecast M02/2026", "forecast2025M02",
                        InputDataType.SALES_FORECAST, "2025M02"))

                .column(OutputColumnConfig.directInteger(
                        "Forecast M03/2026", "forecast2025M03",
                        InputDataType.SALES_FORECAST, "2025M03"))

                .column(OutputColumnConfig.directInteger(
                        "Forecast M04/2026", "forecast2025M04",
                        InputDataType.SALES_FORECAST, "2025M04"))

                .column(OutputColumnConfig.directInteger(
                        "Forecast M05/2026", "forecast2025M05",
                        InputDataType.SALES_FORECAST, "2025M05"))

                .column(OutputColumnConfig.directInteger(
                        "Forecast M06/2026", "forecast2025M06",
                        InputDataType.SALES_FORECAST, "2025M06"))

                .column(OutputColumnConfig.directInteger(
                        "Inbound M12/2025", "inboundMTD",
                        InputDataType.INCOMING_STOCK, "inboundMTD"))

                .column(OutputColumnConfig.directInteger(
                        "Inbound M01/2026", "inboundMTD1",
                        InputDataType.INCOMING_STOCK, "inboundMTD1"))

                .column(OutputColumnConfig.directInteger(
                        "Inbound M02/2026", "inboundMTD2",
                        InputDataType.INCOMING_STOCK, "inboundMTD2"))

                .column(OutputColumnConfig.directInteger(
                        "Inbound M03/2026", "inboundMTD3",
                        InputDataType.INCOMING_STOCK, "inboundMTD3"))

                .column(OutputColumnConfig.directInteger(
                        "Inbound M04/2026", "inboundMTD4",
                        InputDataType.INCOMING_STOCK, "inboundMTD4"))

                .column(OutputColumnConfig.directInteger(
                        "Inbound M05/2026", "inboundMTD5",
                        InputDataType.INCOMING_STOCK, "inboundMTD5"))

                .column(OutputColumnConfig.directInteger(
                        "Inbound M06/2026", "inboundMTD6",
                        InputDataType.INCOMING_STOCK, "inboundMTD6"))

                .column(OutputColumnConfig.sum(
                        "Inbound Total Stock", "inboundTotal",
                        List.of(
                                OutputColumnSource.from(InputDataType.INCOMING_STOCK, "inboundMTD"),
                                OutputColumnSource.from(InputDataType.INCOMING_STOCK, "inboundMTD1"),
                                OutputColumnSource.from(InputDataType.INCOMING_STOCK, "inboundMTD2"),
                                OutputColumnSource.from(InputDataType.INCOMING_STOCK, "inboundMTD3"),
                                OutputColumnSource.from(InputDataType.INCOMING_STOCK, "inboundMTD4"),
                                OutputColumnSource.from(InputDataType.INCOMING_STOCK, "inboundMTD5"),
                                OutputColumnSource.from(InputDataType.INCOMING_STOCK, "inboundMTD6")
                        )))

                .column(OutputColumnConfig.addSubtract(
                        "Stock evolution MTD", "stockEvolutionMTD",
                        List.of(
                                OutputColumnSource.from(InputDataType.STOCK_SKU_INFO, "stockKisielin"),
                                OutputColumnSource.from(InputDataType.FBA_STOCK, "fbaStock"),
                                OutputColumnSource.from(InputDataType.INCOMING_STOCK, "inboundMTD")
                        ),
                        List.of(
                                OutputColumnSource.from(InputDataType.SALES_FORECAST, "2025M12")
                        )))

                .column(OutputColumnConfig.builder()
                        .headerName("Stock evolution MTD (clamped)")
                        .fieldName("stockEvolutionMTDClamped")
                        .dataType(OutputColumnConfig.OutputDataType.DECIMAL)
                        .formulaType(FormulaType.CLAMP_MIN)
                        .hidden(true)
                        .source(OutputColumnSource.fromComputed("stockEvolutionMTD"))
                        .source(OutputColumnSource.builder().fieldName("min").defaultValue(0.0).build())
                        .build())

                .column(OutputColumnConfig.addSubtract(
                        "Stock evolution MTD+1", "stockEvolutionMTD1",
                        List.of(
                                OutputColumnSource.fromComputed("stockEvolutionMTDClamped"),
                                OutputColumnSource.from(InputDataType.INCOMING_STOCK, "inboundMTD1")
                        ),
                        List.of(
                                OutputColumnSource.from(InputDataType.SALES_FORECAST, "2025M01")
                        )))

                .column(OutputColumnConfig.builder()
                        .headerName("Stock evolution MTD+1 (clamped)")
                        .fieldName("stockEvolutionMTD1Clamped")
                        .dataType(OutputColumnConfig.OutputDataType.DECIMAL)
                        .formulaType(FormulaType.CLAMP_MIN)
                        .source(OutputColumnSource.fromComputed("stockEvolutionMTD1"))
                        .source(OutputColumnSource.builder().fieldName("min").defaultValue(0.0).build())
                        .build())

                .column(OutputColumnConfig.addSubtract(
                        "Stock evolution MTD+2", "stockEvolutionMTD2",
                        List.of(
                                OutputColumnSource.fromComputed("stockEvolutionMTD1Clamped"),
                                OutputColumnSource.from(InputDataType.INCOMING_STOCK, "inboundMTD2")
                        ),
                        List.of(
                                OutputColumnSource.from(InputDataType.SALES_FORECAST, "2025M02")
                        )))

                .column(OutputColumnConfig.builder()
                        .headerName("Stock evolution MTD+2 (clamped)")
                        .fieldName("stockEvolutionMTD2Clamped")
                        .dataType(OutputColumnConfig.OutputDataType.DECIMAL)
                        .formulaType(FormulaType.CLAMP_MIN)
                        .source(OutputColumnSource.fromComputed("stockEvolutionMTD2"))
                        .source(OutputColumnSource.builder().fieldName("min").defaultValue(0.0).build())
                        .build())

                .column(OutputColumnConfig.addSubtract(
                        "Stock evolution MTD+3", "stockEvolutionMTD3",
                        List.of(
                                OutputColumnSource.fromComputed("stockEvolutionMTD2Clamped"),
                                OutputColumnSource.from(InputDataType.INCOMING_STOCK, "inboundMTD3")
                        ),
                        List.of(
                                OutputColumnSource.from(InputDataType.SALES_FORECAST, "2025M03")
                        )))

                .column(OutputColumnConfig.builder()
                        .headerName("Stock evolution MTD+3 (clamped)")
                        .fieldName("stockEvolutionMTD3Clamped")
                        .dataType(OutputColumnConfig.OutputDataType.DECIMAL)
                        .formulaType(FormulaType.CLAMP_MIN)
                        .source(OutputColumnSource.fromComputed("stockEvolutionMTD3"))
                        .source(OutputColumnSource.builder().fieldName("min").defaultValue(0.0).build())
                        .build())

                .column(OutputColumnConfig.addSubtract(
                        "Stock evolution MTD+4", "stockEvolutionMTD4",
                        List.of(
                                OutputColumnSource.fromComputed("stockEvolutionMTD3Clamped"),
                                OutputColumnSource.from(InputDataType.INCOMING_STOCK, "inboundMTD4")
                        ),
                        List.of(
                                OutputColumnSource.from(InputDataType.SALES_FORECAST, "2025M04")
                        )))

                .column(OutputColumnConfig.builder()
                        .headerName("Stock evolution MTD+4 (clamped)")
                        .fieldName("stockEvolutionMTD4Clamped")
                        .dataType(OutputColumnConfig.OutputDataType.DECIMAL)
                        .formulaType(FormulaType.CLAMP_MIN)
                        .source(OutputColumnSource.fromComputed("stockEvolutionMTD4"))
                        .source(OutputColumnSource.builder().fieldName("min").defaultValue(0.0).build())
                        .build())

                .column(OutputColumnConfig.addSubtract(
                        "Stock evolution MTD+5", "stockEvolutionMTD5",
                        List.of(
                                OutputColumnSource.fromComputed("stockEvolutionMTD4Clamped"),
                                OutputColumnSource.from(InputDataType.INCOMING_STOCK, "inboundMTD5")
                        ),
                        List.of(
                                OutputColumnSource.from(InputDataType.SALES_FORECAST, "2025M05")
                        )))

                .column(OutputColumnConfig.builder()
                        .headerName("Stock evolution MTD+5 (clamped)")
                        .fieldName("stockEvolutionMTD5Clamped")
                        .dataType(OutputColumnConfig.OutputDataType.DECIMAL)
                        .formulaType(FormulaType.CLAMP_MIN)
                        .source(OutputColumnSource.fromComputed("stockEvolutionMTD5"))
                        .source(OutputColumnSource.builder().fieldName("min").defaultValue(0.0).build())
                        .build())

                .column(OutputColumnConfig.addSubtract(
                        "Stock evolution MTD+6", "stockEvolutionMTD6",
                        List.of(
                                OutputColumnSource.fromComputed("stockEvolutionMTD5Clamped"),
                                OutputColumnSource.from(InputDataType.INCOMING_STOCK, "inboundMTD6")
                        ),
                        List.of(
                                OutputColumnSource.from(InputDataType.SALES_FORECAST, "2025M06")
                        )))

                .build());
    }

    public void register(ConsolidationConfig config) {
        config.validate();
        configs.put(config.getName(), config);
        log.debug("Registered consolidation config '{}' with {} columns",
                config.getName(), config.getColumns().size());
    }

    public Optional<ConsolidationConfig> getConfig(String name) {
        return Optional.ofNullable(configs.get(name));
    }

    public ConsolidationConfig getConfigOrThrow(String name) {
        return getConfig(name)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No consolidation configuration found: " + name));
    }

    public Set<String> getAvailableConfigs() {
        return Set.copyOf(configs.keySet());
    }

    public Collection<ConsolidationConfig> getAllConfigs() {
        return List.copyOf(configs.values());
    }

    public boolean hasConfig(String name) {
        return configs.containsKey(name);
    }
}