package com.veridico.facturacion.infrastructure.db;

import com.veridico.facturacion.core.model.InvoiceSequence;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "invoice_sequences",
       uniqueConstraints = @UniqueConstraint(columnNames = {"series", "fiscal_year"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JpaInvoiceSequenceEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "series", nullable = false, length = 10)
    private String series;

    @Column(name = "fiscal_year", nullable = false)
    private int fiscalYear;

    @Column(name = "last_number", nullable = false)
    private long lastNumber;

    @Column(name = "number_format", nullable = false, length = 100)
    private String numberFormat;

    @Column(name = "number_padding", nullable = false)
    private int numberPadding;

    @Column(name = "number_prefix", length = 20)
    private String numberPrefix;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public InvoiceSequence toDomain() {
        return InvoiceSequence.builder()
                .id(id)
                .series(series)
                .fiscalYear(fiscalYear)
                .lastNumber(lastNumber)
                .numberFormat(numberFormat)
                .numberPadding(numberPadding)
                .numberPrefix(numberPrefix)
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .build();
    }

    public static JpaInvoiceSequenceEntity fromDomain(InvoiceSequence seq) {
        return JpaInvoiceSequenceEntity.builder()
                .id(seq.getId())
                .series(seq.getSeries())
                .fiscalYear(seq.getFiscalYear())
                .lastNumber(seq.getLastNumber())
                .numberFormat(seq.getNumberFormat())
                .numberPadding(seq.getNumberPadding())
                .numberPrefix(seq.getNumberPrefix())
                .createdAt(seq.getCreatedAt())
                .updatedAt(seq.getUpdatedAt())
                .build();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
