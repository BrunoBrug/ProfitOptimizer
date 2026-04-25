CREATE TABLE ads_accounts (
    id             BIGSERIAL PRIMARY KEY,
    integration_id BIGINT REFERENCES integrations(id),
    customer_id    VARCHAR(50) NOT NULL
);
CREATE TABLE ads_campaigns (
    id             BIGSERIAL PRIMARY KEY,
    ads_account_id BIGINT NOT NULL REFERENCES ads_accounts(id),
    external_id    VARCHAR(100),
    name           VARCHAR(500),
    channel_type   VARCHAR(50),
    status         VARCHAR(30),
    budget_micros  BIGINT
);
CREATE TABLE sku_external_mapping (
    id              BIGSERIAL PRIMARY KEY,
    variant_id      BIGINT NOT NULL REFERENCES product_variants(id),
    external_system VARCHAR(50) NOT NULL,
    external_id     VARCHAR(255) NOT NULL
);
