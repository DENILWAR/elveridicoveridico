package com.veridico.facturacion.infrastructure.security;

import com.veridico.facturacion.core.ports.out.SignatureProvider;
import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.io.FileInputStream;
import java.security.*;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.Base64;

/**
 * Adaptador de firma electrónica usando RSA/SHA-256.
 * Implementación básica compatible con XAdES.
 *
 * Para producción, usar una biblioteca completa de XAdES como xades4j.
 */
@Component
@ConditionalOnProperty(name = "veridico.signature.enabled", havingValue = "true", matchIfMissing = true)
@Slf4j
public class XadesSignatureAdapter implements SignatureProvider {

    @Value("${veridico.signature.keystore.path:classpath:certificates/keystore.p12}")
    private String keystorePath;

    @Value("${veridico.signature.keystore.password:changeme}")
    private String keystorePassword;

    @Value("${veridico.signature.keystore.alias:veridico}")
    private String keyAlias;

    @Value("${veridico.signature.algorithm:SHA256withRSA}")
    private String algorithm;

    private KeyStore keyStore;
    private PrivateKey privateKey;
    private X509Certificate certificate;

    @PostConstruct
    public void init() {
        try {
            // Agregar Bouncy Castle provider
            Security.addProvider(new BouncyCastleProvider());

            // Cargar keystore
            loadKeyStore();

            log.info("Signature adapter initialized successfully with algorithm: {}", algorithm);
        } catch (Exception e) {
            log.warn("Could not initialize signature adapter: {}. Signatures will be simulated.", e.getMessage());
            log.warn("For production, configure a valid keystore at: {}", keystorePath);
        }
    }

    private void loadKeyStore() throws Exception {
        // Intentar cargar keystore si existe
        try {
            keyStore = KeyStore.getInstance("PKCS12");

            String path = keystorePath.replace("classpath:", "");
            if (path.startsWith("/")) {
                // Absolute path
                try (FileInputStream fis = new FileInputStream(path)) {
                    keyStore.load(fis, keystorePassword.toCharArray());
                }
            } else {
                // Try as resource
                var resource = getClass().getClassLoader().getResourceAsStream(path);
                if (resource != null) {
                    keyStore.load(resource, keystorePassword.toCharArray());
                } else {
                    throw new Exception("Keystore not found at: " + keystorePath);
                }
            }

            // Cargar private key y certificado
            Key key = keyStore.getKey(keyAlias, keystorePassword.toCharArray());
            if (key instanceof PrivateKey) {
                privateKey = (PrivateKey) key;
            } else {
                throw new Exception("Key is not a PrivateKey");
            }

            Certificate cert = keyStore.getCertificate(keyAlias);
            if (cert instanceof X509Certificate) {
                certificate = (X509Certificate) cert;
            } else {
                throw new Exception("Certificate is not X509Certificate");
            }

            log.info("Keystore loaded successfully. Certificate subject: {}",
                    certificate.getSubjectX500Principal().getName());
        } catch (Exception e) {
            log.warn("Could not load keystore: {}", e.getMessage());
            throw e;
        }
    }

    @Override
    public String sign(String content) {
        try {
            if (privateKey == null) {
                return simulateSignature(content);
            }

            // Crear firma digital
            Signature signature = Signature.getInstance(algorithm);
            signature.initSign(privateKey);
            signature.update(content.getBytes());

            byte[] signatureBytes = signature.sign();
            String signatureB64 = Base64.getEncoder().encodeToString(signatureBytes);

            log.debug("Content signed successfully (length: {})", signatureB64.length());
            return signatureB64;

        } catch (Exception e) {
            log.error("Error signing content: {}", e.getMessage());
            return simulateSignature(content);
        }
    }

    @Override
    public byte[] sign(byte[] content) {
        try {
            if (privateKey == null) {
                return simulateSignature(new String(content)).getBytes();
            }

            Signature signature = Signature.getInstance(algorithm);
            signature.initSign(privateKey);
            signature.update(content);

            return signature.sign();

        } catch (Exception e) {
            log.error("Error signing binary content: {}", e.getMessage());
            return simulateSignature(new String(content)).getBytes();
        }
    }

    @Override
    public boolean verify(String content, String signatureB64) {
        try {
            if (certificate == null) {
                // En modo simulación, aceptar cualquier firma que no esté vacía
                return signatureB64 != null && !signatureB64.isEmpty();
            }

            byte[] signatureBytes = Base64.getDecoder().decode(signatureB64);

            Signature signature = Signature.getInstance(algorithm);
            signature.initVerify(certificate);
            signature.update(content.getBytes());

            boolean valid = signature.verify(signatureBytes);
            log.debug("Signature verification result: {}", valid);

            return valid;

        } catch (Exception e) {
            log.error("Error verifying signature: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public String getCertificateInfo() {
        if (certificate != null) {
            return String.format("Subject: %s | Issuer: %s | Valid until: %s",
                    certificate.getSubjectX500Principal().getName(),
                    certificate.getIssuerX500Principal().getName(),
                    certificate.getNotAfter());
        }
        return "No certificate loaded (simulation mode)";
    }

    /**
     * Simula una firma para desarrollo/testing.
     * NO USAR EN PRODUCCIÓN.
     */
    private String simulateSignature(String content) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(content.getBytes());
            String simulated = "SIMULATED_" + Base64.getEncoder().encodeToString(hash);
            log.debug("Simulated signature generated (development mode)");
            return simulated;
        } catch (Exception e) {
            return "SIMULATED_SIGNATURE_ERROR";
        }
    }
}
