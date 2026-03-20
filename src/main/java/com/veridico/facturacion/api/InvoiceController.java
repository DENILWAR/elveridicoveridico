package com.veridico.facturacion.api;

import com.veridico.facturacion.application.dto.CreateInvoiceRequest;
import com.veridico.facturacion.application.dto.InvoiceResponse;
import com.veridico.facturacion.core.model.Invoice;
import com.veridico.facturacion.core.ports.in.CreateInvoiceUseCase;
import com.veridico.facturacion.core.ports.in.SignInvoiceUseCase;
import com.veridico.facturacion.core.ports.out.InvoicePdfStorage;
import com.veridico.facturacion.core.ports.out.InvoiceRepository;
import com.veridico.facturacion.core.service.InvoicePdfService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * Controlador REST para gestion de facturas.
 *
 * Endpoints:
 * - POST   /invoices           - Crear factura
 * - GET    /invoices           - Listar facturas
 * - GET    /invoices/{id}      - Obtener factura
 * - GET    /invoices/{id}/pdf  - Descargar PDF
 * - POST   /invoices/{id}/sign - Firmar factura
 */
@RestController
@RequestMapping("/invoices")
@RequiredArgsConstructor
@Slf4j
public class InvoiceController {

    private final CreateInvoiceUseCase createInvoiceUseCase;
    private final SignInvoiceUseCase signInvoiceUseCase;
    private final InvoiceRepository invoiceRepository;
    private final InvoicePdfService invoicePdfService;
    private final InvoicePdfStorage invoicePdfStorage;

    /**
     * Crea una nueva factura.
     */
    @PostMapping
    public ResponseEntity<InvoiceResponse> createInvoice(
            @Valid @RequestBody CreateInvoiceRequest request
    ) {
        log.info("REST: Creating invoice {}/{}", request.getSeries(), request.getNumber());
        InvoiceResponse response = createInvoiceUseCase.execute(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Lista todas las facturas.
     */
    @GetMapping
    public ResponseEntity<List<Invoice>> listInvoices(
            @RequestParam(required = false) String series
    ) {
        List<Invoice> invoices;
        if (series != null && !series.isBlank()) {
            invoices = invoiceRepository.findAll().stream()
                    .filter(i -> series.equalsIgnoreCase(i.getSeries()))
                    .toList();
        } else {
            invoices = invoiceRepository.findAll();
        }
        return ResponseEntity.ok(invoices);
    }

    /**
     * Obtiene una factura por ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Invoice> getInvoice(@PathVariable UUID id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Factura no encontrada: " + id));
        return ResponseEntity.ok(invoice);
    }

    /**
     * Descarga la factura en formato PDF.
     * Parametros opcionales:
     *   subtitle - subtitulo del emisor (ej: "Profesional Autonomo")
     */
    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadPdf(
            @PathVariable UUID id,
            @RequestParam(required = false) String subtitle
    ) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Factura no encontrada: " + id));

        byte[] pdf;

        if (invoice.getPdfPath() != null) {
            // Caso normal: devolver el PDF ya almacenado
            log.info("Serving stored PDF for invoice {} from '{}'", id, invoice.getPdfPath());
            pdf = invoicePdfStorage.loadPdf(invoice.getPdfPath());
        } else {
            // Fallback: generar al vuelo (facturas antiguas o fallo previo de almacenamiento)
            log.warn("No stored PDF for invoice {}, generating on-the-fly", id);
            java.util.Map<String, Object> extras = new java.util.HashMap<>();
            if (subtitle != null && !subtitle.isBlank()) {
                extras.put("issuerSubtitle", subtitle);
            }
            java.util.List<String> legalNotes = new java.util.ArrayList<>();
            boolean hasIrpf = invoice.getTaxes().stream().anyMatch(t -> t.isWithheld());
            if (hasIrpf) {
                legalNotes.add("Retencion IRPF aplicada conforme al articulo 101 de la Ley del IRPF.");
                legalNotes.add("El cliente debera ingresar la retencion practicada a la Agencia Tributaria mediante el modelo 111.");
            }
            if (!legalNotes.isEmpty()) {
                extras.put("legalNotes", legalNotes);
            }
            pdf = invoicePdfService.generatePdf(invoice, extras);
        }

        String filename = invoice.getFullNumber().replaceAll("[/\\\\]", "-") + ".pdf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdf.length)
                .body(pdf);
    }

    /**
     * Firma una factura existente.
     */
    @PostMapping("/{id}/sign")
    public ResponseEntity<Void> signInvoice(@PathVariable UUID id) {
        log.info("REST: Signing invoice {}", id);
        signInvoiceUseCase.execute(id);
        return ResponseEntity.ok().build();
    }

    /**
     * Health check endpoint.
     */
    @GetMapping("/health")
    public ResponseEntity<HealthResponse> health() {
        return ResponseEntity.ok(new HealthResponse("OK", "Veridico Facturacion API v1.0"));
    }

    record HealthResponse(String status, String service) {}
}
