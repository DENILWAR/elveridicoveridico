package com.veridico.facturacion.core.ports.in;

import java.util.UUID;

/**
 * Caso de uso: Firmar una factura.
 */
public interface SignInvoiceUseCase {
    void execute(UUID invoiceId);
}
