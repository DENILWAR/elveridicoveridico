package com.veridico.facturacion.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Registro de Facturación - El corazón del cumplimiento legal.
 *
 * Según Orden HAC/1177/2024, cada operación de facturación debe generar
 * un registro inmutable que contenga todos los datos fiscalmente relevantes.
 *
 * Este registro:
 * - NO puede ser modificado una vez creado
 * - Forma parte de una cadena hash (blockchain-like)
 * - Debe conservarse durante el período legal (mínimo 4-6 años)
 * - Puede ser inspeccionado por la AEAT
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillingRecord {
    /**
     * Identificador único del registro.
     */
    private UUID id;

    /**
     * Tipo de registro (ALTA, RECTIFICACION, ANULACION).
     */
    private BillingRecordType recordType;

    /**
     * Referencia a la factura asociada.
     */
    private UUID invoiceId;

    /**
     * Número completo de la factura (serie/número).
     */
    private String invoiceNumber;

    /**
     * Fecha y hora exacta de generación del registro.
     */
    private Instant recordTimestamp;

    /**
     * NIF del emisor.
     */
    private String issuerNif;

    /**
     * NIF del receptor.
     */
    private String recipientNif;

    /**
     * Descripción de la operación.
     */
    private String operationDescription;

    /**
     * Base imponible.
     */
    private BigDecimal taxableBase;

    /**
     * Total de IVA.
     */
    private BigDecimal vatAmount;

    /**
     * Importe total.
     */
    private BigDecimal totalAmount;

    /**
     * Tipo de factura (ordinaria, rectificativa, etc.).
     */
    private String invoiceType;

    /**
     * Si es rectificativa, número de factura rectificada.
     */
    private String rectifiedInvoiceNumber;

    /**
     * Información de encadenamiento hash.
     */
    private BillingChainInfo chainInfo;

    /**
     * Firma digital del registro (XAdES/CAdES).
     */
    private String digitalSignature;

    /**
     * Sellado temporal del registro.
     */
    private TimeStampInfo timestamp;

    /**
     * Identificación del software emisor.
     */
    private SoftwareFingerprint softwareFingerprint;

    /**
     * Datos del QR generado (si aplica).
     */
    private QrPayload qrPayload;

    /**
     * Hash del registro enviado a AEAT (modo Verifactu).
     */
    private String aeatSubmissionHash;

    /**
     * Fecha de envío a AEAT.
     */
    private Instant aeatSubmissionDate;

    /**
     * Código de respuesta de AEAT.
     */
    private String aeatResponseCode;

    /**
     * Estado de conservación legal.
     */
    private String retentionStatus;

    /**
     * Fecha hasta la cual debe conservarse.
     */
    private Instant retentionUntil;

    /**
     * Indica si el registro está bloqueado (inmutable para siempre).
     */
    private boolean locked;

    /**
     * Fecha de creación del registro.
     */
    private Instant createdAt;

    /**
     * Calcula el contenido que debe ser hasheado para la cadena.
     */
    public String getChainableContent() {
        return String.format("%s|%s|%s|%s|%s|%s|%s|%s",
                recordType,
                invoiceNumber,
                recordTimestamp.toString(),
                issuerNif,
                recipientNif,
                taxableBase.toPlainString(),
                totalAmount.toPlainString(),
                chainInfo.getPreviousHash()
        );
    }

    /**
     * Verifica si el registro está sellado correctamente.
     */
    public boolean isProperlySealed() {
        return digitalSignature != null &&
                !digitalSignature.isEmpty() &&
                chainInfo != null &&
                chainInfo.getCurrentHash() != null;
    }
}
