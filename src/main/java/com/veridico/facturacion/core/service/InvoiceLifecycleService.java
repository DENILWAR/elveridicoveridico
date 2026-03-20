package com.veridico.facturacion.core.service;

import com.veridico.facturacion.core.model.Invoice;
import com.veridico.facturacion.core.model.InvoiceStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Servicio de gestión del ciclo de vida de facturas.
 * Controla las transiciones de estado según la normativa.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InvoiceLifecycleService {

    /**
     * Marca una factura como firmada.
     * Transición: BORRADOR → FIRMADA
     */
    public void signInvoice(Invoice invoice) {
        log.info("Signing invoice: {}", invoice.getFullNumber());

        if (!invoice.canBeSigned()) {
            throw new IllegalStateException(
                String.format("Invoice %s cannot be signed. Current status: %s",
                    invoice.getFullNumber(), invoice.getStatus())
            );
        }

        invoice.setStatus(InvoiceStatus.FIRMADA);
        invoice.setUpdatedAt(Instant.now());

        log.info("Invoice signed successfully: {}", invoice.getFullNumber());
    }

    /**
     * Marca una factura como enviada a AEAT.
     * Transición: FIRMADA → ENVIADA
     */
    public void sendToAeat(Invoice invoice) {
        log.info("Marking invoice as sent to AEAT: {}", invoice.getFullNumber());

        if (invoice.getStatus() != InvoiceStatus.FIRMADA) {
            throw new IllegalStateException(
                String.format("Only signed invoices can be sent. Current status: %s",
                    invoice.getStatus())
            );
        }

        invoice.setStatus(InvoiceStatus.ENVIADA);
        invoice.setUpdatedAt(Instant.now());

        log.info("Invoice marked as sent: {}", invoice.getFullNumber());
    }

    /**
     * Marca una factura como rectificada.
     * Se permite desde FIRMADA o ENVIADA.
     */
    public void rectifyInvoice(Invoice original, Invoice rectificative) {
        log.info("Marking invoice as rectified: {}", original.getFullNumber());

        if (!original.canBeRectified()) {
            throw new IllegalStateException(
                String.format("Invoice %s cannot be rectified. Current status: %s",
                    original.getFullNumber(), original.getStatus())
            );
        }

        // Validar que la rectificativa tiene referencia a la original
        if (rectificative.getRectifiedInvoiceId() == null) {
            throw new IllegalArgumentException("Rectificative invoice must reference the original invoice");
        }

        original.setStatus(InvoiceStatus.RECTIFICADA);
        original.setUpdatedAt(Instant.now());

        log.info("Invoice rectified successfully: {}", original.getFullNumber());
    }

    /**
     * Marca una factura como anulada.
     * Se permite desde casi cualquier estado excepto ANULADA y BLOQUEADA.
     */
    public void cancelInvoice(Invoice invoice, String reason) {
        log.info("Cancelling invoice: {}", invoice.getFullNumber());

        if (!invoice.canBeCancelled()) {
            throw new IllegalStateException(
                String.format("Invoice %s cannot be cancelled. Current status: %s",
                    invoice.getFullNumber(), invoice.getStatus())
            );
        }

        invoice.setStatus(InvoiceStatus.ANULADA);
        invoice.setNotes(
            (invoice.getNotes() != null ? invoice.getNotes() + "\n" : "") +
            "ANULADA - " + reason
        );
        invoice.setUpdatedAt(Instant.now());

        log.info("Invoice cancelled: {}", invoice.getFullNumber());
    }

    /**
     * Bloquea una factura de forma permanente.
     * Usado para conservación legal o por orden administrativa.
     */
    public void lockInvoice(Invoice invoice) {
        log.info("Locking invoice: {}", invoice.getFullNumber());

        invoice.setStatus(InvoiceStatus.BLOQUEADA);
        invoice.setUpdatedAt(Instant.now());

        log.info("Invoice locked: {}", invoice.getFullNumber());
    }

    /**
     * Verifica si una factura está en estado final (no puede cambiar más).
     */
    public boolean isFinalState(Invoice invoice) {
        return invoice.getStatus() == InvoiceStatus.BLOQUEADA ||
               invoice.getStatus() == InvoiceStatus.ANULADA;
    }
}
