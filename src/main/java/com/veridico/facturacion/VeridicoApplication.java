package com.veridico.facturacion;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

/**
 * Aplicación principal de Veridico - Sistema de Facturación Homologado.
 *
 * Cumple con:
 * - Real Decreto 1007/2023
 * - Orden HAC/1177/2024
 * - Real Decreto 1619/2012
 */
@SpringBootApplication
@Slf4j
public class VeridicoApplication {

    public static void main(String[] args) {
        SpringApplication.run(VeridicoApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("═══════════════════════════════════════════════════════════");
        log.info("  VERIDICO - Sistema de Facturación Homologado");
        log.info("  Versión: 1.0.0");
        log.info("  Normativa: RD 1007/2023, Orden HAC/1177/2024");
        log.info("═══════════════════════════════════════════════════════════");
        log.info("  Aplicación iniciada correctamente");
        log.info("  API disponible en: http://localhost:8080/api");
        log.info("═══════════════════════════════════════════════════════════");
    }
}
