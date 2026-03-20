package com.veridico.facturacion.core.compliance;

import com.veridico.facturacion.core.model.Invoice;
import com.veridico.facturacion.core.model.InvoiceStatus;
import com.veridico.facturacion.core.model.BillingRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Servicio centralizado de reglas de cumplimiento normativo.
 * Determina qué requisitos aplican según el modo de operación.
 */
@Service
@Slf4j
public class ComplianceService {

    private final ComplianceProfile profile;

    public ComplianceService(
            @Value("${veridico.compliance.mode:NO_VERIFACTU}") String mode
    ) {
        ComplianceMode complianceMode = ComplianceMode.valueOf(mode);
        this.profile = complianceMode == ComplianceMode.VERIFACTU
                ? ComplianceProfile.createVerifactuProfile()
                : ComplianceProfile.createNoVerifactuProfile();

        log.info("Compliance service initialized with mode: {}", complianceMode);
    }

    /**
     * Verifica si se requiere firma digital.
     */
    public boolean requiresSignature(Invoice invoice) {
        return profile.isRequiresSignature();
    }

    /**
     * Verifica si se requiere envío a AEAT.
     */
    public boolean requiresAeatSubmission(Invoice invoice) {
        return profile.isSendToAeat() && invoice.getStatus() == InvoiceStatus.FIRMADA;
    }

    /**
     * Verifica si una factura puede ser modificada.
     */
    public boolean canBeModified(Invoice invoice) {
        // Solo las facturas en borrador pueden modificarse
        return invoice.getStatus() == InvoiceStatus.BORRADOR;
    }

    /**
     * Verifica el cumplimiento normativo de una factura.
     * Retorna lista de errores/advertencias.
     */
    public List<String> checkCompliance(Invoice invoice) {
        List<String> issues = new ArrayList<>();

        // 1. Verificar datos obligatorios
        if (invoice.getIssuerNif() == null || invoice.getIssuerNif().isEmpty()) {
            issues.add("NIF del emisor es obligatorio");
        }

        if (invoice.getCustomerNif() == null || invoice.getCustomerNif().isEmpty()) {
            issues.add("NIF del cliente es obligatorio");
        }

        if (invoice.getFullNumber() == null || invoice.getFullNumber().isEmpty()) {
            issues.add("Número de factura es obligatorio");
        }

        if (invoice.getIssueDate() == null) {
            issues.add("Fecha de emisión es obligatoria");
        }

        if (invoice.getTotalAmount() == null) {
            issues.add("Importe total es obligatorio");
        }

        // 2. Verificar software fingerprint (obligatorio según RD 1007/2023)
        if (invoice.getSoftwareFingerprint() == null) {
            issues.add("Software fingerprint es obligatorio (RD 1007/2023 Art. 6)");
        }

        // 3. Verificar firma si está requerida
        if (profile.isRequiresSignature() && invoice.getStatus() != InvoiceStatus.BORRADOR) {
            if (invoice.getDigitalSignature() == null || invoice.getDigitalSignature().isEmpty()) {
                issues.add("Firma digital es obligatoria para facturas no borradores");
            }
        }

        // 4. Verificar timestamp si está requerido
        if (profile.isRequiresTimestamp() && invoice.getStatus() != InvoiceStatus.BORRADOR) {
            if (invoice.getTimestamp() == null) {
                issues.add("Sellado temporal es obligatorio");
            }
        }

        // 5. Verificar coherencia de importes
        if (invoice.getTaxableBase() != null && invoice.getTotalTax() != null && invoice.getTotalAmount() != null) {
            var calculatedTotal = invoice.getTaxableBase().add(invoice.getTotalTax());
            if (calculatedTotal.compareTo(invoice.getTotalAmount()) != 0) {
                issues.add("Incoherencia en totales: base + impuestos != total");
            }
        }

        if (issues.isEmpty()) {
            log.debug("Invoice {} complies with all requirements", invoice.getFullNumber());
        } else {
            log.warn("Invoice {} has {} compliance issues", invoice.getFullNumber(), issues.size());
        }

        return issues;
    }

    /**
     * Verifica el cumplimiento de un registro de facturación.
     */
    public List<String> checkBillingRecordCompliance(BillingRecord record) {
        List<String> issues = new ArrayList<>();

        // 1. Verificar encadenamiento
        if (profile.isRequiresChaining()) {
            if (record.getChainInfo() == null) {
                issues.add("Chain info es obligatorio");
            } else {
                if (record.getChainInfo().getCurrentHash() == null) {
                    issues.add("Current hash es obligatorio");
                }
                if (record.getChainInfo().getPreviousHash() == null) {
                    issues.add("Previous hash es obligatorio");
                }
            }
        }

        // 2. Verificar firma
        if (profile.isRequiresSignature()) {
            if (!record.isProperlySealed()) {
                issues.add("Record no está correctamente sellado");
            }
        }

        // 3. Verificar QR
        if (profile.isRequiresQr()) {
            if (record.getQrPayload() == null) {
                issues.add("QR payload es obligatorio");
            }
        }

        return issues;
    }

    /**
     * Obtiene el perfil de cumplimiento actual.
     */
    public ComplianceProfile getProfile() {
        return profile;
    }

    /**
     * Obtiene el modo de cumplimiento.
     */
    public ComplianceMode getMode() {
        return profile.getMode();
    }

    /**
     * Verifica si el sistema está en modo Verifactu.
     */
    public boolean isVerifactuMode() {
        return profile.getMode() == ComplianceMode.VERIFACTU;
    }
}
