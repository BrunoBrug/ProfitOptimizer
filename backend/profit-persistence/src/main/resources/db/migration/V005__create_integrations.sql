CREATE TABLE integrations (
    id                  BIGSERIAL PRIMARY KEY,
    org_id              BIGINT NOT NULL REFERENCES organizations(id),
    provider            VARCHAR(50) NOT NULL,
    access_token_enc    TEXT,
    refresh_token_enc   TEXT,
    token_expires_at    TIMESTAMPTZ,
    external_account_id VARCHAR(255),
    last_sync_at        TIMESTAMPTZ,
    status              VARCHAR(30) NOT NULL DEFAULT 'pending',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
ALTER TABLE integrations ENABLE ROW LEVEL SECURITY;
CREATE POLICY integrations_tenant ON integrations
    USING (org_id = NULLIF(current_setting('app.current_org_id', TRUE), '')::BIGINT);
