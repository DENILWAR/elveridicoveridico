package com.veridico.facturacion.core.compliance;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Perfil de cumplimiento normativo.
 * Define qué características deben aplicarse según el modo de operación.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplianceProfile {

    /**
     * Modo de cumplimiento (VERIFACTU o NO_VERIFACTU).
     */
    private ComplianceMode mode;

    /**
     * Indica si se requiere firma electrónica.
     */
    @Builder.Default
    private boolean requiresSignature = true;

    /**
     * Indica si se requiere sellado temporal.
     */
    @Builder.Default
    private boolean requiresTimestamp = true;

    /**
     * Indica si se debe generar código QR.
     */
    @Builder.Default
    private boolean requiresQr = true;

    /**
     * Indica si se debe enviar a AEAT automáticamente.
     */
    @Builder.Default
    private boolean sendToAeat = false;

    /**
     * Años de retención legal.
     */
    @Builder.Default
    private int retentionYears = 4;

    /**
     * Indica si se requiere cadena hash.
     */
    @Builder.Default
    private boolean requiresChaining = true;

    /**
     * Indica si se requiere almacenamiento inmutable.
     */
    @Builder.Default
    private boolean requiresImmutableStorage = true;

    /**
     * Crea un perfil para modo VERIFACTU.
     */
    public static ComplianceProfile createVerifactuProfile() {
        return ComplianceProfile.builder()
                .mode(ComplianceMode.VERIFACTU)
                .requiresSignature(true)
                .requiresTimestamp(true)
                .requiresQr(true)
                .sendToAeat(true)
                .retentionYears(4)
                .requiresChaining(true)
                .requiresImmutableStorage(true)
                .build();
    }

    /**
     * Crea un perfil para modo NO_VERIFACTU.
     */
    public static ComplianceProfile createNoVerifactuProfile() {
        return ComplianceProfile.builder()
                .mode(ComplianceMode.NO_VERIFACTU)
                .requiresSignature(true)
                .requiresTimestamp(true)
                .requiresQr(true)
                .sendToAeat(false)
                .retentionYears(4)
                .requiresChaining(true)
                .requiresImmutableStorage(true)
                .build();
    }
}
