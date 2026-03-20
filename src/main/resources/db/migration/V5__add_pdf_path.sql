-- V5: Añade columna pdf_path a la tabla invoices
-- Permite persistir la ruta al PDF generado en el momento de crear la factura
-- La columna es nullable para mantener compatibilidad con facturas ya existentes

ALTER TABLE invoices
    ADD COLUMN IF NOT EXISTS pdf_path VARCHAR(500);

COMMENT ON COLUMN invoices.pdf_path IS
    'Ruta relativa al PDF almacenado (ej: 2026/03/invoice-uuid.pdf). NULL si aún no se ha generado.';
