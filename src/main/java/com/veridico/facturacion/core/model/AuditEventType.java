package com.veridico.facturacion.core.model;

/**
 * Tipos de eventos de auditoría que deben registrarse de forma inmutable.
 * Garantiza trazabilidad completa según RD 1007/2023.
 */
public enum AuditEventType {
    /**
     * Creación de una nueva factura.
     */
    CREATE,

    /**
     * Firma digital de la factura (registro inmutable generado).
     */
    SIGN,

    /**
     * Envío a la AEAT (Verifactu).
     */
    SEND,

    /**
     * Rectificación de factura (creación de rectificativa).
     */
    RECTIFY,

    /**
     * Anulación de factura.
     */
    CANCEL,

    /**
     * Exportación de registros para auditoría.
     */
    EXPORT,

    /**
     * Acceso a la factura (consulta).
     */
    ACCESS,

    /**
     * Bloqueo para conservación legal.
     */
    LOCK
}
