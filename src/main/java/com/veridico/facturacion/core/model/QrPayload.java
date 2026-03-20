package com.veridico.facturacion.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Payload del código QR de la factura.
 *
 * Según normativa, las facturas deben incluir un QR que contenga:
 * - Datos básicos de identificación
 * - Hash de verificación
 * - URL de verificación (opcional)
 *
 * Esto permite verificar la autenticidad de la factura.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QrPayload {
    /**
     * Número de factura completo.
     */
    private String invoiceNumber;

    /**
     * NIF del emisor.
     */
    private String issuerNif;

    /**
     * NIF del receptor.
     */
    private String recipientNif;

    /**
     * Fecha de emisión.
     */
    private Instant issueDate;

    /**
     * Importe total.
     */
    private BigDecimal totalAmount;

    /**
     * Hash SHA-256 del registro de facturación.
     */
    private String recordHash;

    /**
     * Firma digital resumida (primeros caracteres).
     */
    private String signatureSnippet;

    /**
     * URL de verificación (si está en modo Verifactu).
     */
    private String verificationUrl;

    /**
     * Versión del formato QR.
     */
    private String version;

    /**
     * Genera el contenido del QR en formato texto.
     *
     * Formato: nif_emisor|nif_receptor|numero_factura|fecha|importe|hash
     */
    public String toQrString() {
        return String.format("%s|%s|%s|%s|%s|%s",
                issuerNif,
                recipientNif,
                invoiceNumber,
                issueDate.toString(),
                totalAmount.toPlainString(),
                recordHash
        );
    }

    /**
     * URL completa con parámetros (para QR escaneables que abran web).
     */
    public String toVerificationUrl() {
        if (verificationUrl != null && !verificationUrl.isEmpty()) {
            return String.format("%s?inv=%s&hash=%s",
                    verificationUrl,
                    invoiceNumber,
                    recordHash
            );
        }
        return toQrString();
    }
}
