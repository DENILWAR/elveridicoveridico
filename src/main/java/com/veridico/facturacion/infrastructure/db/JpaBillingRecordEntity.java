package com.veridico.facturacion.infrastructure.db;

import com.veridico.facturacion.core.model.*;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Entidad JPA para BillingRecord.
 * Registro INMUTABLE de facturación según Orden HAC/1177/2024.
 */
@Entity
@Table(name = "billing_records")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JpaBillingRecordEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "record_type", nullable = false, length = 20)
    private BillingRecordType recordType;

    @Column(name = "invoice_id", nullable = false)
    private UUID invoiceId;

    @Column(name = "invoice_number", nullable = false, length = 100)
    private String invoiceNumber;

    @Column(name = "record_timestamp", nullable = false)
    private Instant recordTimestamp;

    @Column(name = "issuer_nif", nullable = false, length = 20)
    private String issuerNif;

    @Column(name = "recipient_nif", nullable = false, length = 20)
    private String recipientNif;

    @Column(name = "operation_description", length = 1000)
    private String operationDescription;

    @Column(name = "taxable_base", nullable = false, precision = 19, scale = 2)
    private BigDecimal taxableBase;

    @Column(name = "vat_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal vatAmount;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "invoice_type", length = 50)
    private String invoiceType;

    @Column(name = "rectified_invoice_number", length = 100)
    private String rectifiedInvoiceNumber;

    // Chain Info (Embedded)
    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "currentHash", column = @Column(name = "chain_current_hash", length = 64)),
        @AttributeOverride(name = "previousHash", column = @Column(name = "chain_previous_hash", length = 64)),
        @AttributeOverride(name = "sequenceNumber", column = @Column(name = "chain_sequence_number")),
        @AttributeOverride(name = "hashAlgorithm", column = @Column(name = "chain_hash_algorithm", length = 20))
    })
    private BillingChainInfo chainInfo;

    @Column(name = "digital_signature", columnDefinition = "TEXT")
    private String digitalSignature;

    // Timestamp Info (Embedded)
    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "timestamp", column = @Column(name = "timestamp_instant")),
        @AttributeOverride(name = "authority", column = @Column(name = "timestamp_authority")),
        @AttributeOverride(name = "contentHash", column = @Column(name = "timestamp_content_hash")),
        @AttributeOverride(name = "token", column = @Column(name = "timestamp_token", columnDefinition = "TEXT"))
    })
    private TimeStampInfo timestamp;

    // Software Fingerprint (Embedded)
    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "softwareName", column = @Column(name = "software_name")),
        @AttributeOverride(name = "version", column = @Column(name = "software_version")),
        @AttributeOverride(name = "developerNif", column = @Column(name = "software_developer_nif")),
        @AttributeOverride(name = "developerName", column = @Column(name = "software_developer_name")),
        @AttributeOverride(name = "softwareId", column = @Column(name = "software_id")),
        @AttributeOverride(name = "installationId", column = @Column(name = "software_installation_id")),
        @AttributeOverride(name = "binaryHash", column = @Column(name = "software_binary_hash"))
    })
    private SoftwareFingerprint softwareFingerprint;

    // QR Payload (Embedded)
    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "version", column = @Column(name = "qr_version")),
        @AttributeOverride(name = "invoiceNumber", column = @Column(name = "qr_invoice_number")),
        @AttributeOverride(name = "issuerNif", column = @Column(name = "qr_issuer_nif")),
        @AttributeOverride(name = "recipientNif", column = @Column(name = "qr_recipient_nif")),
        @AttributeOverride(name = "issueDate", column = @Column(name = "qr_issue_date")),
        @AttributeOverride(name = "totalAmount", column = @Column(name = "qr_total_amount")),
        @AttributeOverride(name = "signature", column = @Column(name = "qr_signature", length = 500)),
        @AttributeOverride(name = "verificationUrl", column = @Column(name = "qr_verification_url"))
    })
    private QrPayload qrPayload;

    @Column(name = "aeat_submission_hash", length = 64)
    private String aeatSubmissionHash;

    @Column(name = "aeat_submission_date")
    private Instant aeatSubmissionDate;

    @Column(name = "aeat_response_code", length = 50)
    private String aeatResponseCode;

    @Column(name = "retention_status", length = 50)
    private String retentionStatus;

    @Column(name = "retention_until")
    private Instant retentionUntil;

    @Column(name = "locked", nullable = false)
    private boolean locked;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Convierte a modelo de dominio.
     */
    public BillingRecord toDomain() {
        return BillingRecord.builder()
                .id(id)
                .recordType(recordType)
                .invoiceId(invoiceId)
                .invoiceNumber(invoiceNumber)
                .recordTimestamp(recordTimestamp)
                .issuerNif(issuerNif)
                .recipientNif(recipientNif)
                .operationDescription(operationDescription)
                .taxableBase(taxableBase)
                .vatAmount(vatAmount)
                .totalAmount(totalAmount)
                .invoiceType(invoiceType)
                .rectifiedInvoiceNumber(rectifiedInvoiceNumber)
                .chainInfo(chainInfo)
                .digitalSignature(digitalSignature)
                .timestamp(timestamp)
                .softwareFingerprint(softwareFingerprint)
                .qrPayload(qrPayload)
                .aeatSubmissionHash(aeatSubmissionHash)
                .aeatSubmissionDate(aeatSubmissionDate)
                .aeatResponseCode(aeatResponseCode)
                .retentionStatus(retentionStatus)
                .retentionUntil(retentionUntil)
                .locked(locked)
                .createdAt(createdAt)
                .build();
    }

    /**
     * Convierte desde modelo de dominio.
     */
    public static JpaBillingRecordEntity fromDomain(BillingRecord record) {
        return JpaBillingRecordEntity.builder()
                .id(record.getId())
                .recordType(record.getRecordType())
                .invoiceId(record.getInvoiceId())
                .invoiceNumber(record.getInvoiceNumber())
                .recordTimestamp(record.getRecordTimestamp())
                .issuerNif(record.getIssuerNif())
                .recipientNif(record.getRecipientNif())
                .operationDescription(record.getOperationDescription())
                .taxableBase(record.getTaxableBase())
                .vatAmount(record.getVatAmount())
                .totalAmount(record.getTotalAmount())
                .invoiceType(record.getInvoiceType())
                .rectifiedInvoiceNumber(record.getRectifiedInvoiceNumber())
                .chainInfo(record.getChainInfo())
                .digitalSignature(record.getDigitalSignature())
                .timestamp(record.getTimestamp())
                .softwareFingerprint(record.getSoftwareFingerprint())
                .qrPayload(record.getQrPayload())
                .aeatSubmissionHash(record.getAeatSubmissionHash())
                .aeatSubmissionDate(record.getAeatSubmissionDate())
                .aeatResponseCode(record.getAeatResponseCode())
                .retentionStatus(record.getRetentionStatus())
                .retentionUntil(record.getRetentionUntil())
                .locked(record.isLocked())
                .createdAt(record.getCreatedAt())
                .build();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
