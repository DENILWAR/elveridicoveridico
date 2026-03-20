package com.veridico.facturacion.api;

import com.veridico.facturacion.core.service.ChainingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador REST para registros de facturación y verificación.
 */
@RestController
@RequestMapping("/billing-records")
@RequiredArgsConstructor
@Slf4j
public class BillingRecordController {

    private final ChainingService chainingService;

    /**
     * Verifica la integridad de la cadena hash completa.
     */
    @GetMapping("/verify-chain")
    public ResponseEntity<ChainVerificationResponse> verifyChain() {
        log.info("REST: Verifying chain integrity");

        boolean valid = chainingService.verifyChainIntegrity();
        String lastHash = chainingService.getLastChainHash();
        long nextSequence = chainingService.getNextSequenceNumber();

        ChainVerificationResponse response = new ChainVerificationResponse(
                valid,
                valid ? "Chain integrity verified successfully" : "Chain integrity verification FAILED",
                lastHash,
                nextSequence - 1
        );

        return ResponseEntity.ok(response);
    }

    record ChainVerificationResponse(
            boolean valid,
            String message,
            String lastHash,
            long totalRecords
    ) {}
}
