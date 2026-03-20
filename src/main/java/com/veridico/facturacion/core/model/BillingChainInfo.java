package com.veridico.facturacion.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Información de encadenamiento de registros de facturación.
 * Implementa la cadena hash (blockchain-like) según Orden HAC/1177/2024.
 *
 * Cada registro contiene:
 * - Hash del registro actual (calculado sobre sus datos)
 * - Hash del registro anterior (enlace con el N-1)
 *
 * Esto garantiza inalterabilidad: cualquier cambio rompe la cadena.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillingChainInfo {
    /**
     * Hash SHA-256 del registro actual.
     * Calculado sobre todos los datos del registro de facturación.
     */
    private String currentHash;

    /**
     * Hash del registro inmediatamente anterior (N-1).
     * Para el primer registro, se usa un valor inicial predeterminado.
     */
    private String previousHash;

    /**
     * Número de secuencia en la cadena.
     */
    private Long sequenceNumber;

    /**
     * Algoritmo de hash utilizado (normalmente "SHA-256").
     */
    private String hashAlgorithm;

    /**
     * Verifica si este registro es el primero de la cadena.
     */
    public boolean isFirstRecord() {
        return sequenceNumber != null && sequenceNumber == 1L;
    }

    /**
     * Valor inicial para el primer registro de la cadena.
     */
    public static final String GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000";
}
