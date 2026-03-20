package com.veridico.facturacion.core.service;

import com.veridico.facturacion.core.model.Invoice;
import com.veridico.facturacion.core.model.InvoiceLine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Servicio de validación legal y técnica.
 *
 * Valida que las facturas cumplan con:
 * - Reglamento de Facturación (RD 1619/2012)
 * - RD 1007/2023 (Sistemas de Facturación)
 * - Requisitos formales de la AEAT
 */
@Service
@Slf4j
public class ValidationService {

    private static final Pattern NIF_PATTERN = Pattern.compile("^[0-9]{8}[TRWAGMYFPDXBNJZSQVHLCKE]$");
    private static final Pattern CIF_PATTERN = Pattern.compile("^[ABCDEFGHJNPQRSUVW][0-9]{7}[0-9A-J]$");
    private static final Pattern NIE_PATTERN = Pattern.compile("^[XYZ][0-9]{7}[TRWAGMYFPDXBNJZSQVHLCKE]$");

    /**
     * Valida una factura completa.
     *
     * @param invoice Factura a validar
     * @return Lista de errores encontrados (vacía si es válida)
     */
    public List<String> validateInvoice(Invoice invoice) {
        List<String> errors = new ArrayList<>();

        // Validaciones obligatorias según RD 1619/2012
        validateRequiredFields(invoice, errors);
        validateNifs(invoice, errors);
        validateInvoiceNumber(invoice, errors);
        validateAmounts(invoice, errors);
        validateLines(invoice, errors);
        validateDates(invoice, errors);

        if (errors.isEmpty()) {
            log.debug("Invoice {} validated successfully", invoice.getFullNumber());
        } else {
            log.warn("Invoice {} has {} validation errors", invoice.getFullNumber(), errors.size());
        }

        return errors;
    }

    /**
     * Valida campos obligatorios.
     */
    private void validateRequiredFields(Invoice invoice, List<String> errors) {
        if (invoice.getSeries() == null || invoice.getSeries().trim().isEmpty()) {
            errors.add("La serie de la factura es obligatoria");
        }

        if (invoice.getNumber() == null || invoice.getNumber().trim().isEmpty()) {
            errors.add("El número de factura es obligatorio");
        }

        if (invoice.getIssueDate() == null) {
            errors.add("La fecha de emisión es obligatoria");
        }

        if (invoice.getIssuerNif() == null || invoice.getIssuerNif().trim().isEmpty()) {
            errors.add("El NIF del emisor es obligatorio");
        }

        if (invoice.getIssuerName() == null || invoice.getIssuerName().trim().isEmpty()) {
            errors.add("El nombre del emisor es obligatorio");
        }

        if (invoice.getCustomerNif() == null || invoice.getCustomerNif().trim().isEmpty()) {
            errors.add("El NIF del cliente es obligatorio");
        }

        if (invoice.getCustomerName() == null || invoice.getCustomerName().trim().isEmpty()) {
            errors.add("El nombre del cliente es obligatorio");
        }

        if (invoice.getLines() == null || invoice.getLines().isEmpty()) {
            errors.add("La factura debe tener al menos una línea de detalle");
        }
    }

    /**
     * Valida formato de NIFs/CIFs.
     */
    private void validateNifs(Invoice invoice, List<String> errors) {
        if (invoice.getIssuerNif() != null && !isValidNif(invoice.getIssuerNif())) {
            errors.add("El NIF del emisor no tiene un formato válido: " + invoice.getIssuerNif());
        }

        if (invoice.getCustomerNif() != null && !isValidNif(invoice.getCustomerNif())) {
            errors.add("El NIF del cliente no tiene un formato válido: " + invoice.getCustomerNif());
        }
    }

    /**
     * Valida el número de factura.
     */
    private void validateInvoiceNumber(Invoice invoice, List<String> errors) {
        if (invoice.getFullNumber() == null || invoice.getFullNumber().trim().isEmpty()) {
            errors.add("El número completo de factura es obligatorio");
        }

        // El número debe ser único (verificado en repository)
        // El número debe seguir una secuencia (verificado en servicio)
    }

    /**
     * Valida importes.
     */
    private void validateAmounts(Invoice invoice, List<String> errors) {
        if (invoice.getTaxableBase() == null || invoice.getTaxableBase().compareTo(BigDecimal.ZERO) < 0) {
            errors.add("La base imponible debe ser mayor o igual a cero");
        }

        if (invoice.getTotalTax() == null || invoice.getTotalTax().compareTo(BigDecimal.ZERO) < 0) {
            errors.add("El total de impuestos debe ser mayor o igual a cero");
        }

        if (invoice.getTotalAmount() == null || invoice.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("El importe total debe ser mayor que cero");
        }

        // Verificar coherencia: total = base + impuestos
        if (invoice.getTaxableBase() != null && invoice.getTotalTax() != null && invoice.getTotalAmount() != null) {
            BigDecimal calculatedTotal = invoice.getTaxableBase().add(invoice.getTotalTax());
            if (calculatedTotal.compareTo(invoice.getTotalAmount()) != 0) {
                errors.add(String.format(
                        "El total no coincide con base + impuestos. Esperado: %s, encontrado: %s",
                        calculatedTotal.toPlainString(),
                        invoice.getTotalAmount().toPlainString()
                ));
            }
        }
    }

    /**
     * Valida líneas de detalle.
     */
    private void validateLines(Invoice invoice, List<String> errors) {
        if (invoice.getLines() == null) {
            return;
        }

        for (int i = 0; i < invoice.getLines().size(); i++) {
            InvoiceLine line = invoice.getLines().get(i);
            String prefix = String.format("Línea %d: ", i + 1);

            if (line.getDescription() == null || line.getDescription().trim().isEmpty()) {
                errors.add(prefix + "La descripción es obligatoria");
            }

            if (line.getQuantity() == null || line.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
                errors.add(prefix + "La cantidad debe ser mayor que cero");
            }

            if (line.getUnitPrice() == null || line.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
                errors.add(prefix + "El precio unitario debe ser mayor o igual a cero");
            }

            if (line.getNetAmount() == null || line.getNetAmount().compareTo(BigDecimal.ZERO) < 0) {
                errors.add(prefix + "El importe neto debe ser mayor o igual a cero");
            }
        }
    }

    /**
     * Valida fechas.
     */
    private void validateDates(Invoice invoice, List<String> errors) {
        if (invoice.getIssueDate() != null && invoice.getOperationDate() != null) {
            if (invoice.getOperationDate().isAfter(invoice.getIssueDate())) {
                errors.add("La fecha de operación no puede ser posterior a la fecha de emisión");
            }
        }
    }

    /**
     * Valida formato de NIF/CIF/NIE español.
     */
    public boolean isValidNif(String nif) {
        if (nif == null) {
            return false;
        }

        String normalized = nif.trim().toUpperCase().replaceAll("[^A-Z0-9]", "");

        return NIF_PATTERN.matcher(normalized).matches() ||
                CIF_PATTERN.matcher(normalized).matches() ||
                NIE_PATTERN.matcher(normalized).matches();
    }

    /**
     * Valida que una factura pueda ser rectificada.
     */
    public List<String> validateRectification(Invoice original, Invoice rectificative) {
        List<String> errors = new ArrayList<>();

        if (original == null) {
            errors.add("La factura original no existe");
            return errors;
        }

        if (!original.canBeRectified()) {
            errors.add("La factura original no puede ser rectificada en su estado actual: " + original.getStatus());
        }

        if (rectificative.getRectifiedInvoiceId() == null) {
            errors.add("Debe especificar la factura que se rectifica");
        }

        if (rectificative.getRectificationReason() == null || rectificative.getRectificationReason().trim().isEmpty()) {
            errors.add("Debe especificar el motivo de la rectificación");
        }

        return errors;
    }

    /**
     * Valida que una factura pueda ser anulada.
     */
    public List<String> validateCancellation(Invoice invoice) {
        List<String> errors = new ArrayList<>();

        if (invoice == null) {
            errors.add("La factura no existe");
            return errors;
        }

        if (!invoice.canBeCancelled()) {
            errors.add("La factura no puede ser anulada en su estado actual: " + invoice.getStatus());
        }

        return errors;
    }
}
