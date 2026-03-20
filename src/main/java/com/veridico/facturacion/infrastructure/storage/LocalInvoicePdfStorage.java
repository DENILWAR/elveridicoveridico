package com.veridico.facturacion.infrastructure.storage;

import com.veridico.facturacion.core.ports.out.InvoicePdfStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Adaptador de almacenamiento local de PDFs de facturas.
 *
 * Estructura de directorios:
 *   {veridico.storage.pdf.base-path}/{year}/{month}/invoice-{uuid}.pdf
 *
 * El path base es configurable vía application.yml para no hardcodear rutas absolutas.
 */
@Component
@Slf4j
public class LocalInvoicePdfStorage implements InvoicePdfStorage {

    private final Path basePath;

    public LocalInvoicePdfStorage(
            @Value("${veridico.storage.pdf.base-path:/var/veridico/pdfs}") String basePath
    ) {
        this.basePath = Paths.get(basePath).toAbsolutePath().normalize();
        log.info("PDF storage base path: {}", this.basePath);
    }

    @Override
    public String savePdf(byte[] pdf, UUID invoiceId) {
        LocalDate today = LocalDate.now();
        String year  = String.valueOf(today.getYear());
        String month = String.format("%02d", today.getMonthValue());
        String filename = "invoice-" + invoiceId + ".pdf";

        // Ruta relativa: 2026/03/invoice-uuid.pdf
        String relativePath = year + "/" + month + "/" + filename;

        Path targetDir  = basePath.resolve(year).resolve(month);
        Path targetFile = targetDir.resolve(filename);

        try {
            Files.createDirectories(targetDir);
            Files.write(targetFile, pdf);
            log.info("PDF stored at: {}", targetFile);
            return relativePath;
        } catch (IOException e) {
            log.error("Failed to store PDF for invoice {}: {}", invoiceId, e.getMessage());
            throw new UncheckedIOException("Error storing invoice PDF", e);
        }
    }

    @Override
    public byte[] loadPdf(String relativePath) {
        // Prevenir path traversal: normalizar y verificar que está dentro del basePath
        Path resolved = basePath.resolve(relativePath).normalize();
        if (!resolved.startsWith(basePath)) {
            throw new SecurityException("Intento de acceso fuera del directorio de PDFs: " + relativePath);
        }

        try {
            return Files.readAllBytes(resolved);
        } catch (IOException e) {
            log.error("Failed to load PDF from {}: {}", resolved, e.getMessage());
            throw new UncheckedIOException("Error loading invoice PDF", e);
        }
    }
}
