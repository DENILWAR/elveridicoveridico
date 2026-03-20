package com.veridico.facturacion.infrastructure.security;

import com.veridico.facturacion.core.ports.out.HashProvider;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Hex;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Implementación de HashProvider usando SHA-256.
 *
 * SHA-256 es el algoritmo OBLIGATORIO según RD 1007/2023 y Orden HAC/1177/2024.
 */
@Component
@Slf4j
public class HashProviderSHA256 implements HashProvider {

    private static final String ALGORITHM = "SHA-256";

    @Override
    public String calculateHash(String content) {
        if (content == null || content.isEmpty()) {
            throw new IllegalArgumentException("Content cannot be null or empty");
        }

        try {
            byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
            return calculateHash(bytes);
        } catch (Exception e) {
            log.error("Error calculating hash for content", e);
            throw new RuntimeException("Failed to calculate hash", e);
        }
    }

    @Override
    public String calculateHash(byte[] content) {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("Content cannot be null or empty");
        }

        try {
            MessageDigest digest = MessageDigest.getInstance(ALGORITHM);
            byte[] hashBytes = digest.digest(content);
            return Hex.encodeHexString(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            log.error("SHA-256 algorithm not available", e);
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    @Override
    public boolean verifyHash(String content, String expectedHash) {
        if (content == null || expectedHash == null) {
            return false;
        }

        try {
            String calculatedHash = calculateHash(content);
            return calculatedHash.equalsIgnoreCase(expectedHash);
        } catch (Exception e) {
            log.error("Error verifying hash", e);
            return false;
        }
    }
}
