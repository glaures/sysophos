package com.expondo.sysophos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
// Optional: Manchmal nötig, wenn Komponenten außerhalb des Basis-Packages liegen,
// aber standardmäßig durch @SpringBootApplication abgedeckt, solange der Code
// in com.expondo.sysophos.* liegt.
// @ComponentScan(basePackages = {"com.expondo.sysophos"})
public class SysophosApplication {

    /**
     * Die Hauptmethode, die die Spring Boot Anwendung startet.
     * * @param args Kommandozeilenargumente
     */
    public static void main(String[] args) {
        SpringApplication.run(SysophosApplication.class, args);
    }

}