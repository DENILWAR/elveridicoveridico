package com.veridico.facturacion.core.service;

import com.veridico.facturacion.core.model.*;
import com.veridico.facturacion.core.ports.out.SignatureProvider;
import com.veridico.facturacion.core.ports.out.HashProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Servicio de generación de registros de facturación inmutables.
 * Cumple con la Orden HAC/1177/2024.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BillingRecordService {

    private final ChainingService chainingService;
    private final QrPayloadBuilder qrPayloadBuilder;
    private final SignatureProvider signatureProvider;
    private final HashProvider hashProvider;

    @Value("${veridico.retention.default-years:4}")
    private int defaultRetentionYears;

    @Value("${veridico.signature.enabled:true}")
    private boolean signatureEnabled;

    /**
     * Crea un registro de facturación inmutable desde una factura.
     *
     * @param invoice Factura firmada
     * @param recordType Tipo de registro (ALTA, RECTIFICACION, ANULACION)
     * @return Registro de facturación sellado y encadenado
     */
    public BillingRecord createBillingRecord(Invoice invoice, BillingRecordType recordType) {
        log.info("Creating billing record for invoice: {} (type: {})",
                invoice.getFullNumber(), recordType);

        // 1. Crear registro base
        BillingRecord record = BillingRecord.builder()
                .id(UUID.randomUUID())
                .recordType(recordType)
                .invoiceId(invoice.getId())
                .invoiceNumber(invoice.getFullNumber())
                .recordTimestamp(Instant.now())
                .issuerNif(invoice.getIssuerNif())
                .recipientNif(invoice.getCustomerNif())
                .operationDescription(invoice.getDescription())
                .taxableBase(invoice.getTaxableBase())
                .vatAmount(invoice.getTotalTax())
                .totalAmount(invoice.getTotalAmount())
                .invoiceType(invoice.getInvoiceType())
                .rectifiedInvoiceNumber(invoice.getRectifiedInvoiceNumber())
                .softwareFingerprint(invoice.getSoftwareFingerprint())
                .locked(false)
                .createdAt(Instant.now())
                .build();

        // 2. Crear información de encadenamiento (hash N-1)
        BillingChainInfo chainInfo = chainingService.createChainInfo(record);
        record.setChainInfo(chainInfo);

        // 3. Firmar registro (si está habilitado)
        if (signatureEnabled) {
            String content = record.getChainableContent();
            String signature = signatureProvider.sign(content);
            record.setDigitalSignature(signature);
            log.debug("Record signed with digital signature");
        }

        // 4. Sellar temporalmente (timestamp)
        TimeStampInfo timestamp = createTimestamp(record);
        record.setTimestamp(timestamp);

        // 5. Generar QR
        QrPayload qrPayload = qrPayloadBuilder.buildPayload(invoice, record);
        record.setQrPayload(qrPayload);

        // 6. Crear política de retención
        Instant retentionUntil = Instant.now().plus(defaultRetentionYears * 365, ChronoUnit.DAYS);
        record.setRetentionUntil(retentionUntil);
        record.setRetentionStatus("ACTIVE");

        log.info("Billing record created successfully: {} (chain seq: {})",
                record.getInvoiceNumber(), chainInfo.getSequenceNumber());

        return record;
    }

    /**
     * Crea el sellado temporal del registro.
     */
    private TimeStampInfo createTimestamp(BillingRecord record) {
        String contentHash = hashProvider.calculateHash(record.getChainableContent());

        return TimeStampInfo.builder()
                .timestamp(Instant.now())
                .authority("SYSTEM")
                .contentHash(contentHash)
                .hashAlgorithm("SHA-256")
                .build();
    }

    /**
     * Verifica si un registro está sellado correctamente.
     */
    public boolean verifyRecordSealing(BillingRecord record) {
        if (!record.isProperlySealed()) {
            log.warn("Record {} is not properly sealed", record.getInvoiceNumber());
            return false;
        }

        // Verificar firma digital
        if (signatureEnabled && record.getDigitalSignature() != null) {
            String content = record.getChainableContent();
            boolean signatureValid = signatureProvider.verify(content, record.getDigitalSignature());

            if (!signatureValid) {
                log.error("Digital signature verification failed for record {}", record.getInvoiceNumber());
                return false;
            }
        }

        return true;
    }
}
