package com.veridico.facturacion.core.model;

/**
 * Estados legales de una factura según normativa española.
 * Cumple con el ciclo de vida establecido en RD 1007/2023.
 */
public enum InvoiceStatus {
    /**
     * Factura creada pero aún no firmada ni enviada.
     * Permite modificaciones antes de la firma.
     */
    BORRADOR,

    /**
     * Factura firmada digitalmente (registro inmutable creado).
     * Ya no se puede modificar directamente.
     */
    FIRMADA,

    /**
     * Factura enviada a la AEAT (modo Verifactu).
     * Confirmación de recepción por la administración.
     */
    ENVIADA,

    /**
     * Factura rectificada mediante una factura rectificativa.
     * La original permanece pero marcada como rectificada.
     */
    RECTIFICADA,

    /**
     * Factura anulada formalmente.
     * Requiere registro de anulación en cadena de auditoría.
     */
    ANULADA,

    /**
     * Factura bloqueada para conservación legal.
     * No permite ninguna operación (fin del período de retención).
     */
    BLOQUEADA
}
