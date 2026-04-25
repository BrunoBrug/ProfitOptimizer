CREATE TABLE profit_ledger (
    day        DATE NOT NULL,
    org_id     BIGINT NOT NULL,
    variant_id BIGINT NOT NULL REFERENCES product_variants(id),
    revenue    NUMERIC(14,2) NOT NULL DEFAULT 0,
    units_sold INT NOT NULL DEFAULT 0,
    cmv        NUMERIC(14,2) NOT NULL DEFAULT 0,
    fees       NUMERIC(14,2) NOT NULL DEFAULT 0,
    taxes      NUMERIC(14,2) NOT NULL DEFAULT 0,
    ad_spend   NUMERIC(14,2) NOT NULL DEFAULT 0,
    net_profit NUMERIC(14,2) NOT NULL DEFAULT 0,
    margin_pct NUMERIC(7,4) NOT NULL DEFAULT 0,
    PRIMARY KEY (day, variant_id)
);
SELECT create_hypertable('profit_ledger', 'day');
ALTER TABLE profit_ledger ENABLE ROW LEVEL SECURITY;
CREATE POLICY profit_ledger_tenant ON profit_ledger
    USING (org_id = NULLIF(current_setting('app.current_org_id', TRUE), '')::BIGINT);
