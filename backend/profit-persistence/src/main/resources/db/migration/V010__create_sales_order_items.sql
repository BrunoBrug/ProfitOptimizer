CREATE TABLE sales_order_items (
    id                 BIGSERIAL,
    order_date         DATE NOT NULL,
    org_id             BIGINT NOT NULL,
    variant_id         BIGINT NOT NULL REFERENCES product_variants(id),
    qty                INT NOT NULL DEFAULT 1,
    unit_price         NUMERIC(14,2) NOT NULL,
    unit_cost_snapshot NUMERIC(14,2),
    discount           NUMERIC(14,2) NOT NULL DEFAULT 0,
    gateway_fee        NUMERIC(14,2) NOT NULL DEFAULT 0,
    tax_paid           NUMERIC(14,2) NOT NULL DEFAULT 0,
    PRIMARY KEY (order_date, id)
);
SELECT create_hypertable('sales_order_items', 'order_date');
ALTER TABLE sales_order_items ENABLE ROW LEVEL SECURITY;
CREATE POLICY sales_items_tenant ON sales_order_items
    USING (org_id = NULLIF(current_setting('app.current_org_id', TRUE), '')::BIGINT);
