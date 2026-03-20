-- ============================================================================
-- VERIDICO - Sistema de Facturación Homologado
-- Esquema de Base de Datos PostgreSQL
--
-- Cumple con: RD 1007/2023, Orden HAC/1177/2024
-- Fecha: 2026-01-06
-- ============================================================================

-- Extensión para UUID
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ============================================================================
-- TABLA: invoices
-- Facturas emitidas
-- ============================================================================
CREATE TABLE invoices (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),

    -- Identificación
    series VARCHAR(10) NOT NULL,
    number VARCHAR(50) NOT NULL,
    full_number VARCHAR(100) NOT NULL UNIQUE,

    -- Fechas
    issue_date TIMESTAMP NOT NULL,
    operation_date TIMESTAMP,

    -- Estado
    status VARCHAR(20) NOT NULL CHECK (status IN (
        'BORRADOR', 'FIRMADA', 'ENVIADA', 'RECTIFICADA', 'ANULADA', 'BLOQUEADA'
    )),

    -- Emisor
    issuer_nif VARCHAR(20) NOT NULL,
    issuer_name VARCHAR(255) NOT NULL,
    issuer_address TEXT,

    -- Cliente
    customer_nif VARCHAR(20) NOT NULL,
    customer_name VARCHAR(255) NOT NULL,
    customer_address TEXT,
    customer_email VARCHAR(255),

    -- Importes
    taxable_base NUMERIC(15,2) NOT NULL,
    total_tax NUMERIC(15,2) NOT NULL,
    total_amount NUMERIC(15,2) NOT NULL CHECK (total_amount > 0),

    -- Información adicional
    description TEXT,
    notes TEXT,
    payment_method VARCHAR(50),
    invoice_type VARCHAR(50) NOT NULL DEFAULT 'ORDINARIA',

    -- Rectificación (si aplica)
    rectified_invoice_id UUID REFERENCES invoices(id),
    rectified_invoice_number VARCHAR(100),
    rectification_reason TEXT,

    -- Firma y seguridad
    digital_signature TEXT,

    -- Timestamp
    timestamp_value TIMESTAMP,
    timestamp_authority VARCHAR(255),
    timestamp_token BYTEA,

    -- Software
    software_name VARCHAR(255) NOT NULL,
    software_version VARCHAR(50) NOT NULL,
    software_developer_nif VARCHAR(20) NOT NULL,
    software_id VARCHAR(100) NOT NULL,

    -- Auditoría
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100) NOT NULL,

    CONSTRAINT check_dates CHECK (operation_date IS NULL OR operation_date <= issue_date)
);

CREATE INDEX idx_invoices_full_number ON invoices(full_number);
CREATE INDEX idx_invoices_series ON invoices(series);
CREATE INDEX idx_invoices_status ON invoices(status);
CREATE INDEX idx_invoices_issuer_nif ON invoices(issuer_nif);
CREATE INDEX idx_invoices_customer_nif ON invoices(customer_nif);
CREATE INDEX idx_invoices_issue_date ON invoices(issue_date);

-- ============================================================================
-- TABLA: invoice_lines
-- Líneas de detalle de facturas
-- ============================================================================
CREATE TABLE invoice_lines (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,

    line_number INTEGER NOT NULL,
    description TEXT NOT NULL,

    quantity NUMERIC(15,4) NOT NULL CHECK (quantity > 0),
    unit VARCHAR(50),
    unit_price NUMERIC(15,4) NOT NULL CHECK (unit_price >= 0),

    discount_rate NUMERIC(5,2),
    discount_amount NUMERIC(15,2),
    net_amount NUMERIC(15,2) NOT NULL CHECK (net_amount >= 0),

    tax_rate NUMERIC(5,2),
    product_code VARCHAR(100),

    UNIQUE(invoice_id, line_number)
);

CREATE INDEX idx_invoice_lines_invoice_id ON invoice_lines(invoice_id);

-- ============================================================================
-- TABLA: tax_lines
-- Líneas de impuestos aplicados
-- ============================================================================
CREATE TABLE tax_lines (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,

    tax_type VARCHAR(50) NOT NULL,
    description VARCHAR(255),

    taxable_base NUMERIC(15,2) NOT NULL,
    tax_rate NUMERIC(5,2) NOT NULL,
    tax_amount NUMERIC(15,2) NOT NULL,

    is_withheld BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_tax_lines_invoice_id ON tax_lines(invoice_id);

-- ============================================================================
-- TABLA: billing_records
-- Registros de facturación INMUTABLES
-- CRÍTICO: Esta tabla implementa el registro legal obligatorio
-- ============================================================================
CREATE TABLE billing_records (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),

    -- Tipo de registro
    record_type VARCHAR(20) NOT NULL CHECK (record_type IN (
        'ALTA', 'RECTIFICACION', 'ANULACION'
    )),

    -- Factura asociada
    invoice_id UUID NOT NULL REFERENCES invoices(id),
    invoice_number VARCHAR(100) NOT NULL,

    -- Timestamp del registro
    record_timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- Partes
    issuer_nif VARCHAR(20) NOT NULL,
    recipient_nif VARCHAR(20) NOT NULL,

    -- Datos fiscales
    operation_description TEXT,
    taxable_base NUMERIC(15,2) NOT NULL,
    vat_amount NUMERIC(15,2) NOT NULL,
    total_amount NUMERIC(15,2) NOT NULL,

    invoice_type VARCHAR(50) NOT NULL,
    rectified_invoice_number VARCHAR(100),

    -- Encadenamiento (blockchain-like)
    chain_current_hash VARCHAR(64) NOT NULL,
    chain_previous_hash VARCHAR(64) NOT NULL,
    chain_sequence_number BIGINT NOT NULL UNIQUE,
    chain_hash_algorithm VARCHAR(20) NOT NULL DEFAULT 'SHA-256',

    -- Firma digital
    digital_signature TEXT NOT NULL,

    -- Timestamp
    timestamp_value TIMESTAMP,
    timestamp_authority VARCHAR(255),
    timestamp_token BYTEA,

    -- Software
    software_name VARCHAR(255) NOT NULL,
    software_version VARCHAR(50) NOT NULL,
    software_developer_nif VARCHAR(20) NOT NULL,
    software_id VARCHAR(100) NOT NULL,

    -- QR
    qr_payload TEXT,

    -- AEAT (si modo Verifactu)
    aeat_submission_hash VARCHAR(64),
    aeat_submission_date TIMESTAMP,
    aeat_response_code VARCHAR(50),

    -- Retención legal
    retention_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    retention_until TIMESTAMP NOT NULL,
    locked BOOLEAN NOT NULL DEFAULT FALSE,

    -- Auditoría
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX idx_billing_records_chain_seq ON billing_records(chain_sequence_number);
CREATE INDEX idx_billing_records_invoice_id ON billing_records(invoice_id);
CREATE INDEX idx_billing_records_issuer_nif ON billing_records(issuer_nif);
CREATE INDEX idx_billing_records_record_type ON billing_records(record_type);
CREATE INDEX idx_billing_records_retention_status ON billing_records(retention_status);
CREATE INDEX idx_billing_records_aeat_submission ON billing_records(aeat_submission_date)
    WHERE aeat_submission_date IS NULL;

-- ============================================================================
-- TABLA: audit_events
-- Eventos de auditoría INMUTABLES
-- ============================================================================
CREATE TABLE audit_events (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),

    event_type VARCHAR(20) NOT NULL CHECK (event_type IN (
        'CREATE', 'SIGN', 'SEND', 'RECTIFY', 'CANCEL', 'EXPORT', 'ACCESS', 'LOCK'
    )),

    entity_id UUID NOT NULL,
    entity_type VARCHAR(50) NOT NULL,

    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    user_id VARCHAR(100) NOT NULL,
    user_name VARCHAR(255),
    ip_address VARCHAR(45),
    user_agent TEXT,

    description TEXT NOT NULL,
    metadata JSONB,

    result VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    error_message TEXT,

    event_hash VARCHAR(64) NOT NULL,

    exported BOOLEAN NOT NULL DEFAULT FALSE,
    exported_at TIMESTAMP
);

CREATE INDEX idx_audit_events_entity ON audit_events(entity_id, entity_type);
CREATE INDEX idx_audit_events_timestamp ON audit_events(timestamp);
CREATE INDEX idx_audit_events_user_id ON audit_events(user_id);
CREATE INDEX idx_audit_events_event_type ON audit_events(event_type);
CREATE INDEX idx_audit_events_exported ON audit_events(exported) WHERE NOT exported;

-- ============================================================================
-- TABLA: retention_policies
-- Políticas de conservación legal
-- ============================================================================
CREATE TABLE retention_policies (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),

    billing_record_id UUID NOT NULL UNIQUE REFERENCES billing_records(id),

    retention_start_date TIMESTAMP NOT NULL,
    retention_period_years INTEGER NOT NULL DEFAULT 4,
    retention_end_date TIMESTAMP NOT NULL,

    legal_basis TEXT NOT NULL DEFAULT 'LGT Art. 29.2.j - RD 1007/2023',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

    locked BOOLEAN NOT NULL DEFAULT FALSE,
    locked_at TIMESTAMP,

    notes TEXT,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_retention_policies_billing_record ON retention_policies(billing_record_id);
CREATE INDEX idx_retention_policies_end_date ON retention_policies(retention_end_date);
CREATE INDEX idx_retention_policies_status ON retention_policies(status);

-- ============================================================================
-- VISTAS para consultas comunes
-- ============================================================================

-- Vista de facturas con totales calculados
CREATE VIEW v_invoices_summary AS
SELECT
    i.id,
    i.full_number,
    i.issue_date,
    i.status,
    i.issuer_nif,
    i.issuer_name,
    i.customer_nif,
    i.customer_name,
    i.total_amount,
    COUNT(il.id) as line_count,
    br.chain_current_hash,
    br.locked as is_locked
FROM invoices i
LEFT JOIN invoice_lines il ON i.id = il.invoice_id
LEFT JOIN billing_records br ON i.id = br.invoice_id
GROUP BY i.id, br.chain_current_hash, br.locked;

-- Vista de integridad de la cadena
CREATE VIEW v_chain_integrity AS
SELECT
    chain_sequence_number,
    invoice_number,
    chain_current_hash,
    chain_previous_hash,
    record_timestamp,
    locked
FROM billing_records
ORDER BY chain_sequence_number;

-- ============================================================================
-- FUNCIONES para garantizar inmutabilidad
-- ============================================================================

-- Prevenir UPDATE en billing_records (solo INSERT permitido)
CREATE OR REPLACE FUNCTION prevent_billing_record_update()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Los registros de facturación son INMUTABLES y no pueden ser modificados';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trigger_prevent_billing_record_update
    BEFORE UPDATE ON billing_records
    FOR EACH ROW
    EXECUTE FUNCTION prevent_billing_record_update();

-- Prevenir DELETE en billing_records
CREATE OR REPLACE FUNCTION prevent_billing_record_delete()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Los registros de facturación son INMUTABLES y no pueden ser eliminados';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trigger_prevent_billing_record_delete
    BEFORE DELETE ON billing_records
    FOR EACH ROW
    EXECUTE FUNCTION prevent_billing_record_delete();

-- Prevenir UPDATE/DELETE en audit_events
CREATE TRIGGER trigger_prevent_audit_event_update
    BEFORE UPDATE ON audit_events
    FOR EACH ROW
    EXECUTE FUNCTION prevent_billing_record_update();

CREATE TRIGGER trigger_prevent_audit_event_delete
    BEFORE DELETE ON audit_events
    FOR EACH ROW
    EXECUTE FUNCTION prevent_billing_record_delete();

-- ============================================================================
-- COMENTARIOS en tablas (documentación)
-- ============================================================================

COMMENT ON TABLE billing_records IS
'Registros de facturación INMUTABLES según RD 1007/2023 y Orden HAC/1177/2024.
Cada registro forma parte de una cadena hash que garantiza inalterabilidad.
CRÍTICO: No modificar ni eliminar registros una vez creados.';

COMMENT ON COLUMN billing_records.chain_current_hash IS
'Hash SHA-256 del registro actual. Parte del encadenamiento inmutable.';

COMMENT ON COLUMN billing_records.chain_previous_hash IS
'Hash del registro N-1. Enlaza con el registro anterior en la cadena.';

COMMENT ON TABLE audit_events IS
'Eventos de auditoría inmutables. Registra todas las acciones sobre facturas.';
