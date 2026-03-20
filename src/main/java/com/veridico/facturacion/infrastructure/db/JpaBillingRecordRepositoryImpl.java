package com.veridico.facturacion.infrastructure.db;

import com.veridico.facturacion.core.model.BillingRecord;
import com.veridico.facturacion.core.ports.out.BillingRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implementación JPA del repositorio de registros de facturación.
 */
@Repository
@RequiredArgsConstructor
@Slf4j
public class JpaBillingRecordRepositoryImpl implements BillingRecordRepository {

    private final SpringDataBillingRecordRepository jpaRepository;

    @Override
    public BillingRecord save(BillingRecord record) {
        log.debug("Saving billing record: {}", record.getInvoiceNumber());
        JpaBillingRecordEntity entity = JpaBillingRecordEntity.fromDomain(record);
        JpaBillingRecordEntity saved = jpaRepository.save(entity);
        return saved.toDomain();
    }

    @Override
    public Optional<BillingRecord> findById(UUID id) {
        return jpaRepository.findById(id)
                .map(JpaBillingRecordEntity::toDomain);
    }

    @Override
    public Optional<BillingRecord> findByInvoiceId(UUID invoiceId) {
        return jpaRepository.findByInvoiceId(invoiceId)
                .map(JpaBillingRecordEntity::toDomain);
    }

    @Override
    public List<BillingRecord> findByInvoiceNumber(String invoiceNumber) {
        return jpaRepository.findByInvoiceNumber(invoiceNumber).stream()
                .map(JpaBillingRecordEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<BillingRecord> findByDateRange(Instant from, Instant to) {
        return jpaRepository.findByRecordTimestampBetween(from, to).stream()
                .map(JpaBillingRecordEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<BillingRecord> findLastRecord() {
        return jpaRepository.findFirstByOrderByChainInfo_SequenceNumberDesc()
                .map(JpaBillingRecordEntity::toDomain);
    }

    @Override
    public List<BillingRecord> findAllOrdered() {
        return jpaRepository.findAllByOrderByChainInfo_SequenceNumberAsc().stream()
                .map(JpaBillingRecordEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long count() {
        return jpaRepository.count();
    }

    @Override
    public List<BillingRecord> findNotSubmittedToAeat() {
        return jpaRepository.findByAeatSubmissionDateIsNull().stream()
                .map(JpaBillingRecordEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<BillingRecord> findExpiredRetention(Instant now) {
        return jpaRepository.findByRetentionUntilBeforeAndLockedFalse(now).stream()
                .map(JpaBillingRecordEntity::toDomain)
                .collect(Collectors.toList());
    }
}

/**
 * Interface Spring Data JPA para BillingRecord.
 */
interface SpringDataBillingRecordRepository extends JpaRepository<JpaBillingRecordEntity, UUID> {
    Optional<JpaBillingRecordEntity> findByInvoiceId(UUID invoiceId);
    List<JpaBillingRecordEntity> findByInvoiceNumber(String invoiceNumber);
    List<JpaBillingRecordEntity> findByRecordTimestampBetween(Instant from, Instant to);
    Optional<JpaBillingRecordEntity> findFirstByOrderByChainInfo_SequenceNumberDesc();
    List<JpaBillingRecordEntity> findAllByOrderByChainInfo_SequenceNumberAsc();
    List<JpaBillingRecordEntity> findByAeatSubmissionDateIsNull();
    List<JpaBillingRecordEntity> findByRetentionUntilBeforeAndLockedFalse(Instant now);
}
