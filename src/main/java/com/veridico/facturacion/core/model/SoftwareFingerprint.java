package com.veridico.facturacion.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Identificación del software emisor de facturas.
 * OBLIGATORIO según RD 1007/2023 Art. 6 - Identificación del sistema.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SoftwareFingerprint {
    /**
     * Nombre del software de facturación.
     */
    private String softwareName;

    /**
     * Versión exacta del software.
     */
    private String version;

    /**
     * NIF del desarrollador/fabricante del software.
     */
    private String developerNif;

    /**
     * Nombre del desarrollador/fabricante.
     */
    private String developerName;

    /**
     * Identificador único del software registrado.
     */
    private String softwareId;

    /**
     * Número de instalación (para múltiples instalaciones del mismo software).
     */
    private String installationId;

    /**
     * Hash SHA-256 del binario del software (para verificación de integridad).
     */
    private String binaryHash;

    /**
     * Genera una huella digital completa del software.
     */
    public String generateFingerprint() {
        return String.format("%s|%s|%s|%s|%s",
                softwareName,
                version,
                developerNif,
                softwareId,
                installationId
        );
    }
}
