-- Non-superuser role for app connections — subject to RLS policies
CREATE ROLE profit_app NOBYPASSRLS;
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO profit_app;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO profit_app;
ALTER DEFAULT PRIVILEGES FOR ROLE profit IN SCHEMA public GRANT ALL ON TABLES TO profit_app;
ALTER DEFAULT PRIVILEGES FOR ROLE profit IN SCHEMA public GRANT ALL ON SEQUENCES TO profit_app;
GRANT profit_app TO profit;

-- Belt-and-suspenders: force RLS even when the table owner queries directly
ALTER TABLE organization_members FORCE ROW LEVEL SECURITY;
ALTER TABLE organizations FORCE ROW LEVEL SECURITY;
