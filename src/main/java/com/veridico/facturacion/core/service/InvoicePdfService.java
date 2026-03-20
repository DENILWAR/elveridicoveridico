package com.veridico.facturacion.core.service;

import com.veridico.facturacion.core.model.Invoice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.xhtmlrenderer.pdf.ITextRenderer;

import java.io.ByteArrayOutputStream;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

/**
 * Servicio de generacion de facturas en PDF.
 * Usa Thymeleaf para renderizar HTML y Flying Saucer para convertir a PDF.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InvoicePdfService {

    private final TemplateEngine templateEngine;

    @Value("${veridico.software.name}")
    private String softwareName;

    @Value("${veridico.software.version}")
    private String softwareVersion;

    @Value("${veridico.software.developer-nif}")
    private String developerNif;

    /**
     * Genera un PDF de la factura.
     */
    public byte[] generatePdf(Invoice invoice) {
        return generatePdf(invoice, Map.of());
    }

    /**
     * Genera un PDF de la factura con variables extra para el template.
     *
     * @param invoice Factura a renderizar
     * @param extras  Variables adicionales (issuerSubtitle, legalNotes, etc.)
     * @return bytes del PDF generado
     */
    public byte[] generatePdf(Invoice invoice, Map<String, Object> extras) {
        log.info("Generating PDF for invoice: {}", invoice.getFullNumber());

        Context context = new Context();
        context.setVariable("invoice", invoice);
        context.setVariable("softwareName", softwareName);
        context.setVariable("softwareVersion", softwareVersion);
        context.setVariable("developerNif", developerNif);
        context.setVariable("generatedAt",
                ZonedDateTime.now(ZoneId.of("Europe/Madrid")));

        // Variables extras del template
        extras.forEach(context::setVariable);

        String html = templateEngine.process("invoice", context);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ITextRenderer renderer = new ITextRenderer();
            renderer.setDocumentFromString(html);
            renderer.layout();
            renderer.createPDF(baos);

            byte[] pdf = baos.toByteArray();
            log.info("PDF generated for {}: {} bytes", invoice.getFullNumber(), pdf.length);
            return pdf;
        } catch (Exception e) {
            log.error("Error generating PDF for invoice {}: {}", invoice.getFullNumber(), e.getMessage());
            throw new RuntimeException("Error generating invoice PDF", e);
        }
    }
}
