package com.veridico.facturacion.core.model;

/**
 * Tipos de registros de facturación según Orden HAC/1177/2024.
 * Cada tipo representa una operación legal sobre facturas.
 */
public enum BillingRecordType {
    /**
     * Alta de una nueva factura.
     * Primer registro en la cadena para esta factura.
     */
    ALTA,

    /**
     * Rectificación de una factura existente.
     * Crea una nueva factura que corrige la anterior.
     */
    RECTIFICACION,

    /**
     * Anulación formal de una factura.
     * Marca la factura como anulada en el sistema.
     */
    ANULACION
}
