-- One row only: the current price per roti and how many rotis 1 kg of flour makes.
CREATE TABLE settings (
    id             SMALLINT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    price_per_roti NUMERIC(10, 2) NOT NULL CHECK (price_per_roti >= 0),
    rotis_per_kg   INT            NOT NULL CHECK (rotis_per_kg > 0),
    updated_at     TIMESTAMPTZ    NOT NULL DEFAULT now()
);
INSERT INTO settings (price_per_roti, rotis_per_kg) VALUES (3.00, 20);

CREATE TABLE customers (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    phone      VARCHAR(15)  NOT NULL UNIQUE,
    address    VARCHAR(300),
    notes      VARCHAR(500),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Flour the customer gave us. rotis_expected = flour_kg x rotis_per_kg, copied at that time.
CREATE TABLE intakes (
    id             BIGSERIAL PRIMARY KEY,
    customer_id    BIGINT         NOT NULL REFERENCES customers (id),
    entry_date     DATE           NOT NULL DEFAULT CURRENT_DATE,
    flour_kg       NUMERIC(10, 2) NOT NULL CHECK (flour_kg > 0),
    rotis_expected INT            NOT NULL CHECK (rotis_expected >= 0),
    notes          VARCHAR(300),
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT now()
);
CREATE INDEX intakes_customer_idx ON intakes (customer_id);
CREATE INDEX intakes_date_idx ON intakes (entry_date);

-- Rotis we handed over. This is what we charge for.
-- price_per_roti is copied at that time, so changing the price later never changes old bills.
CREATE TABLE deliveries (
    id             BIGSERIAL PRIMARY KEY,
    customer_id    BIGINT         NOT NULL REFERENCES customers (id),
    delivered_on   DATE           NOT NULL DEFAULT CURRENT_DATE,
    rotis_count    INT            NOT NULL CHECK (rotis_count > 0),
    price_per_roti NUMERIC(10, 2) NOT NULL CHECK (price_per_roti >= 0),
    amount         NUMERIC(12, 2) NOT NULL CHECK (amount >= 0),
    notes          VARCHAR(300),
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT now()
);
CREATE INDEX deliveries_customer_idx ON deliveries (customer_id);
CREATE INDEX deliveries_date_idx ON deliveries (delivered_on);

CREATE TABLE payments (
    id          BIGSERIAL PRIMARY KEY,
    customer_id BIGINT         NOT NULL REFERENCES customers (id),
    paid_on     DATE           NOT NULL DEFAULT CURRENT_DATE,
    amount      NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    mode        VARCHAR(10)    NOT NULL CHECK (mode IN ('CASH', 'UPI', 'OTHER')),
    notes       VARCHAR(300),
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT now()
);
CREATE INDEX payments_customer_idx ON payments (customer_id);
CREATE INDEX payments_date_idx ON payments (paid_on);
