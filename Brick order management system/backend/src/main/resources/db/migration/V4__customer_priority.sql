ALTER TABLE customers
    ADD COLUMN priority VARCHAR(2);

UPDATE customers
SET priority = 'P4'
WHERE priority IS NULL;

ALTER TABLE customers
    ALTER COLUMN priority SET DEFAULT 'P4';

ALTER TABLE customers
    ALTER COLUMN priority SET NOT NULL;

ALTER TABLE customers
    ADD CONSTRAINT ck_customers_priority CHECK (priority IN ('P1', 'P2', 'P3', 'P4'));
