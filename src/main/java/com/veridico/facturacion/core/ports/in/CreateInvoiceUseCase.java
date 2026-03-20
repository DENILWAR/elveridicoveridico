package com.veridico.facturacion.core.ports.in;

import com.veridico.facturacion.application.dto.CreateInvoiceRequest;
import com.veridico.facturacion.application.dto.InvoiceResponse;

/**
 * Caso de uso: Crear una nueva factura.
 */
public interface CreateInvoiceUseCase {
    InvoiceResponse execute(CreateInvoiceRequest request);
}
