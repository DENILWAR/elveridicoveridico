package com.veridico.facturacion.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.Instant;

/**
 * Información de sellado temporal (timestamp).
 * Garantiza la fecha/hora de un evento de forma verificable.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TimeStampInfo {
    /**
     * Momento exacto del sellado.
     */
    private Instant timestamp;

    /**
     * Autoridad de sellado (TSA - Time Stamping Authority).
     */
    private String authority;

    /**
     * Token de sellado en formato RFC 3161.
     */
    private byte[] token;

    /**
     * Hash del contenido sellado.
     */
    private String contentHash;

    /**
     * Algoritmo usado para el hash (ej: SHA-256).
     */
    private String hashAlgorithm;
}
