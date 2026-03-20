package com.veridico.facturacion.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

/**
 * Línea de detalle de una factura.
 * Representa un producto o servicio facturado.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceLine {
    /**
     * Número de línea (orden).
     */
    private Integer lineNumber;

    /**
     * Descripción del producto/servicio.
     */
    private String description;

    /**
     * Cantidad.
     */
    private BigDecimal quantity;

    /**
     * Unidad de medida (ej: "unidades", "horas", "kg").
     */
    private String unit;

    /**
     * Precio unitario (sin impuestos).
     */
    private BigDecimal unitPrice;

    /**
     * Descuento aplicado (porcentaje).
     */
    private BigDecimal discountRate;

    /**
     * Importe del descuento.
     */
    private BigDecimal discountAmount;

    /**
     * Importe neto de la línea (cantidad * precio - descuento).
     */
    private BigDecimal netAmount;

    /**
     * Tipo de IVA aplicable a esta línea.
     */
    private BigDecimal taxRate;

    /**
     * Código del producto/servicio (opcional).
     */
    private String productCode;

    /**
     * Calcula el importe neto de la línea.
     */
    public void calculateNetAmount() {
        BigDecimal gross = quantity.multiply(unitPrice);

        if (discountRate != null && discountRate.compareTo(BigDecimal.ZERO) > 0) {
            discountAmount = gross.multiply(discountRate).divide(BigDecimal.valueOf(100));
            netAmount = gross.subtract(discountAmount);
        } else {
            netAmount = gross;
            discountAmount = BigDecimal.ZERO;
        }
    }
}
