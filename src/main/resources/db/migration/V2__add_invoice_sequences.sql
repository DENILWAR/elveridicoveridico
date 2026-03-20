-- ============================================================================
-- VERIDICO - Secuencias de numeración de facturas
--
-- Garantiza numeración correlativa por serie y año.
-- Usa SELECT FOR UPDATE para seguridad en concurrencia.
-- ============================================================================

CREATE TABLE invoice_sequences (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),

    -- Identificación de la secuencia
    series VARCHAR(10) NOT NULL,
    fiscal_year INTEGER NOT NULL,

    -- Contador actual (último número emitido)
    last_number BIGINT NOT NULL DEFAULT 0,

    -- Configuración de formato
    -- Ejemplo: "{series}/{year}/{number}" -> "A/2026/00001"
    -- Ejemplo: "{series}-{year}-{number}" -> "FRA-2026-00001"
    number_format VARCHAR(100) NOT NULL DEFAULT '{series}/{year}/{number}',

    -- Dígitos del número (padding con ceros)
    -- 5 -> 00001, 4 -> 0001, etc.
    number_padding INTEGER NOT NULL DEFAULT 5,

    -- Prefijo opcional para el número dentro de la serie
    number_prefix VARCHAR(20),

    -- Auditoría
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- Una sola secuencia por serie y año
    UNIQUE(series, fiscal_year)
);

CREATE INDEX idx_invoice_sequences_series_year ON invoice_sequences(series, fiscal_year);

COMMENT ON TABLE invoice_sequences IS
'Secuencias de numeración correlativa por serie y año fiscal.
Garantiza que no haya saltos en la numeración (requisito legal RD 1619/2012).
Usar SELECT FOR UPDATE al obtener el siguiente número.';

COMMENT ON COLUMN invoice_sequences.last_number IS
'Último número emitido en esta serie/año. El siguiente será last_number + 1.';

COMMENT ON COLUMN invoice_sequences.number_format IS
'Formato configurable. Variables: {series}, {year}, {number}, {prefix}.
Ejemplo: {series}/{year}/{number} -> A/2026/00001';
