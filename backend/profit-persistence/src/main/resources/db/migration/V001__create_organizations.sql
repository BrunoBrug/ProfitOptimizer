CREATE TABLE organizations (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    plan_tier  VARCHAR(50)  NOT NULL DEFAULT 'trial',
    timezone   VARCHAR(100) NOT NULL DEFAULT 'America/Sao_Paulo',
    fiscal_regime VARCHAR(30) NOT NULL DEFAULT 'simples_nacional',
    currency   CHAR(3)      NOT NULL DEFAULT 'BRL',
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
