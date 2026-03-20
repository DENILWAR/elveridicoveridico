package com.veridico.facturacion.infrastructure.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.FileInputStream;
import java.io.InputStream;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.Date;

/**
 * Proveedor de gestión de certificados digitales.
 */
@Component
@Slf4j
public class CertificateProvider {

    /**
     * Carga un certificado desde un archivo.
     */
    public X509Certificate loadCertificate(String path, String password, String alias) throws Exception {
        KeyStore keyStore = KeyStore.getInstance("PKCS12");

        try (InputStream is = new FileInputStream(path)) {
            keyStore.load(is, password.toCharArray());
        }

        return (X509Certificate) keyStore.getCertificate(alias);
    }

    /**
     * Carga una clave privada desde un keystore.
     */
    public PrivateKey loadPrivateKey(String path, String password, String alias) throws Exception {
        KeyStore keyStore = KeyStore.getInstance("PKCS12");

        try (InputStream is = new FileInputStream(path)) {
            keyStore.load(is, password.toCharArray());
        }

        return (PrivateKey) keyStore.getKey(alias, password.toCharArray());
    }

    /**
     * Verifica si un certificado es válido (no expirado).
     */
    public boolean isCertificateValid(X509Certificate cert) {
        try {
            Date now = Date.from(Instant.now());
            cert.checkValidity(now);
            log.debug("Certificate is valid");
            return true;
        } catch (Exception e) {
            log.warn("Certificate is not valid: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Obtiene información legible del certificado.
     */
    public String getCertificateInfo(X509Certificate cert) {
        if (cert == null) {
            return "No certificate";
        }

        return String.format("""
                Certificate Information:
                Subject: %s
                Issuer: %s
                Serial Number: %s
                Valid From: %s
                Valid To: %s
                Signature Algorithm: %s
                """,
                cert.getSubjectX500Principal().getName(),
                cert.getIssuerX500Principal().getName(),
                cert.getSerialNumber(),
                cert.getNotBefore(),
                cert.getNotAfter(),
                cert.getSigAlgName()
        );
    }

    /**
     * Verifica si un certificado es cualificado (para firma electrónica avanzada).
     * Nota: Esta es una verificación simplificada.
     */
    public boolean isQualifiedCertificate(X509Certificate cert) {
        // En una implementación real, verificar:
        // 1. Que el certificado esté emitido por una CA cualificada
        // 2. Que contenga la extensión QC Statements
        // 3. Que esté en la lista de confianza de la UE (EUTL)

        String issuer = cert.getIssuerX500Principal().getName();

        // Lista simplificada de CAs conocidas en España
        return issuer.contains("FNMT") ||
               issuer.contains("Camerfirma") ||
               issuer.contains("ANF") ||
               issuer.contains("Izenpe");
    }

    /**
     * Extrae el NIF del subject del certificado (para certificados españoles).
     */
    public String extractNifFromCertificate(X509Certificate cert) {
        String subject = cert.getSubjectX500Principal().getName();

        // Buscar patrones comunes de NIF en certificados españoles
        // Ejemplo: "SERIALNUMBER=12345678Z" o "OID.2.5.4.5=12345678Z"

        String[] parts = subject.split(",");
        for (String part : parts) {
            part = part.trim();
            if (part.startsWith("SERIALNUMBER=") || part.startsWith("OID.2.5.4.5=")) {
                String value = part.substring(part.indexOf("=") + 1);
                // Limpiar y validar NIF
                if (value.matches("^[0-9]{8}[A-Z]$") || value.matches("^[XYZ][0-9]{7}[A-Z]$")) {
                    return value;
                }
            }
        }

        log.warn("Could not extract NIF from certificate subject: {}", subject);
        return null;
    }
}
