package com.veridico.facturacion.infrastructure.timestamp;

import com.veridico.facturacion.core.model.TimeStampInfo;
import com.veridico.facturacion.core.ports.out.TimeStampProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Adaptador de timestamp usando el reloj del sistema.
 *
 * NOTA: Para cumplimiento estricto, usar un TSA (Time Stamping Authority)
 * externo conforme a RFC 3161. Este adaptador es para desarrollo/testing.
 */
@Component
@ConditionalOnProperty(
        name = "veridico.timestamp.provider",
        havingValue = "SYSTEM",
        matchIfMissing = true
)
@Slf4j
public class SystemClockTimeStampAdapter implements TimeStampProvider {

    @Override
    public TimeStampInfo generateTimestamp(String contentHash) {
        log.debug("Generating system timestamp for hash: {}", contentHash);

        return TimeStampInfo.builder()
                .timestamp(Instant.now())
                .authority("SYSTEM_CLOCK")
                .contentHash(contentHash)
                .hashAlgorithm("SHA-256")
                .token(null) // No token en modo sistema
                .build();
    }

    @Override
    public boolean verifyTimestamp(TimeStampInfo timestamp, String contentHash) {
        if (timestamp == null || timestamp.getTimestamp() == null) {
            return false;
        }

        // Verificar que el hash coincide
        if (timestamp.getContentHash() != null) {
            return timestamp.getContentHash().equals(contentHash);
        }

        return true;
    }

    @Override
    public String getProviderInfo() {
        return "System Clock (No external TSA) - Development/Testing Only";
    }
}
