package com.veridico.facturacion.infrastructure.db;

import com.veridico.facturacion.core.model.AuditEvent;
import com.veridico.facturacion.core.model.AuditEventType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Entidad JPA para eventos de auditoría.
 * Registro INMUTABLE de acciones del sistema.
 */
@Entity
@Table(name = "audit_events")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JpaAuditEventEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 50)
    private AuditEventType eventType;

    @Column(name = "entity_id", nullable = false)
    private UUID entityId;

    @Column(name = "entity_type", nullable = false, length = 50)
    private String entityType;

    @Column(name = "timestamp", nullable = false, updatable = false)
    private Instant timestamp;

    @Column(name = "user_id", length = 100)
    private String userId;

    @Column(name = "user_name", length = 255)
    private String userName;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "metadata", columnDefinition = "jsonb")
    private String metadata;

    @Column(name = "result", length = 20)
    private String result;

    @Column(name = "error_message", length = 2000)
    private String errorMessage;

    @Column(name = "event_hash", length = 64)
    private String eventHash;

    @Column(name = "exported", nullable = false)
    private boolean exported;

    @Column(name = "exported_at")
    private Instant exportedAt;

    /**
     * Convierte a modelo de dominio.
     */
    public AuditEvent toDomain() {
        return AuditEvent.builder()
                .id(id)
                .eventType(eventType)
                .entityId(entityId)
                .entityType(entityType)
                .timestamp(timestamp)
                .userId(userId)
                .userName(userName)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .description(description)
                .metadata(metadata)
                .result(result)
                .errorMessage(errorMessage)
                .eventHash(eventHash)
                .exported(exported)
                .exportedAt(exportedAt)
                .build();
    }

    /**
     * Convierte desde modelo de dominio.
     */
    public static JpaAuditEventEntity fromDomain(AuditEvent event) {
        return JpaAuditEventEntity.builder()
                .id(event.getId())
                .eventType(event.getEventType())
                .entityId(event.getEntityId())
                .entityType(event.getEntityType())
                .timestamp(event.getTimestamp())
                .userId(event.getUserId())
                .userName(event.getUserName())
                .ipAddress(event.getIpAddress())
                .userAgent(event.getUserAgent())
                .description(event.getDescription())
                .metadata(event.getMetadata())
                .result(event.getResult())
                .errorMessage(event.getErrorMessage())
                .eventHash(event.getEventHash())
                .exported(event.isExported())
                .exportedAt(event.getExportedAt())
                .build();
    }

    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = Instant.now();
        }
    }
}
