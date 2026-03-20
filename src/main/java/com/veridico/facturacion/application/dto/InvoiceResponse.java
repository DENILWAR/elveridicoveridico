package com.veridico.facturacion.application.dto;

import com.veridico.facturacion.core.model.InvoiceStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceResponse {

    private UUID id;
    private String fullNumber;
    private String series;
    private String number;
    private Instant issueDate;
    private InvoiceStatus status;

    private String issuerNif;
    private String issuerName;
    private String customerNif;
    private String customerName;

    private List<InvoiceLineDTO> lines;
    private List<TaxLineDTO> taxes;

    private BigDecimal taxableBase;
    private BigDecimal totalTax;
    private BigDecimal totalAmount;

    private String description;
    private String invoiceType;

    private String qrBase64; // QR code en Base64
    private String digitalSignature;

    private Instant createdAt;
    private Instant updatedAt;
}
