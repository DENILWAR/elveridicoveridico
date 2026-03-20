package com.veridico.facturacion.application.usecase;

import com.veridico.facturacion.application.dto.*;
import com.veridico.facturacion.core.model.*;
import com.veridico.facturacion.core.ports.in.CreateInvoiceUseCase;
import com.veridico.facturacion.core.ports.out.InvoicePdfStorage;
import com.veridico.facturacion.core.ports.out.InvoiceRepository;
import com.veridico.facturacion.core.ports.out.QrGenerator;
import com.veridico.facturacion.core.service.AuditTrailService;
import com.veridico.facturacion.core.service.InvoiceCreationService;
import com.veridico.facturacion.core.service.InvoicePdfService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Base64;
import java.util.stream.Collectors;

/**
 * Caso de uso: Crear una nueva factura.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CreateInvoiceService implements CreateInvoiceUseCase {

    private final InvoiceCreationService invoiceCreationService;
    private final InvoiceRepository invoiceRepository;
    private final AuditTrailService auditTrailService;
    private final QrGenerator qrGenerator;
    private final InvoicePdfService invoicePdfService;
    private final InvoicePdfStorage invoicePdfStorage;

    @Override
    @Transactional
    public InvoiceResponse execute(CreateInvoiceRequest request) {
        log.info("Creating invoice: {}/{}", request.getSeries(), request.getNumber());

        // 1. Convertir DTO a modelo de dominio
        Invoice invoice = mapToInvoice(request);

        // 2. Crear factura (validar, calcular totales, etc.)
        invoice = invoiceCreationService.createInvoice(invoice);

        // 3. Guardar en repositorio
        invoice = invoiceRepository.save(invoice);

        // 4. Generar PDF y persistirlo en almacenamiento
        try {
            byte[] pdf = invoicePdfService.generatePdf(invoice);
            String pdfPath = invoicePdfStorage.savePdf(pdf, invoice.getId());
            invoice.setPdfPath(pdfPath);
            invoice = invoiceRepository.save(invoice);
            log.info("PDF stored at '{}' for invoice {}", pdfPath, invoice.getFullNumber());
        } catch (Exception e) {
            // El fallo de almacenamiento PDF no debe revertir la creación de la factura
            log.warn("PDF could not be stored for invoice {}: {}", invoice.getFullNumber(), e.getMessage());
        }

        // 5. Registrar evento de auditoría
        auditTrailService.recordInvoiceCreation(
                invoice.getId(),
                invoice.getFullNumber(),
                invoice.getCreatedBy()
        );

        log.info("Invoice created successfully: {}", invoice.getFullNumber());

        // 5. Convertir a DTO de respuesta
        return mapToResponse(invoice);
    }

    private Invoice mapToInvoice(CreateInvoiceRequest request) {
        // Mapear líneas
        var lines = request.getLines().stream()
                .map(dto -> InvoiceLine.builder()
                        .lineNumber(dto.getLineNumber())
                        .description(dto.getDescription())
                        .quantity(dto.getQuantity())
                        .unit(dto.getUnit())
                        .unitPrice(dto.getUnitPrice())
                        .discountRate(dto.getDiscountRate() != null ? dto.getDiscountRate() : BigDecimal.ZERO)
                        .productCode(dto.getProductCode())
                        .build())
                .collect(Collectors.toList());

        // Mapear impuestos
        var taxes = request.getTaxes().stream()
                .map(dto -> TaxLine.builder()
                        .taxType(dto.getTaxType())
                        .description(dto.getDescription())
                        .taxableBase(dto.getTaxableBase())
                        .taxRate(dto.getTaxRate())
                        .isWithheld(dto.isWithheld())
                        .build())
                .collect(Collectors.toList());

        return Invoice.builder()
                .series(request.getSeries())
                .number(request.getNumber())
                .issueDate(request.getIssueDate())
                .operationDate(request.getOperationDate())
                .issuerNif(request.getIssuerNif())
                .issuerName(request.getIssuerName())
                .issuerAddress(request.getIssuerAddress())
                .issuerEmail(request.getIssuerEmail())
                .issuerPhone(request.getIssuerPhone())
                .issuerIban(request.getIssuerIban())
                .dueDate(request.getDueDate())
                .customerNif(request.getCustomerNif())
                .customerName(request.getCustomerName())
                .customerAddress(request.getCustomerAddress())
                .customerEmail(request.getCustomerEmail())
                .lines(lines)
                .taxes(taxes)
                .description(request.getDescription())
                .notes(request.getNotes())
                .paymentMethod(request.getPaymentMethod())
                .invoiceType(request.getInvoiceType())
                .rectifiedInvoiceNumber(request.getRectifiedInvoiceNumber())
                .rectificationReason(request.getRectificationReason())
                .build();
    }

    private InvoiceResponse mapToResponse(Invoice invoice) {
        // Mapear líneas
        var lines = invoice.getLines().stream()
                .map(line -> InvoiceLineDTO.builder()
                        .lineNumber(line.getLineNumber())
                        .description(line.getDescription())
                        .quantity(line.getQuantity())
                        .unit(line.getUnit())
                        .unitPrice(line.getUnitPrice())
                        .discountRate(line.getDiscountRate())
                        .productCode(line.getProductCode())
                        .build())
                .collect(Collectors.toList());

        // Mapear impuestos
        var taxes = invoice.getTaxes().stream()
                .map(tax -> TaxLineDTO.builder()
                        .taxType(tax.getTaxType())
                        .description(tax.getDescription())
                        .taxableBase(tax.getTaxableBase())
                        .taxRate(tax.getTaxRate())
                        .isWithheld(tax.isWithheld())
                        .build())
                .collect(Collectors.toList());

        return InvoiceResponse.builder()
                .id(invoice.getId())
                .fullNumber(invoice.getFullNumber())
                .series(invoice.getSeries())
                .number(invoice.getNumber())
                .issueDate(invoice.getIssueDate())
                .status(invoice.getStatus())
                .issuerNif(invoice.getIssuerNif())
                .issuerName(invoice.getIssuerName())
                .customerNif(invoice.getCustomerNif())
                .customerName(invoice.getCustomerName())
                .lines(lines)
                .taxes(taxes)
                .taxableBase(invoice.getTaxableBase())
                .totalTax(invoice.getTotalTax())
                .totalAmount(invoice.getTotalAmount())
                .description(invoice.getDescription())
                .invoiceType(invoice.getInvoiceType())
                .digitalSignature(invoice.getDigitalSignature())
                .createdAt(invoice.getCreatedAt())
                .updatedAt(invoice.getUpdatedAt())
                .build();
    }
}
