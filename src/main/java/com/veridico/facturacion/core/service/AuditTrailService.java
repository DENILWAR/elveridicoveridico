package com.veridico.facturacion.core.service;

import com.veridico.facturacion.core.model.AuditEvent;
import com.veridico.facturacion.core.model.AuditEventType;
import com.veridico.facturacion.core.ports.out.AuditEventRepository;
import com.veridico.facturacion.core.ports.out.HashProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/**
 * Servicio de registro de auditoría.
 * Garantiza la trazabilidad completa de todas las operaciones.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuditTrailService {

    private final AuditEventRepository auditEventRepository;
    private final HashProvider hashProvider;

    /**
     * Registra un evento de auditoría.
     *
     * @param eventType Tipo de evento
     * @param entityId ID de la entidad afectada
     * @param userId Usuario que realizó la acción
     * @param description Descripción del evento
     */
    public void recordEvent(AuditEventType eventType, UUID entityId, String userId, String description) {
        recordEvent(eventType, entityId, "INVOICE", userId, description, null, "SUCCESS", null);
    }

    /**
     * Registra un evento de auditoría completo.
     */
    public void recordEvent(
            AuditEventType eventType,
            UUID entityId,
            String entityType,
            String userId,
            String description,
            String metadata,
            String result,
            String errorMessage
    ) {
        log.debug("Recording audit event: {} for entity {}", eventType, entityId);

        AuditEvent event = AuditEvent.builder()
                .id(UUID.randomUUID())
                .eventType(eventType)
                .entityId(entityId)
                .entityType(entityType)
                .timestamp(Instant.now())
                .userId(userId != null ? userId : "SYSTEM")
                .description(description)
                .metadata(metadata)
                .result(result)
                .errorMessage(errorMessage)
                .exported(false)
                .build();

        // Generar hash del evento
        String eventHash = hashProvider.calculateHash(event.generateHash());
        event.setEventHash(eventHash);

        auditEventRepository.save(event);

        log.info("Audit event recorded: {} - {}", eventType, description);
    }

    /**
     * Registra un evento de éxito.
     */
    public void recordSuccess(AuditEventType eventType, UUID entityId, String description) {
        recordEvent(eventType, entityId, "INVOICE", "SYSTEM", description, null, "SUCCESS", null);
    }

    /**
     * Registra un evento de fallo.
     */
    public void recordFailure(AuditEventType eventType, UUID entityId, String description, String error) {
        recordEvent(eventType, entityId, "INVOICE", "SYSTEM", description, null, "FAILURE", error);
    }

    /**
     * Registra la creación de una factura.
     */
    public void recordInvoiceCreation(UUID invoiceId, String invoiceNumber, String userId) {
        recordEvent(
                AuditEventType.CREATE,
                invoiceId,
                "INVOICE",
                userId,
                "Invoice created: " + invoiceNumber,
                null,
                "SUCCESS",
                null
        );
    }

    /**
     * Registra la firma de una factura.
     */
    public void recordInvoiceSigning(UUID invoiceId, String invoiceNumber) {
        recordEvent(
                AuditEventType.SIGN,
                invoiceId,
                "INVOICE",
                "SYSTEM",
                "Invoice signed: " + invoiceNumber,
                null,
                "SUCCESS",
                null
        );
    }

    /**
     * Registra el envío a AEAT.
     */
    public void recordAeatSubmission(UUID invoiceId, String invoiceNumber, String responseCode) {
        recordEvent(
                AuditEventType.SEND,
                invoiceId,
                "INVOICE",
                "SYSTEM",
                "Invoice sent to AEAT: " + invoiceNumber,
                "Response code: " + responseCode,
                responseCode.startsWith("OK") ? "SUCCESS" : "FAILURE",
                null
        );
    }

    /**
     * Registra una rectificación.
     */
    public void recordRectification(UUID originalId, UUID rectificativeId, String reason) {
        recordEvent(
                AuditEventType.RECTIFY,
                originalId,
                "INVOICE",
                "SYSTEM",
                "Invoice rectified. Rectificative ID: " + rectificativeId,
                "Reason: " + reason,
                "SUCCESS",
                null
        );
    }

    /**
     * Registra una anulación.
     */
    public void recordCancellation(UUID invoiceId, String invoiceNumber, String reason) {
        recordEvent(
                AuditEventType.CANCEL,
                invoiceId,
                "INVOICE",
                "SYSTEM",
                "Invoice cancelled: " + invoiceNumber,
                "Reason: " + reason,
                "SUCCESS",
                null
        );
    }

    /**
     * Registra una exportación de datos.
     */
    public void recordExport(UUID packageId, int recordCount) {
        recordEvent(
                AuditEventType.EXPORT,
                packageId,
                "AUDIT_PACKAGE",
                "SYSTEM",
                "Audit package exported",
                "Records exported: " + recordCount,
                "SUCCESS",
                null
        );
    }
}
