-- RLS em organization_members (principal tabela de negócio por enquanto)
ALTER TABLE organization_members ENABLE ROW LEVEL SECURITY;

CREATE POLICY org_member_isolation ON organization_members
    USING (
        org_id = NULLIF(current_setting('app.current_org_id', TRUE), '')::BIGINT
    );

-- organizations: permite ver a própria org
ALTER TABLE organizations ENABLE ROW LEVEL SECURITY;

CREATE POLICY org_self_isolation ON organizations
    USING (
        id = NULLIF(current_setting('app.current_org_id', TRUE), '')::BIGINT
    );

-- Nota: users e refresh_tokens ficam sem RLS (acesso via JPA queries explícitas
-- que sempre filtram por user_id = :currentUserId no serviço)
