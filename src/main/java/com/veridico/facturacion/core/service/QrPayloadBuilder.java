package com.veridico.facturacion.core.service;

import com.veridico.facturacion.core.model.BillingRecord;
import com.veridico.facturacion.core.model.Invoice;
import com.veridico.facturacion.core.model.QrPayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Constructor del payload del código QR.
 *
 * Genera el contenido del QR según especificaciones normativas.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class QrPayloadBuilder {

    @Value("${veridico.qr.verification-url:}")
    private String verificationBaseUrl;

    @Value("${veridico.qr.version:1.0}")
    private String qrVersion;

    /**
     * Construye el payload del QR para una factura y su registro.
     */
    public QrPayload buildPayload(Invoice invoice, BillingRecord billingRecord) {
        log.debug("Building QR payload for invoice: {}", invoice.getFullNumber());

        String recordHash = billingRecord.getChainInfo().getCurrentHash();
        String signatureSnippet = extractSignatureSnippet(billingRecord.getDigitalSignature());

        QrPayload payload = QrPayload.builder()
                .invoiceNumber(invoice.getFullNumber())
                .issuerNif(invoice.getIssuerNif())
                .recipientNif(invoice.getCustomerNif())
                .issueDate(invoice.getIssueDate())
                .totalAmount(invoice.getTotalAmount())
                .recordHash(recordHash)
                .signatureSnippet(signatureSnippet)
                .verificationUrl(buildVerificationUrl(invoice.getFullNumber(), recordHash))
                .version(qrVersion)
                .build();

        log.debug("QR payload created: {} chars", payload.toQrString().length());

        return payload;
    }

    /**
     * Extrae un fragmento de la firma para incluir en el QR.
     * Primeros 16 caracteres.
     */
    private String extractSignatureSnippet(String signature) {
        if (signature == null || signature.isEmpty()) {
            return "";
        }

        int length = Math.min(16, signature.length());
        return signature.substring(0, length);
    }

    /**
     * Construye la URL de verificación completa.
     */
    private String buildVerificationUrl(String invoiceNumber, String hash) {
        if (verificationBaseUrl == null || verificationBaseUrl.isEmpty()) {
            return "";
        }

        return String.format("%s/verify?inv=%s&hash=%s",
                verificationBaseUrl,
                invoiceNumber,
                hash.substring(0, Math.min(16, hash.length()))
        );
    }
}
