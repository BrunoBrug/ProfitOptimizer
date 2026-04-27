CREATE TYPE member_role AS ENUM ('owner', 'admin', 'analyst', 'viewer');

CREATE TABLE organization_members (
    id          BIGSERIAL PRIMARY KEY,
    org_id      BIGINT      NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id     BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role        member_role NOT NULL DEFAULT 'analyst',
    invited_by  BIGINT      REFERENCES users(id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (org_id, user_id)
);

CREATE INDEX idx_org_members_org  ON organization_members(org_id);
CREATE INDEX idx_org_members_user ON organization_members(user_id);
