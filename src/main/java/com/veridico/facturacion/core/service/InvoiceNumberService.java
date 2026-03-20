package com.veridico.facturacion.core.service;

import com.veridico.facturacion.core.model.InvoiceSequence;
import com.veridico.facturacion.core.ports.out.InvoiceSequenceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;

/**
 * Servicio de numeración correlativa de facturas.
 *
 * Garantiza:
 * - Números correlativos sin saltos por serie y año fiscal
 * - Seguridad en concurrencia (SELECT FOR UPDATE)
 * - Formato configurable
 * - Creación automática de secuencia si no existe
 *
 * Requisito legal: RD 1619/2012 Art. 6.1 - numeración correlativa.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InvoiceNumberService {

    private final InvoiceSequenceRepository sequenceRepository;

    @Value("${veridico.numbering.default-format:{series}/{year}/{number}}")
    private String defaultFormat;

    @Value("${veridico.numbering.default-padding:5}")
    private int defaultPadding;

    /**
     * Genera el siguiente número correlativo para una serie en el año fiscal actual.
     * Crea la secuencia automáticamente si no existe.
     *
     * DEBE ejecutarse dentro de una transacción (la provee el caller).
     *
     * @param series La serie de facturación (ej: "A", "FRA", "B")
     * @return resultado con el número, fullNumber y la secuencia actualizada
     */
    @Transactional
    public NumberResult generateNext(String series) {
        return generateNext(series, Year.now().getValue());
    }

    /**
     * Genera el siguiente número para una serie y año específicos.
     */
    @Transactional
    public NumberResult generateNext(String series, int fiscalYear) {
        String normalizedSeries = series.toUpperCase().trim();

        // Buscar secuencia con bloqueo pesimista
        InvoiceSequence sequence = sequenceRepository
                .findBySeriesAndYearForUpdate(normalizedSeries, fiscalYear)
                .orElseGet(() -> createNewSequence(normalizedSeries, fiscalYear));

        // Incrementar y obtener número formateado
        String number = sequence.nextNumber();
        String fullNumber = sequence.formatFullNumber();

        // Guardar con el contador actualizado
        sequence = sequenceRepository.save(sequence);

        log.info("Generated invoice number: {} (series={}, year={}, seq={})",
                fullNumber, normalizedSeries, fiscalYear, sequence.getLastNumber());

        return new NumberResult(number, fullNumber, sequence);
    }

    /**
     * Consulta cuál sería el siguiente número sin reservarlo.
     * Útil para mostrar en UI antes de confirmar la factura.
     */
    public NumberResult peekNext(String series) {
        return peekNext(series, Year.now().getValue());
    }

    /**
     * Consulta el siguiente número sin bloqueo ni incremento.
     */
    public NumberResult peekNext(String series, int fiscalYear) {
        String normalizedSeries = series.toUpperCase().trim();

        InvoiceSequence sequence = sequenceRepository
                .findBySeriesAndYear(normalizedSeries, fiscalYear)
                .orElseGet(() -> InvoiceSequence.createNew(
                        normalizedSeries, fiscalYear, defaultFormat, defaultPadding));

        // Simular el siguiente sin modificar
        long nextNumber = sequence.getLastNumber() + 1;
        String formattedNumber = String.format("%0" + sequence.getNumberPadding() + "d", nextNumber);

        String fullNumber = sequence.getNumberFormat()
                .replace("{series}", normalizedSeries)
                .replace("{year}", String.valueOf(fiscalYear))
                .replace("{number}", formattedNumber)
                .replace("{prefix}", sequence.getNumberPrefix() != null ? sequence.getNumberPrefix() : "");

        return new NumberResult(formattedNumber, fullNumber, sequence);
    }

    /**
     * Obtiene información de la secuencia actual de una serie.
     */
    public InvoiceSequence getSequenceInfo(String series, int fiscalYear) {
        return sequenceRepository
                .findBySeriesAndYear(series.toUpperCase().trim(), fiscalYear)
                .orElse(null);
    }

    private InvoiceSequence createNewSequence(String series, int fiscalYear) {
        log.info("Creating new invoice sequence for series={}, year={}", series, fiscalYear);
        InvoiceSequence newSequence = InvoiceSequence.createNew(
                series, fiscalYear, defaultFormat, defaultPadding);
        return sequenceRepository.save(newSequence);
    }

    /**
     * Resultado de la generación de número.
     */
    public record NumberResult(
            /** Número formateado con padding (ej: "00001") */
            String number,
            /** Número completo según formato (ej: "A/2026/00001") */
            String fullNumber,
            /** Estado de la secuencia */
            InvoiceSequence sequence
    ) {}
}
