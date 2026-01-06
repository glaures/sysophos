package com.expondo.sysophos.input;

import lombok.Getter;

@Getter
public enum InputDataType {
    STOCK_SKU_INFO(
            "Current Stock & SKU Information",
            "Comprehensive stock and SKU master data including product details and current inventory levels"
    ),
    FBA_STOCK(
            "Current Stock (FBA)",
            "Current stock levels in Amazon FBA warehouses"
    ),
    INCOMING_STOCK(
            "Incoming Stock",
            "Planned incoming deliveries and inbound shipments"
    ),
    SALES_FORECAST(
            "Sales Forecast",
            "Planned sales numbers"
    ),
    COUPA_ITEM_LIST(
            "Item List",
                    "Export from Coupa that contains the product price"
    );

    private final String displayName;
    private final String description;

    InputDataType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getCode() {
        return this.name();
    }
}