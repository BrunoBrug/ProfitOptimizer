CREATE TABLE stores (
    id                BIGSERIAL PRIMARY KEY,
    org_id            BIGINT NOT NULL REFERENCES organizations(id),
    integration_id    BIGINT REFERENCES integrations(id),
    external_store_id VARCHAR(255),
    domain            VARCHAR(255),
    currency          VARCHAR(10) NOT NULL DEFAULT 'BRL',
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TABLE products (
    id                  BIGSERIAL PRIMARY KEY,
    store_id            BIGINT NOT NULL REFERENCES stores(id),
    external_product_id VARCHAR(255),
    title               VARCHAR(500) NOT NULL,
    category            VARCHAR(255),
    status              VARCHAR(30) NOT NULL DEFAULT 'active',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TABLE product_variants (
    id                  BIGSERIAL PRIMARY KEY,
    product_id          BIGINT NOT NULL REFERENCES products(id),
    sku                 VARCHAR(255) NOT NULL,
    gtin                VARCHAR(50),
    external_variant_id VARCHAR(255),
    price               NUMERIC(14,2) NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
ALTER TABLE stores ENABLE ROW LEVEL SECURITY;
ALTER TABLE products ENABLE ROW LEVEL SECURITY;
ALTER TABLE product_variants ENABLE ROW LEVEL SECURITY;
CREATE POLICY stores_tenant ON stores
    USING (org_id = NULLIF(current_setting('app.current_org_id', TRUE), '')::BIGINT);
CREATE POLICY products_tenant ON products
    USING (store_id IN (
        SELECT id FROM stores WHERE org_id = NULLIF(current_setting('app.current_org_id', TRUE), '')::BIGINT));
CREATE POLICY variants_tenant ON product_variants
    USING (product_id IN (
        SELECT p.id FROM products p JOIN stores s ON p.store_id = s.id
        WHERE s.org_id = NULLIF(current_setting('app.current_org_id', TRUE), '')::BIGINT));
