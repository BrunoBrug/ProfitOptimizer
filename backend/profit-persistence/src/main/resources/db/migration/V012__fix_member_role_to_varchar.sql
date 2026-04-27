ALTER TABLE organization_members
    ALTER COLUMN role DROP DEFAULT;

ALTER TABLE organization_members
    ALTER COLUMN role TYPE VARCHAR(50) USING role::TEXT;

ALTER TABLE organization_members
    ALTER COLUMN role SET DEFAULT 'analyst';

DROP TYPE member_role;
