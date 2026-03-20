package com.veridico.facturacion.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Secuencia de numeración de facturas por serie y año fiscal.
 * Garantiza correlatividad según RD 1619/2012.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceSequence {

    private UUID id;
    private String series;
    private int fiscalYear;
    private long lastNumber;
    private String numberFormat;
    private int numberPadding;
    private String numberPrefix;
    private Instant createdAt;
    private Instant updatedAt;

    /**
     * Genera el siguiente número correlativo y actualiza el contador.
     *
     * @return el número formateado (ej: "00001")
     */
    public String nextNumber() {
        lastNumber++;
        updatedAt = Instant.now();
        return getFormattedNumber();
    }

    /**
     * Devuelve el número actual formateado con padding.
     */
    public String getFormattedNumber() {
        return String.format("%0" + numberPadding + "d", lastNumber);
    }

    /**
     * Genera el fullNumber usando el formato configurado.
     * Variables: {series}, {year}, {number}, {prefix}
     *
     * Ejemplo: "{series}/{year}/{number}" con series=A, year=2026, number=00001
     *          -> "A/2026/00001"
     */
    public String formatFullNumber() {
        String result = numberFormat;
        result = result.replace("{series}", series);
        result = result.replace("{year}", String.valueOf(fiscalYear));
        result = result.replace("{number}", getFormattedNumber());
        if (numberPrefix != null) {
            result = result.replace("{prefix}", numberPrefix);
        } else {
            result = result.replace("{prefix}", "");
        }
        return result;
    }

    /**
     * Crea una secuencia nueva con valores por defecto.
     */
    public static InvoiceSequence createNew(String series, int fiscalYear,
                                             String format, int padding) {
        Instant now = Instant.now();
        return InvoiceSequence.builder()
                .id(UUID.randomUUID())
                .series(series)
                .fiscalYear(fiscalYear)
                .lastNumber(0)
                .numberFormat(format)
                .numberPadding(padding)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }
}
