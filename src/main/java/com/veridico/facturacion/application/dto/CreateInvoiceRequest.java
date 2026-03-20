package com.veridico.facturacion.application.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * DTO para creación de facturas.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateInvoiceRequest {

    @NotBlank(message = "Serie es obligatoria")
    @Size(max = 10)
    private String series;

    /**
     * Número de factura. Si no se proporciona, se genera automáticamente
     * de forma correlativa dentro de la serie y año fiscal.
     */
    @Size(max = 50)
    private String number;

    private Instant issueDate;

    private Instant operationDate;

    @NotBlank(message = "NIF del emisor es obligatorio")
    @Pattern(regexp = "^[A-Z0-9]{9}$", message = "NIF inválido")
    private String issuerNif;

    @NotBlank(message = "Nombre del emisor es obligatorio")
    @Size(max = 255)
    private String issuerName;

    @Size(max = 500)
    private String issuerAddress;

    @Email
    private String issuerEmail;

    private String issuerPhone;

    private String issuerIban;

    private Instant dueDate;

    @NotBlank(message = "NIF del cliente es obligatorio")
    @Pattern(regexp = "^[A-Z0-9]{9}$", message = "NIF inválido")
    private String customerNif;

    @NotBlank(message = "Nombre del cliente es obligatorio")
    @Size(max = 255)
    private String customerName;

    @Size(max = 500)
    private String customerAddress;

    @Email
    private String customerEmail;

    @NotEmpty(message = "Debe haber al menos una línea")
    @Valid
    @Builder.Default
    private List<InvoiceLineDTO> lines = new ArrayList<>();

    @Valid
    @Builder.Default
    private List<TaxLineDTO> taxes = new ArrayList<>();

    @Size(max = 1000)
    private String description;

    @Size(max = 2000)
    private String notes;

    @Size(max = 50)
    private String paymentMethod;

    @Size(max = 50)
    private String invoiceType;

    // Para facturas rectificativas
    private String rectifiedInvoiceNumber;
    private String rectificationReason;
}
