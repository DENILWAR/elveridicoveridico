package com.veridico.facturacion.core.service;

import com.veridico.facturacion.core.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Servicio de creación de facturas.
 * Orquesta la creación de una factura válida y lista para firmar.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InvoiceCreationService {

    private final ValidationService validationService;
    private final InvoiceNumberService invoiceNumberService;

    @Value("${veridico.software.name}")
    private String softwareName;

    @Value("${veridico.software.version}")
    private String softwareVersion;

    @Value("${veridico.software.developer-nif}")
    private String developerNif;

    @Value("${veridico.software.developer-name}")
    private String developerName;

    @Value("${veridico.software.software-id}")
    private String softwareId;

    @Value("${veridico.software.installation-id}")
    private String installationId;

    /**
     * Crea una nueva factura validada y lista para ser guardada.
     *
     * Si no se proporciona número, se genera automáticamente de forma
     * correlativa dentro de la serie y año fiscal (requisito RD 1619/2012).
     *
     * @param invoice Factura con datos básicos
     * @return Factura completa con todos los campos calculados
     */
    public Invoice createInvoice(Invoice invoice) {
        log.info("Creating invoice with series: {}", invoice.getSeries());

        // 1. Generar ID si no existe
        if (invoice.getId() == null) {
            invoice.setId(UUID.randomUUID());
        }

        // 2. Generar número correlativo automáticamente o usar el proporcionado
        if (invoice.getNumber() == null || invoice.getNumber().isBlank()) {
            InvoiceNumberService.NumberResult result =
                    invoiceNumberService.generateNext(invoice.getSeries());
            invoice.setNumber(result.number());
            invoice.setFullNumber(result.fullNumber());
            log.info("Auto-generated invoice number: {}", result.fullNumber());
        } else {
            // Número manual: generar fullNumber con el formato de la secuencia
            InvoiceNumberService.NumberResult peek =
                    invoiceNumberService.peekNext(invoice.getSeries());
            // Usar el formato configurado pero con el número manual
            String fullNumber = peek.sequence().getNumberFormat()
                    .replace("{series}", invoice.getSeries().toUpperCase().trim())
                    .replace("{year}", String.valueOf(java.time.Year.now().getValue()))
                    .replace("{number}", invoice.getNumber())
                    .replace("{prefix}", peek.sequence().getNumberPrefix() != null
                            ? peek.sequence().getNumberPrefix() : "");
            invoice.setFullNumber(fullNumber);
            log.warn("Manual invoice number provided: {}. " +
                    "Correlative sequence NOT updated. Verify no gaps exist.",
                    fullNumber);
        }

        // 3. Asignar software fingerprint
        SoftwareFingerprint fingerprint = createSoftwareFingerprint();
        invoice.setSoftwareFingerprint(fingerprint);

        // 4. Asignar timestamps y defaults ANTES de validar
        Instant now = Instant.now();
        if (invoice.getIssueDate() == null) {
            invoice.setIssueDate(now);
        }
        if (invoice.getOperationDate() == null) {
            invoice.setOperationDate(invoice.getIssueDate());
        }
        invoice.setCreatedAt(now);
        invoice.setUpdatedAt(now);

        if (invoice.getStatus() == null) {
            invoice.setStatus(InvoiceStatus.BORRADOR);
        }
        if (invoice.getInvoiceType() == null) {
            invoice.setInvoiceType("ordinaria");
        }

        // 5. Calcular totales ANTES de validar
        invoice.getLines().forEach(line -> line.calculateNetAmount());
        invoice.getTaxes().forEach(tax -> tax.calculateTaxAmount());
        invoice.calculateTotals();

        // 6. Validar factura (después de calcular)
        List<String> errors = validationService.validateInvoice(invoice);
        if (!errors.isEmpty()) {
            log.warn("Invoice {} validation warnings: {}", invoice.getFullNumber(), errors);
        }

        log.info("Invoice created successfully: {}", invoice.getFullNumber());
        return invoice;
    }

    /**
     * Crea la huella del software emisor.
     */
    private SoftwareFingerprint createSoftwareFingerprint() {
        return SoftwareFingerprint.builder()
                .softwareName(softwareName)
                .version(softwareVersion)
                .developerNif(developerNif)
                .developerName(developerName)
                .softwareId(softwareId)
                .installationId(installationId)
                .build();
    }
}
