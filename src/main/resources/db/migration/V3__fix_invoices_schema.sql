-- V3: Fix invoices table to match JPA entity mappings
-- Adds missing columns and fixes mismatches

-- Rename timestamp_value to timestamp_instant
ALTER TABLE invoices RENAME COLUMN timestamp_value TO timestamp_instant;

-- Add missing timestamp columns
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS timestamp_content_hash VARCHAR(64);
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS hash_algorithm VARCHAR(20);

-- Add missing software fingerprint columns
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS software_installation_id VARCHAR(100);
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS developer_name VARCHAR(255);
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS binary_hash VARCHAR(64);

-- Relax NOT NULL on created_by (optional field)
ALTER TABLE invoices ALTER COLUMN created_by DROP NOT NULL;

-- Relax NOT NULL on software fields (set after creation)
ALTER TABLE invoices ALTER COLUMN software_name DROP NOT NULL;
ALTER TABLE invoices ALTER COLUMN software_version DROP NOT NULL;
ALTER TABLE invoices ALTER COLUMN software_developer_nif DROP NOT NULL;
ALTER TABLE invoices ALTER COLUMN software_id DROP NOT NULL;

-- Fix audit_events metadata column: JSONB to TEXT for simpler String mapping
ALTER TABLE audit_events ALTER COLUMN metadata TYPE TEXT;

-- Relax NOT NULL constraints on audit_events for optional fields
ALTER TABLE audit_events ALTER COLUMN user_id DROP NOT NULL;
ALTER TABLE audit_events ALTER COLUMN description DROP NOT NULL;
ALTER TABLE audit_events ALTER COLUMN event_hash DROP NOT NULL;
