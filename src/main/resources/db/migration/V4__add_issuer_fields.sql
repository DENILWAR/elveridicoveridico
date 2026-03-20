-- V4: Add issuer contact fields and due date
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS issuer_email VARCHAR(255);
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS issuer_phone VARCHAR(20);
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS issuer_iban VARCHAR(34);
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS due_date TIMESTAMP;
