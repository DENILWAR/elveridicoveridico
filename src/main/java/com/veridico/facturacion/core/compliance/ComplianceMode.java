package com.veridico.facturacion.core.compliance;

/**
 * Modo de cumplimiento del sistema de facturación.
 *
 * Define cómo el software cumple con las obligaciones del RD 1007/2023.
 */
public enum ComplianceMode {
    /**
     * Modo Verifactu: envío automático a AEAT.
     *
     * Características:
     * - Envío de registros a AEAT en tiempo real o periódico
     * - AEAT almacena y verifica los registros
     * - Menor carga de custodia para el obligado
     * - Requiere conexión con sistemas AEAT
     */
    VERIFACTU,

    /**
     * Modo No Verifactu: custodia propia.
     *
     * Características:
     * - No envía automáticamente a AEAT
     * - El obligado debe custodiar los registros
     * - Debe proporcionar registros bajo requerimiento
     * - Mayor responsabilidad de conservación
     */
    NO_VERIFACTU
}
