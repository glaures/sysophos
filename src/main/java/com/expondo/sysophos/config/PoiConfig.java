package com.expondo.sysophos.config;

import jakarta.annotation.PostConstruct;
import org.apache.poi.util.IOUtils;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PoiConfig {

    @PostConstruct
    public void init() {
        // Increase POI's maximum byte array size to 250MB (adjust as needed)
        IOUtils.setByteArrayMaxOverride(250_000_000);
    }
}