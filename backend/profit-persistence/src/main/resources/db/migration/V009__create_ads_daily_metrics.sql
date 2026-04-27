CREATE TABLE ads_daily_metrics (
    day                     DATE NOT NULL,
    org_id                  BIGINT NOT NULL,
    campaign_id             BIGINT REFERENCES ads_campaigns(id),
    variant_id              BIGINT NOT NULL REFERENCES product_variants(id),
    impressions             BIGINT NOT NULL DEFAULT 0,
    clicks                  BIGINT NOT NULL DEFAULT 0,
    cost_micros             BIGINT NOT NULL DEFAULT 0,
    conversions             NUMERIC(10,2) NOT NULL DEFAULT 0,
    conversion_value_micros BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (day, variant_id)
);
SELECT create_hypertable('ads_daily_metrics', 'day');
ALTER TABLE ads_daily_metrics ENABLE ROW LEVEL SECURITY;
CREATE POLICY ads_metrics_tenant ON ads_daily_metrics
    USING (org_id = NULLIF(current_setting('app.current_org_id', TRUE), '')::BIGINT);
