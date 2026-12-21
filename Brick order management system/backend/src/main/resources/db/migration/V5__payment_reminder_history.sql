CREATE TABLE payment_reminder_history (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL REFERENCES customers(id),
    invoice_id BIGINT NOT NULL REFERENCES invoices(id),
    channel VARCHAR(10) NOT NULL CHECK (channel IN ('WHATSAPP', 'SMS')),
    status VARCHAR(20) NOT NULL,
    provider_reference VARCHAR(255),
    provider_response TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_payment_reminder_history_customer ON payment_reminder_history(customer_id, created_at DESC);
