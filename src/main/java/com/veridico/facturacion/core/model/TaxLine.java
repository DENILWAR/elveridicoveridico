package com.veridico.facturacion.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

/**
 * Línea de impuesto aplicada a una factura.
 * Soporta IVA, IRPF, recargo de equivalencia, etc.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxLine {
    /**
     * Tipo de impuesto (IVA, IRPF, RE, etc.).
     */
    private String taxType;

    /**
     * Descripción del impuesto.
     */
    private String description;

    /**
     * Base imponible sobre la que se calcula.
     */
    private BigDecimal taxableBase;

    /**
     * Porcentaje de impuesto (ej: 21.00 para IVA del 21%).
     */
    private BigDecimal taxRate;

    /**
     * Importe del impuesto calculado.
     */
    private BigDecimal taxAmount;

    /**
     * Indica si es un impuesto retenido (como IRPF).
     */
    private boolean isWithheld;

    /**
     * Calcula el importe del impuesto basándose en la base y el tipo.
     */
    public void calculateTaxAmount() {
        if (taxableBase != null && taxRate != null) {
            this.taxAmount = taxableBase.multiply(taxRate).divide(BigDecimal.valueOf(100));
        }
    }
}
