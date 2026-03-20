package com.veridico.facturacion.application.usecase;

import com.veridico.facturacion.core.model.BillingRecord;
import com.veridico.facturacion.core.model.BillingRecordType;
import com.veridico.facturacion.core.model.Invoice;
import com.veridico.facturacion.core.ports.in.SignInvoiceUseCase;
import com.veridico.facturacion.core.ports.out.BillingRecordRepository;
import com.veridico.facturacion.core.ports.out.InvoiceRepository;
import com.veridico.facturacion.core.ports.out.ImmutableStorage;
import com.veridico.facturacion.core.service.AuditTrailService;
import com.veridico.facturacion.core.service.BillingRecordService;
import com.veridico.facturacion.core.service.InvoiceLifecycleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Caso de uso: Firmar una factura.
 *
 * Este es el paso crítico que:
 * 1. Cambia el estado de la factura a FIRMADA
 * 2. Crea el registro de facturación inmutable
 * 3. Encadena el registro con hash
 * 4. Almacena el registro de forma inmutable
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SignInvoiceService implements SignInvoiceUseCase {

    private final InvoiceRepository invoiceRepository;
    private final BillingRecordRepository billingRecordRepository;
    private final InvoiceLifecycleService invoiceLifecycleService;
    private final BillingRecordService billingRecordService;
    private final AuditTrailService auditTrailService;
    private final ImmutableStorage immutableStorage;

    @Override
    @Transactional
    public void execute(UUID invoiceId) {
        log.info("Signing invoice: {}", invoiceId);

        // 1. Cargar factura
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found: " + invoiceId));

        // 2. Verificar que puede firmarse
        if (!invoice.canBeSigned()) {
            throw new IllegalStateException(
                String.format("Invoice %s cannot be signed. Current status: %s",
                    invoice.getFullNumber(), invoice.getStatus())
            );
        }

        // 3. Crear registro de facturación inmutable (tipo ALTA)
        BillingRecord billingRecord = billingRecordService.createBillingRecord(
                invoice,
                BillingRecordType.ALTA
        );

        // 4. Guardar registro inmutable en BD
        billingRecord = billingRecordRepository.save(billingRecord);
        log.info("Billing record created: {} (chain seq: {})",
                billingRecord.getInvoiceNumber(),
                billingRecord.getChainInfo().getSequenceNumber());

        // 5. Almacenar en storage WORM
        try {
            String storagePath = immutableStorage.store(billingRecord);
            log.info("Billing record stored immutably at: {}", storagePath);
        } catch (Exception e) {
            log.error("Failed to store billing record immutably: {}", e.getMessage());
            // Continuamos aunque falle el storage inmutable
        }

        // 6. Actualizar factura (firma y estado)
        invoice.setDigitalSignature(billingRecord.getDigitalSignature());
        invoice.setTimestamp(billingRecord.getTimestamp());
        invoiceLifecycleService.signInvoice(invoice);

        invoiceRepository.save(invoice);

        // 7. Registrar auditoría
        auditTrailService.recordInvoiceSigning(invoice.getId(), invoice.getFullNumber());

        log.info("Invoice signed successfully: {}", invoice.getFullNumber());
    }
}
