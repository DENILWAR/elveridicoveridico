package com.veridico.facturacion.infrastructure.db;

import com.veridico.facturacion.core.model.InvoiceSequence;
import com.veridico.facturacion.core.ports.out.InvoiceSequenceRepository;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
@Slf4j
public class JpaInvoiceSequenceRepositoryImpl implements InvoiceSequenceRepository {

    private final SpringDataInvoiceSequenceRepository jpaRepository;

    @Override
    public Optional<InvoiceSequence> findBySeriesAndYearForUpdate(String series, int fiscalYear) {
        log.debug("Finding sequence for series={}, year={} with lock", series, fiscalYear);
        return jpaRepository.findBySeriesAndFiscalYearWithLock(series, fiscalYear)
                .map(JpaInvoiceSequenceEntity::toDomain);
    }

    @Override
    public InvoiceSequence save(InvoiceSequence sequence) {
        log.debug("Saving sequence: series={}, year={}, lastNumber={}",
                sequence.getSeries(), sequence.getFiscalYear(), sequence.getLastNumber());
        JpaInvoiceSequenceEntity entity = JpaInvoiceSequenceEntity.fromDomain(sequence);
        JpaInvoiceSequenceEntity saved = jpaRepository.save(entity);
        return saved.toDomain();
    }

    @Override
    public List<InvoiceSequence> findAll() {
        return jpaRepository.findAll().stream()
                .map(JpaInvoiceSequenceEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<InvoiceSequence> findBySeriesAndYear(String series, int fiscalYear) {
        return jpaRepository.findBySeriesAndFiscalYear(series, fiscalYear)
                .map(JpaInvoiceSequenceEntity::toDomain);
    }
}

interface SpringDataInvoiceSequenceRepository extends JpaRepository<JpaInvoiceSequenceEntity, UUID> {

    /**
     * SELECT FOR UPDATE: bloquea la fila hasta que termine la transacción.
     * Esto garantiza que dos requests concurrentes no obtengan el mismo número.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM JpaInvoiceSequenceEntity s WHERE s.series = :series AND s.fiscalYear = :fiscalYear")
    Optional<JpaInvoiceSequenceEntity> findBySeriesAndFiscalYearWithLock(
            @Param("series") String series,
            @Param("fiscalYear") int fiscalYear);

    Optional<JpaInvoiceSequenceEntity> findBySeriesAndFiscalYear(String series, int fiscalYear);
}
