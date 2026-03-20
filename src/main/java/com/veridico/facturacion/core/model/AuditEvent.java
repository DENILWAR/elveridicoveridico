package com.veridico.facturacion.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.UUID;

/**
 * Evento de auditoría inmutable.
 *
 * Cada acción realizada sobre una factura debe generar un evento que:
 * - NO puede ser modificado ni eliminado
 * - Registra quién, qué, cuándo y desde dónde
 * - Forma parte del trail de auditoría completo
 *
 * Garantiza trazabilidad total según RD 1007/2023.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditEvent {
    /**
     * Identificador único del evento.
     */
    private UUID id;

    /**
     * Tipo de evento.
     */
    private AuditEventType eventType;

    /**
     * Factura o registro relacionado.
     */
    private UUID entityId;

    /**
     * Tipo de entidad (INVOICE, BILLING_RECORD, etc.).
     */
    private String entityType;

    /**
     * Fecha y hora exacta del evento.
     */
    private Instant timestamp;

    /**
     * Usuario que realizó la acción.
     */
    private String userId;

    /**
     * Nombre del usuario.
     */
    private String userName;

    /**
     * Dirección IP desde donde se realizó la acción.
     */
    private String ipAddress;

    /**
     * User-Agent del cliente.
     */
    private String userAgent;

    /**
     * Descripción del evento.
     */
    private String description;

    /**
     * Datos adicionales en formato JSON (estado antes/después, etc.).
     */
    private String metadata;

    /**
     * Resultado de la operación (SUCCESS, FAILURE, PARTIAL).
     */
    private String result;

    /**
     * Mensaje de error si falló.
     */
    private String errorMessage;

    /**
     * Hash del evento para verificación de integridad.
     */
    private String eventHash;

    /**
     * Indica si el evento ha sido exportado en un paquete de auditoría.
     */
    private boolean exported;

    /**
     * Fecha de exportación.
     */
    private Instant exportedAt;

    /**
     * Genera el hash del evento.
     */
    public String generateHash() {
        return String.format("%s|%s|%s|%s|%s|%s",
                eventType,
                entityId,
                timestamp.toString(),
                userId,
                description,
                result
        );
    }
}
