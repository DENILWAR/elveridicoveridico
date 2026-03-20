package com.veridico.facturacion.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.time.Period;
import java.util.UUID;

/**
 * Política de conservación legal de registros de facturación.
 *
 * Según la LGT, los registros deben conservarse durante:
 * - Mínimo 4 años (general)
 * - Hasta 6 años en algunos casos
 * - Durante todo el período de prescripción
 *
 * Esta entidad gestiona el cumplimiento de estas obligaciones.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RetentionPolicy {
    /**
     * Identificador de la política.
     */
    private UUID id;

    /**
     * Registro de facturación al que aplica.
     */
    private UUID billingRecordId;

    /**
     * Fecha desde la cual comienza el período de retención.
     */
    private Instant retentionStartDate;

    /**
     * Período de retención obligatorio (ej: 4 años, 6 años).
     */
    private Period retentionPeriod;

    /**
     * Fecha hasta la cual debe conservarse.
     */
    private Instant retentionEndDate;

    /**
     * Motivo legal de la retención.
     */
    private String legalBasis;

    /**
     * Estado de la retención (ACTIVE, COMPLETED, EXTENDED).
     */
    private String status;

    /**
     * Indica si el registro está bloqueado y no puede eliminarse.
     */
    private boolean locked;

    /**
     * Fecha de bloqueo.
     */
    private Instant lockedAt;

    /**
     * Observaciones sobre la política.
     */
    private String notes;

    /**
     * Verifica si el período de retención ha expirado.
     */
    public boolean hasExpired() {
        return Instant.now().isAfter(retentionEndDate);
    }

    /**
     * Verifica si el registro puede ser archivado.
     */
    public boolean canBeArchived() {
        return hasExpired() && !locked;
    }

    /**
     * Política por defecto: 4 años desde la fecha de emisión.
     */
    public static RetentionPolicy createDefault(UUID billingRecordId, Instant issueDate) {
        return RetentionPolicy.builder()
                .billingRecordId(billingRecordId)
                .retentionStartDate(issueDate)
                .retentionPeriod(Period.ofYears(4))
                .retentionEndDate(issueDate.plus(Period.ofYears(4)))
                .legalBasis("LGT Art. 29.2.j - RD 1007/2023")
                .status("ACTIVE")
                .locked(false)
                .build();
    }
}
