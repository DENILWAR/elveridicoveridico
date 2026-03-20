package com.veridico.facturacion.infrastructure.timestamp;

import com.veridico.facturacion.core.model.TimeStampInfo;
import com.veridico.facturacion.core.ports.out.TimeStampProvider;
import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.asn1.ASN1ObjectIdentifier;
import org.bouncycastle.tsp.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.time.Instant;

/**
 * Adaptador de timestamp usando RFC 3161 (Time Stamp Protocol).
 * Se conecta a una autoridad de sellado temporal (TSA) externa.
 *
 * Para producción, configurar una TSA confiable.
 */
@Component
@ConditionalOnProperty(name = "veridico.timestamp.provider", havingValue = "RFC3161")
@Slf4j
public class Rfc3161TimeStampAdapter implements TimeStampProvider {

    @Value("${veridico.timestamp.tsa-url}")
    private String tsaUrl;

    @Value("${veridico.timestamp.timeout:30000}")
    private int timeout;

    private static final String HASH_ALGORITHM = "SHA-256";
    private static final ASN1ObjectIdentifier HASH_ALGORITHM_OID =
            new ASN1ObjectIdentifier("2.16.840.1.101.3.4.2.1"); // SHA-256

    @Override
    public TimeStampInfo generateTimestamp(String contentHash) {
        try {
            log.debug("Generating RFC 3161 timestamp for hash: {}", contentHash);

            // 1. Crear el TimeStamp Request
            byte[] hashBytes = hexStringToByteArray(contentHash);
            TimeStampRequestGenerator reqGen = new TimeStampRequestGenerator();
            reqGen.setCertReq(true);

            BigInteger nonce = BigInteger.valueOf(System.currentTimeMillis());
            TimeStampRequest request = reqGen.generate(HASH_ALGORITHM_OID, hashBytes, nonce);

            // 2. Enviar a TSA
            byte[] requestBytes = request.getEncoded();
            byte[] responseBytes = sendRequestToTSA(requestBytes);

            // 3. Procesar respuesta
            TimeStampResponse response = new TimeStampResponse(responseBytes);
            response.validate(request);

            if (response.getStatus() != 0) {
                throw new Exception("TSA returned error status: " + response.getStatusString());
            }

            TimeStampToken token = response.getTimeStampToken();
            Instant timestamp = token.getTimeStampInfo().getGenTime().toInstant();

            log.info("RFC 3161 timestamp generated successfully from TSA: {}", tsaUrl);

            return TimeStampInfo.builder()
                    .timestamp(timestamp)
                    .authority(tsaUrl)
                    .contentHash(contentHash)
                    .hashAlgorithm(HASH_ALGORITHM)
                    .token(token.getEncoded())
                    .build();

        } catch (Exception e) {
            log.error("Failed to generate RFC 3161 timestamp: {}", e.getMessage());
            // Fallback a timestamp de sistema
            return fallbackToSystemTimestamp(contentHash);
        }
    }

    @Override
    public boolean verifyTimestamp(TimeStampInfo timestamp, String contentHash) {
        if (timestamp == null || timestamp.getToken() == null) {
            log.warn("Invalid timestamp: missing token");
            return false;
        }

        try {
            TimeStampToken token = new TimeStampToken(
                    new org.bouncycastle.cms.CMSSignedData(timestamp.getToken())
            );

            // Verificar firma del token
            token.validate(null); // En producción, validar contra certificado TSA

            // Verificar hash
            byte[] expectedHash = hexStringToByteArray(contentHash);
            byte[] tokenHash = token.getTimeStampInfo().getMessageImprintDigest();

            boolean hashMatches = MessageDigest.isEqual(expectedHash, tokenHash);

            if (!hashMatches) {
                log.warn("Timestamp hash mismatch");
                return false;
            }

            log.debug("RFC 3161 timestamp verified successfully");
            return true;

        } catch (Exception e) {
            log.error("Failed to verify RFC 3161 timestamp: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public String getProviderInfo() {
        return "RFC 3161 TSA: " + tsaUrl;
    }

    /**
     * Envía la petición a la TSA vía HTTP.
     */
    private byte[] sendRequestToTSA(byte[] request) throws Exception {
        URL url = new URL(tsaUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        connection.setDoOutput(true);
        connection.setDoInput(true);
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/timestamp-query");
        connection.setRequestProperty("Content-Length", String.valueOf(request.length));
        connection.setConnectTimeout(timeout);
        connection.setReadTimeout(timeout);

        // Enviar petición
        try (OutputStream out = connection.getOutputStream()) {
            out.write(request);
            out.flush();
        }

        // Leer respuesta
        try (InputStream in = connection.getInputStream()) {
            return in.readAllBytes();
        }
    }

    /**
     * Convierte un string hexadecimal a bytes.
     */
    private byte[] hexStringToByteArray(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }

    /**
     * Fallback a timestamp de sistema si falla el RFC 3161.
     */
    private TimeStampInfo fallbackToSystemTimestamp(String contentHash) {
        log.warn("Falling back to system timestamp");
        return TimeStampInfo.builder()
                .timestamp(Instant.now())
                .authority("SYSTEM_CLOCK_FALLBACK")
                .contentHash(contentHash)
                .hashAlgorithm(HASH_ALGORITHM)
                .build();
    }
}
