package com.veridico.facturacion.infrastructure.db;

import com.veridico.facturacion.core.model.Invoice;
import com.veridico.facturacion.core.model.InvoiceStatus;
import com.veridico.facturacion.core.ports.out.InvoiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implementación JPA del repositorio de facturas.
 */
@Repository
@RequiredArgsConstructor
@Slf4j
public class JpaInvoiceRepositoryImpl implements InvoiceRepository {

    private final SpringDataInvoiceRepository jpaRepository;

    @Override
    public Invoice save(Invoice invoice) {
        log.debug("Saving invoice: {}", invoice.getFullNumber());
        JpaInvoiceEntity entity = JpaInvoiceEntity.fromDomain(invoice);
        JpaInvoiceEntity saved = jpaRepository.save(entity);
        return saved.toDomain();
    }

    @Override
    public Optional<Invoice> findById(UUID id) {
        return jpaRepository.findById(id)
                .map(JpaInvoiceEntity::toDomain);
    }

    @Override
    public Optional<Invoice> findByFullNumber(String fullNumber) {
        return jpaRepository.findByFullNumber(fullNumber)
                .map(JpaInvoiceEntity::toDomain);
    }

    @Override
    public List<Invoice> findByStatus(InvoiceStatus status) {
        return jpaRepository.findByStatus(status).stream()
                .map(JpaInvoiceEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Invoice> findByIssuerNifAndDateRange(String issuerNif, Instant from, Instant to) {
        return jpaRepository.findByIssuerNifAndIssueDateBetween(issuerNif, from, to).stream()
                .map(JpaInvoiceEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Invoice> findByCustomerNif(String customerNif) {
        return jpaRepository.findByCustomerNif(customerNif).stream()
                .map(JpaInvoiceEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Invoice> findAll() {
        return jpaRepository.findAll().stream()
                .map(JpaInvoiceEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void delete(Invoice invoice) {
        jpaRepository.deleteById(invoice.getId());
    }

    @Override
    public boolean existsByFullNumber(String fullNumber) {
        return jpaRepository.existsByFullNumber(fullNumber);
    }

    @Override
    public long count() {
        return jpaRepository.count();
    }

    @Override
    public Optional<String> findNextNumber(String series, int year) {
        return jpaRepository.findTopBySeriesOrderByNumberDesc(series)
                .map(entity -> {
                    try {
                        int lastNumber = Integer.parseInt(entity.getNumber());
                        return String.format("%04d", lastNumber + 1);
                    } catch (NumberFormatException e) {
                        return "0001";
                    }
                });
    }
}

/**
 * Interface Spring Data JPA para Invoice.
 */
interface SpringDataInvoiceRepository extends JpaRepository<JpaInvoiceEntity, UUID> {
    Optional<JpaInvoiceEntity> findByFullNumber(String fullNumber);
    List<JpaInvoiceEntity> findByStatus(InvoiceStatus status);
    List<JpaInvoiceEntity> findByIssuerNifAndIssueDateBetween(String issuerNif, Instant from, Instant to);
    List<JpaInvoiceEntity> findByCustomerNif(String customerNif);
    boolean existsByFullNumber(String fullNumber);
    Optional<JpaInvoiceEntity> findTopBySeriesOrderByNumberDesc(String series);
}
