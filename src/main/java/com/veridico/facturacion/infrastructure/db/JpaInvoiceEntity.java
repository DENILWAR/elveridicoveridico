package com.veridico.facturacion.infrastructure.db;

import com.veridico.facturacion.core.model.*;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Entidad JPA para Invoice.
 * Mapea el modelo de dominio a la tabla de base de datos.
 */
@Entity
@Table(name = "invoices")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JpaInvoiceEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "series", nullable = false, length = 20)
    private String series;

    @Column(name = "number", nullable = false, length = 50)
    private String number;

    @Column(name = "full_number", nullable = false, unique = true, length = 100)
    private String fullNumber;

    @Column(name = "issue_date", nullable = false)
    private Instant issueDate;

    @Column(name = "operation_date")
    private Instant operationDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private InvoiceStatus status;

    @Column(name = "issuer_nif", nullable = false, length = 20)
    private String issuerNif;

    @Column(name = "issuer_name", nullable = false, length = 255)
    private String issuerName;

    @Column(name = "issuer_address", length = 500)
    private String issuerAddress;

    @Column(name = "customer_nif", nullable = false, length = 20)
    private String customerNif;

    @Column(name = "customer_name", nullable = false, length = 255)
    private String customerName;

    @Column(name = "customer_address", length = 500)
    private String customerAddress;

    @Column(name = "customer_email", length = 255)
    private String customerEmail;

    @Column(name = "issuer_email", length = 255)
    private String issuerEmail;

    @Column(name = "issuer_phone", length = 20)
    private String issuerPhone;

    @Column(name = "issuer_iban", length = 34)
    private String issuerIban;

    @Column(name = "due_date")
    private Instant dueDate;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<JpaInvoiceLineEntity> lines = new ArrayList<>();

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<JpaTaxLineEntity> taxes = new ArrayList<>();

    @Column(name = "taxable_base", nullable = false, precision = 19, scale = 2)
    private BigDecimal taxableBase;

    @Column(name = "total_tax", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalTax;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "notes", length = 2000)
    private String notes;

    @Column(name = "payment_method", length = 50)
    private String paymentMethod;

    @Column(name = "invoice_type", length = 50)
    private String invoiceType;

    @Column(name = "rectified_invoice_id")
    private UUID rectifiedInvoiceId;

    @Column(name = "rectified_invoice_number", length = 100)
    private String rectifiedInvoiceNumber;

    @Column(name = "rectification_reason", length = 500)
    private String rectificationReason;

    @Column(name = "digital_signature", columnDefinition = "TEXT")
    private String digitalSignature;

    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "timestamp", column = @Column(name = "timestamp_instant")),
        @AttributeOverride(name = "authority", column = @Column(name = "timestamp_authority")),
        @AttributeOverride(name = "contentHash", column = @Column(name = "timestamp_content_hash")),
        @AttributeOverride(name = "token", column = @Column(name = "timestamp_token")),
        @AttributeOverride(name = "hashAlgorithm", column = @Column(name = "hash_algorithm"))
    })
    private TimeStampInfo timestamp;

    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "softwareName", column = @Column(name = "software_name")),
        @AttributeOverride(name = "version", column = @Column(name = "software_version")),
        @AttributeOverride(name = "developerNif", column = @Column(name = "software_developer_nif")),
        @AttributeOverride(name = "developerName", column = @Column(name = "developer_name")),
        @AttributeOverride(name = "softwareId", column = @Column(name = "software_id")),
        @AttributeOverride(name = "installationId", column = @Column(name = "software_installation_id")),
        @AttributeOverride(name = "binaryHash", column = @Column(name = "binary_hash"))
    })
    private SoftwareFingerprint softwareFingerprint;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "created_by", length = 100)
    private String createdBy;

    @Column(name = "pdf_path", length = 500)
    private String pdfPath;

    /**
     * Convierte esta entidad JPA a modelo de dominio.
     */
    public Invoice toDomain() {
        return Invoice.builder()
                .id(id)
                .series(series)
                .number(number)
                .fullNumber(fullNumber)
                .issueDate(issueDate)
                .operationDate(operationDate)
                .status(status)
                .issuerNif(issuerNif)
                .issuerName(issuerName)
                .issuerAddress(issuerAddress)
                .customerNif(customerNif)
                .customerName(customerName)
                .customerAddress(customerAddress)
                .customerEmail(customerEmail)
                .issuerEmail(issuerEmail)
                .issuerPhone(issuerPhone)
                .issuerIban(issuerIban)
                .dueDate(dueDate)
                .lines(lines.stream().map(JpaInvoiceLineEntity::toDomain).collect(Collectors.toList()))
                .taxes(taxes.stream().map(JpaTaxLineEntity::toDomain).collect(Collectors.toList()))
                .taxableBase(taxableBase)
                .totalTax(totalTax)
                .totalAmount(totalAmount)
                .description(description)
                .notes(notes)
                .paymentMethod(paymentMethod)
                .invoiceType(invoiceType)
                .rectifiedInvoiceId(rectifiedInvoiceId)
                .rectifiedInvoiceNumber(rectifiedInvoiceNumber)
                .rectificationReason(rectificationReason)
                .digitalSignature(digitalSignature)
                .timestamp(timestamp)
                .softwareFingerprint(softwareFingerprint)
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .createdBy(createdBy)
                .pdfPath(pdfPath)
                .build();
    }

    /**
     * Convierte un modelo de dominio a entidad JPA.
     */
    public static JpaInvoiceEntity fromDomain(Invoice invoice) {
        JpaInvoiceEntity entity = JpaInvoiceEntity.builder()
                .id(invoice.getId())
                .series(invoice.getSeries())
                .number(invoice.getNumber())
                .fullNumber(invoice.getFullNumber())
                .issueDate(invoice.getIssueDate())
                .operationDate(invoice.getOperationDate())
                .status(invoice.getStatus())
                .issuerNif(invoice.getIssuerNif())
                .issuerName(invoice.getIssuerName())
                .issuerAddress(invoice.getIssuerAddress())
                .customerNif(invoice.getCustomerNif())
                .customerName(invoice.getCustomerName())
                .customerAddress(invoice.getCustomerAddress())
                .customerEmail(invoice.getCustomerEmail())
                .issuerEmail(invoice.getIssuerEmail())
                .issuerPhone(invoice.getIssuerPhone())
                .issuerIban(invoice.getIssuerIban())
                .dueDate(invoice.getDueDate())
                .taxableBase(invoice.getTaxableBase())
                .totalTax(invoice.getTotalTax())
                .totalAmount(invoice.getTotalAmount())
                .description(invoice.getDescription())
                .notes(invoice.getNotes())
                .paymentMethod(invoice.getPaymentMethod())
                .invoiceType(invoice.getInvoiceType())
                .rectifiedInvoiceId(invoice.getRectifiedInvoiceId())
                .rectifiedInvoiceNumber(invoice.getRectifiedInvoiceNumber())
                .rectificationReason(invoice.getRectificationReason())
                .digitalSignature(invoice.getDigitalSignature())
                .timestamp(invoice.getTimestamp())
                .softwareFingerprint(invoice.getSoftwareFingerprint())
                .createdAt(invoice.getCreatedAt())
                .updatedAt(invoice.getUpdatedAt())
                .createdBy(invoice.getCreatedBy())
                .pdfPath(invoice.getPdfPath())
                .build();

        // Map lines
        if (invoice.getLines() != null) {
            List<JpaInvoiceLineEntity> lineEntities = invoice.getLines().stream()
                    .map(line -> JpaInvoiceLineEntity.fromDomain(line, entity))
                    .collect(Collectors.toList());
            entity.setLines(lineEntities);
        }

        // Map taxes
        if (invoice.getTaxes() != null) {
            List<JpaTaxLineEntity> taxEntities = invoice.getTaxes().stream()
                    .map(tax -> JpaTaxLineEntity.fromDomain(tax, entity))
                    .collect(Collectors.toList());
            entity.setTaxes(taxEntities);
        }

        return entity;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
