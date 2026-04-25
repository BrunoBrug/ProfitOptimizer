CREATE TABLE product_costs (
    id             BIGSERIAL PRIMARY KEY,
    variant_id     BIGINT NOT NULL REFERENCES product_variants(id),
    effective_from DATE NOT NULL,
    cost_unit      NUMERIC(14,2) NOT NULL,
    source         VARCHAR(30) NOT NULL DEFAULT 'shopify'
);
CREATE TABLE product_fees (
    id               BIGSERIAL PRIMARY KEY,
    org_id           BIGINT NOT NULL REFERENCES organizations(id),
    gateway_fee_pct  NUMERIC(5,4) NOT NULL DEFAULT 0.0300,
    platform_fee_pct NUMERIC(5,4) NOT NULL DEFAULT 0.0200,
    effective_from   DATE NOT NULL
);
CREATE TABLE tax_rules (
    id             BIGSERIAL PRIMARY KEY,
    org_id         BIGINT NOT NULL REFERENCES organizations(id),
    regime         VARCHAR(50) NOT NULL DEFAULT 'simples_nacional',
    aliquota_pct   NUMERIC(5,4) NOT NULL DEFAULT 0.0800,
    effective_from DATE NOT NULL
);

ALTER TABLE product_fees ENABLE ROW LEVEL SECURITY;
CREATE POLICY fees_tenant ON product_fees
    USING (org_id = NULLIF(current_setting('app.current_org_id', TRUE), '')::BIGINT);

ALTER TABLE tax_rules ENABLE ROW LEVEL SECURITY;
CREATE POLICY tax_rules_tenant ON tax_rules
    USING (org_id = NULLIF(current_setting('app.current_org_id', TRUE), '')::BIGINT);

ALTER TABLE product_costs ENABLE ROW LEVEL SECURITY;
CREATE POLICY costs_tenant ON product_costs
    USING (variant_id IN (
        SELECT pv.id FROM product_variants pv
        JOIN products p ON pv.product_id = p.id
        JOIN stores s ON p.store_id = s.id
        WHERE s.org_id = NULLIF(current_setting('app.current_org_id', TRUE), '')::BIGINT));
