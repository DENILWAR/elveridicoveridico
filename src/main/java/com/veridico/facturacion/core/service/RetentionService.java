package com.veridico.facturacion.core.service;

import com.veridico.facturacion.core.model.BillingRecord;
import com.veridico.facturacion.core.model.RetentionPolicy;
import com.veridico.facturacion.core.ports.out.BillingRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Servicio de gestión de conservación legal de registros.
 * Según la normativa, los registros deben conservarse mínimo 4-6 años.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RetentionService {

    private final BillingRecordRepository billingRecordRepository;

    @Value("${veridico.retention.default-years:4}")
    private int defaultRetentionYears;

    @Value("${veridico.retention.extended-years:6}")
    private int extendedRetentionYears;

    @Value("${veridico.retention.auto-lock:true}")
    private boolean autoLock;

    /**
     * Crea una política de retención para un registro.
     *
     * @param record Registro de facturación
     * @return Política de retención
     */
    public RetentionPolicy createRetentionPolicy(BillingRecord record) {
        log.debug("Creating retention policy for record: {}", record.getInvoiceNumber());

        Instant createdAt = record.getCreatedAt();
        Instant defaultExpiry = createdAt.plus(defaultRetentionYears * 365, ChronoUnit.DAYS);

        return RetentionPolicy.builder()
                .billingRecordId(record.getId())
                .retentionStartDate(createdAt)
                .retentionPeriod(java.time.Period.ofYears(defaultRetentionYears))
                .retentionEndDate(defaultExpiry)
                .legalBasis("LGT Art. 29.2.j - RD 1007/2023")
                .status("ACTIVE")
                .locked(false)
                .build();
    }

    /**
     * Verifica registros expirados y los bloquea si corresponde.
     *
     * @return Cantidad de registros procesados
     */
    public int checkAndLockExpiredRecords() {
        log.info("Checking for expired records to lock");

        Instant now = Instant.now();
        List<BillingRecord> expiredRecords = billingRecordRepository.findExpiredRetention(now);

        int locked = 0;
        for (BillingRecord record : expiredRecords) {
            if (autoLock) {
                lockRecord(record);
                locked++;
            } else {
                log.info("Record {} expired but auto-lock is disabled", record.getInvoiceNumber());
            }
        }

        log.info("Locked {} expired records", locked);
        return locked;
    }

    /**
     * Bloquea un registro para conservación permanente.
     */
    public void lockRecord(BillingRecord record) {
        log.info("Locking record for permanent retention: {}", record.getInvoiceNumber());

        record.setLocked(true);
        record.setRetentionStatus("LOCKED");

        billingRecordRepository.save(record);

        log.info("Record locked: {}", record.getInvoiceNumber());
    }

    /**
     * Verifica si un registro puede ser archivado (fuera del almacenamiento activo).
     */
    public boolean canBeArchived(BillingRecord record) {
        // Un registro puede archivarse si:
        // 1. Está bloqueado (conservación legal cumplida)
        // 2. Ha pasado el período de retención extendida
        if (!record.isLocked()) {
            return false;
        }

        Instant now = Instant.now();
        Instant extendedExpiry = record.getCreatedAt()
                .plus(extendedRetentionYears * 365, ChronoUnit.DAYS);

        return now.isAfter(extendedExpiry);
    }

    /**
     * Extiende el período de retención de un registro.
     */
    public void extendRetention(BillingRecord record, int additionalYears, String reason) {
        log.info("Extending retention for record {} by {} years",
                record.getInvoiceNumber(), additionalYears);

        Instant newExpiry = record.getRetentionUntil()
                .plus(additionalYears * 365, ChronoUnit.DAYS);

        record.setRetentionUntil(newExpiry);
        record.setRetentionStatus("EXTENDED: " + reason);

        billingRecordRepository.save(record);

        log.info("Retention extended until {} for record {}",
                newExpiry, record.getInvoiceNumber());
    }

    /**
     * Obtiene el estado de retención de un registro.
     */
    public String getRetentionStatus(BillingRecord record) {
        if (record.isLocked()) {
            return "LOCKED";
        }

        Instant now = Instant.now();
        Instant retentionUntil = record.getRetentionUntil();

        if (now.isAfter(retentionUntil)) {
            return "EXPIRED";
        }

        long daysRemaining = ChronoUnit.DAYS.between(now, retentionUntil);
        return "ACTIVE (expires in " + daysRemaining + " days)";
    }
}
