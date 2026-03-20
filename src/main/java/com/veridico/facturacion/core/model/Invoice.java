package com.veridico.facturacion.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Factura - Entidad raíz del agregado de facturación.
 * Cumple con Reglamento de Facturación (RD 1619/2012) y RD 1007/2023.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Invoice {
    /**
     * Identificador único interno.
     */
    private UUID id;

    /**
     * Serie de la factura (ej: "A", "B", "FRA").
     */
    private String series;

    /**
     * Número de factura dentro de la serie.
     */
    private String number;

    /**
     * Número completo: serie + número (ej: "A/2024/0001").
     */
    private String fullNumber;

    /**
     * Fecha de emisión.
     */
    private Instant issueDate;

    /**
     * Fecha de operación (puede diferir de la emisión).
     */
    private Instant operationDate;

    /**
     * Estado actual de la factura.
     */
    private InvoiceStatus status;

    /**
     * NIF del emisor.
     */
    private String issuerNif;

    /**
     * Nombre del emisor.
     */
    private String issuerName;

    /**
     * Dirección del emisor.
     */
    private String issuerAddress;

    /**
     * NIF del cliente.
     */
    private String customerNif;

    /**
     * Nombre del cliente.
     */
    private String customerName;

    /**
     * Dirección del customer.
     */
    private String customerAddress;

    /**
     * Email del cliente (para envío electrónico).
     */
    private String customerEmail;

    // Campos adicionales del emisor
    private String issuerEmail;
    private String issuerPhone;
    private String issuerIban;

    /**
     * Fecha de vencimiento.
     */
    private Instant dueDate;

    /**
     * Líneas de detalle de la factura.
     */
    @Builder.Default
    private List<InvoiceLine> lines = new ArrayList<>();

    /**
     * Líneas de impuestos aplicados.
     */
    @Builder.Default
    private List<TaxLine> taxes = new ArrayList<>();

    /**
     * Base imponible total.
     */
    private BigDecimal taxableBase;

    /**
     * Total de impuestos.
     */
    private BigDecimal totalTax;

    /**
     * Importe total de la factura (base + impuestos).
     */
    private BigDecimal totalAmount;

    /**
     * Descripción general de la factura.
     */
    private String description;

    /**
     * Observaciones adicionales.
     */
    private String notes;

    /**
     * Forma de pago (contado, transferencia, etc.).
     */
    private String paymentMethod;

    /**
     * Tipo de factura (ordinaria, rectificativa, simplificada).
     */
    private String invoiceType;

    /**
     * Si es rectificativa, referencia a la factura original.
     */
    private UUID rectifiedInvoiceId;

    /**
     * Número de la factura rectificada (para trazabilidad).
     */
    private String rectifiedInvoiceNumber;

    /**
     * Motivo de la rectificación.
     */
    private String rectificationReason;

    /**
     * Información de firma digital (XAdES/CAdES).
     */
    private String digitalSignature;

    /**
     * Sellado temporal de la factura.
     */
    private TimeStampInfo timestamp;

    /**
     * Huella del software que generó la factura.
     */
    private SoftwareFingerprint softwareFingerprint;

    /**
     * Fecha de creación del registro.
     */
    private Instant createdAt;

    /**
     * Fecha de última modificación.
     */
    private Instant updatedAt;

    /**
     * Usuario que creó la factura.
     */
    private String createdBy;

    /**
     * Ruta relativa al PDF almacenado en el sistema de ficheros.
     * Null si el PDF aún no ha sido generado o almacenado.
     */
    private String pdfPath;

    /**
     * Calcula los totales de la factura.
     */
    public void calculateTotals() {
        // Calcular totales de líneas
        this.taxableBase = lines.stream()
                .map(InvoiceLine::getNetAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Impuestos positivos (IVA, RE, etc.)
        BigDecimal positiveTax = taxes.stream()
                .filter(t -> !t.isWithheld())
                .map(TaxLine::getTaxAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Retenciones (IRPF) - se restan
        BigDecimal withheldTax = taxes.stream()
                .filter(TaxLine::isWithheld)
                .map(TaxLine::getTaxAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // totalTax = impuestos netos (positivos - retenciones)
        this.totalTax = positiveTax.subtract(withheldTax);

        // Total = base + impuestos netos
        this.totalAmount = taxableBase.add(totalTax);
    }

    /**
     * Verifica si la factura puede ser modificada.
     */
    public boolean canBeModified() {
        return status == InvoiceStatus.BORRADOR;
    }

    /**
     * Verifica si la factura puede ser firmada.
     */
    public boolean canBeSigned() {
        return status == InvoiceStatus.BORRADOR;
    }

    /**
     * Verifica si la factura puede ser rectificada.
     */
    public boolean canBeRectified() {
        return status == InvoiceStatus.FIRMADA || status == InvoiceStatus.ENVIADA;
    }

    /**
     * Verifica si la factura puede ser anulada.
     */
    public boolean canBeCancelled() {
        return status != InvoiceStatus.ANULADA && status != InvoiceStatus.BLOQUEADA;
    }
}
