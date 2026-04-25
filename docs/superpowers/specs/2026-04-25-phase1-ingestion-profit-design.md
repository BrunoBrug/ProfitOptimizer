# Phase 1 — Ingestão + Lucro: Design Spec

**Data:** 2026-04-25
**Status:** Aprovado para implementação

---

## 1. Contexto

A Fase 0 entregou a fundação: monorepo, auth JWT, multi-tenancy RLS e scaffold React. A Fase 1 constrói o coração do produto: pipeline de cálculo de lucro real por SKU, exposto via REST e visualizado no Dashboard.

As integrações OAuth com Shopify e Google Ads serão implementadas posteriormente. Nesta fase, um `MockSeedJob` (Spring Batch, perfil `local`) alimenta todas as tabelas com dados fictícios realistas para que o dashboard funcione plenamente.

---

## 2. Decisões de Escopo

| Decisão | Escolha |
|---|---|
| Fonte de dados | Mock seed (SQL via Spring Batch, perfil `local`) |
| Ordem de implementação | Backend primeiro, depois frontend |
| Infraestrutura de pipeline | Spring Batch + RabbitMQ (filas declaradas, listeners no-op) |
| Hypertables | TimescaleDB em `ads_daily_metrics`, `sales_order_items`, `profit_ledger` |
| Insights IA | Stub — endpoint retorna `[]` (implementado na Fase 2) |

---

## 3. Modelo de Dados (Novas Migrations)

### V005 — Integrações OAuth

```sql
CREATE TABLE integrations (
    id                  BIGSERIAL PRIMARY KEY,
    org_id              BIGINT NOT NULL REFERENCES organizations(id),
    provider            VARCHAR(50) NOT NULL,          -- 'shopify' | 'google_ads'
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
    USING (org_id = current_setting('app.current_org_id', TRUE)::BIGINT);
```

### V006 — Catálogo de Produtos

```sql
CREATE TABLE stores (
    id                  BIGSERIAL PRIMARY KEY,
    org_id              BIGINT NOT NULL REFERENCES organizations(id),
    integration_id      BIGINT REFERENCES integrations(id),
    external_store_id   VARCHAR(255),
    domain              VARCHAR(255),
    currency            VARCHAR(10) NOT NULL DEFAULT 'BRL',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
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
    USING (org_id = current_setting('app.current_org_id', TRUE)::BIGINT);
CREATE POLICY products_tenant ON products
    USING (store_id IN (SELECT id FROM stores WHERE org_id = current_setting('app.current_org_id', TRUE)::BIGINT));
CREATE POLICY product_variants_tenant ON product_variants
    USING (product_id IN (SELECT id FROM products WHERE store_id IN (
        SELECT id FROM stores WHERE org_id = current_setting('app.current_org_id', TRUE)::BIGINT)));
```

### V007 — Custos e Regras Fiscais

```sql
CREATE TABLE product_costs (
    id              BIGSERIAL PRIMARY KEY,
    variant_id      BIGINT NOT NULL REFERENCES product_variants(id),
    effective_from  DATE NOT NULL,
    cost_unit       NUMERIC(14,2) NOT NULL,
    source          VARCHAR(30) NOT NULL DEFAULT 'shopify'
);

CREATE TABLE product_fees (
    id                  BIGSERIAL PRIMARY KEY,
    org_id              BIGINT NOT NULL REFERENCES organizations(id),
    gateway_fee_pct     NUMERIC(5,4) NOT NULL DEFAULT 0.03,
    platform_fee_pct    NUMERIC(5,4) NOT NULL DEFAULT 0.02,
    effective_from      DATE NOT NULL
);

CREATE TABLE tax_rules (
    id              BIGSERIAL PRIMARY KEY,
    org_id          BIGINT NOT NULL REFERENCES organizations(id),
    regime          VARCHAR(50) NOT NULL DEFAULT 'simples_nacional',
    aliquota_pct    NUMERIC(5,4) NOT NULL DEFAULT 0.08,
    effective_from  DATE NOT NULL
);
```

### V008 — Google Ads Mirror

```sql
CREATE TABLE ads_accounts (
    id              BIGSERIAL PRIMARY KEY,
    integration_id  BIGINT REFERENCES integrations(id),
    customer_id     VARCHAR(50) NOT NULL
);

CREATE TABLE ads_campaigns (
    id              BIGSERIAL PRIMARY KEY,
    ads_account_id  BIGINT NOT NULL REFERENCES ads_accounts(id),
    external_id     VARCHAR(100),
    name            VARCHAR(500),
    channel_type    VARCHAR(50),
    status          VARCHAR(30),
    budget_micros   BIGINT
);

CREATE TABLE sku_external_mapping (
    id              BIGSERIAL PRIMARY KEY,
    variant_id      BIGINT NOT NULL REFERENCES product_variants(id),
    external_system VARCHAR(50) NOT NULL,
    external_id     VARCHAR(255) NOT NULL
);
```

### V009 — ads_daily_metrics (Hypertable)

```sql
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
    USING (org_id = current_setting('app.current_org_id', TRUE)::BIGINT);
```

### V010 — sales_order_items (Hypertable)

```sql
CREATE TABLE sales_order_items (
    id                  BIGSERIAL,
    order_date          DATE NOT NULL,
    org_id              BIGINT NOT NULL,
    variant_id          BIGINT NOT NULL REFERENCES product_variants(id),
    qty                 INT NOT NULL DEFAULT 1,
    unit_price          NUMERIC(14,2) NOT NULL,
    unit_cost_snapshot  NUMERIC(14,2),
    discount            NUMERIC(14,2) NOT NULL DEFAULT 0,
    gateway_fee         NUMERIC(14,2) NOT NULL DEFAULT 0,
    tax_paid            NUMERIC(14,2) NOT NULL DEFAULT 0,
    PRIMARY KEY (order_date, id)
);
SELECT create_hypertable('sales_order_items', 'order_date');
ALTER TABLE sales_order_items ENABLE ROW LEVEL SECURITY;
CREATE POLICY sales_items_tenant ON sales_order_items
    USING (org_id = current_setting('app.current_org_id', TRUE)::BIGINT);
```

### V011 — profit_ledger (Hypertable)

```sql
CREATE TABLE profit_ledger (
    day         DATE NOT NULL,
    org_id      BIGINT NOT NULL,
    variant_id  BIGINT NOT NULL REFERENCES product_variants(id),
    revenue     NUMERIC(14,2) NOT NULL DEFAULT 0,
    units_sold  INT NOT NULL DEFAULT 0,
    cmv         NUMERIC(14,2) NOT NULL DEFAULT 0,
    fees        NUMERIC(14,2) NOT NULL DEFAULT 0,
    taxes       NUMERIC(14,2) NOT NULL DEFAULT 0,
    ad_spend    NUMERIC(14,2) NOT NULL DEFAULT 0,
    net_profit  NUMERIC(14,2) NOT NULL DEFAULT 0,
    margin_pct  NUMERIC(7,4) NOT NULL DEFAULT 0,
    PRIMARY KEY (day, variant_id)
);
SELECT create_hypertable('profit_ledger', 'day');
ALTER TABLE profit_ledger ENABLE ROW LEVEL SECURITY;
CREATE POLICY profit_ledger_tenant ON profit_ledger
    USING (org_id = current_setting('app.current_org_id', TRUE)::BIGINT);
```

---

## 4. Pipeline Spring Batch + RabbitMQ

### 4.1 Estrutura de Jobs

```
Quartz trigger (02h00, por tenant)
  └── DailyProfitJob
        ├── Step 1: MockSeedStep    (perfil local, idempotente)
        └── Step 2: ProfitCalcStep  (chunk=30, por variante por dia)
```

### 4.2 MockSeedStep (perfil `local`)

Roda apenas se `profit_ledger` estiver vazio. Popula em cascata:

- 1 store → 5 produtos → 10 variantes com preços e CMV realistas em BRL
- `product_fees`: gateway 3%, plataforma 2%
- `tax_rules`: Simples Nacional 8%
- 90 dias de `ads_daily_metrics`: custo diário entre R$30–R$150 por variante, com variação aleatória (seed fixo `42` para reprodutibilidade)
- 90 dias de `sales_order_items`: 1–8 vendas/dia por variante
- **2 variantes deliberadamente deficitárias** (CMV alto + ad_spend elevado) para testar detectores na Fase 2

### 4.3 ProfitCalcStep

Chunk processing: lê `(org_id, variant_id, day)` do período solicitado e calcula:

```
revenue    = SUM(order_items.unit_price × qty − discount)
units_sold = SUM(order_items.qty)
cmv        = product_costs.cost_unit × units_sold   [effective_from ≤ day]
fees       = revenue × (gateway_fee_pct + platform_fee_pct)
taxes      = revenue × aliquota_pct
ad_spend   = SUM(ads_daily_metrics.cost_micros) / 1_000_000
net_profit = revenue − cmv − fees − taxes − ad_spend
margin_pct = net_profit / revenue × 100
```

UPSERT em `profit_ledger` ao final de cada chunk.

### 4.4 RabbitMQ

Filas declaradas via `@Bean RabbitAdmin`: `ads.sync`, `store.sync`, `profit.calc`, `ai.analyze`.
Listeners existem mas são no-op (apenas `log.info("Received: {}", message)`).
Sem publicação de mensagens nesta fase.

---

## 5. Endpoints REST

Todos em `profit-api`, protegidos por JWT. O `orgId` vem do token — nunca do path.

### `GET /api/dashboard/kpis?period=30d`

```json
{
  "netProfit": 12450.80,
  "netProfitDelta": 8.3,
  "avgMargin": 24.5,
  "avgMarginDeltaPp": -1.2,
  "adSpend": 3200.00,
  "realRoas": 4.89,
  "skuCount": 10,
  "skusWithoutCost": 2
}
```

`period` aceita `7d`, `30d`, `90d`. `netProfitDelta` é % vs período anterior equivalente.

### `GET /api/dashboard/chart?period=30d`

```json
[
  { "day": "2026-03-26", "netProfit": 320.50, "adSpend": 110.00 },
  ...
]
```

### `GET /api/skus/profit?period=30d&page=0&size=20&sort=netProfit,desc&filter=all`

`filter`: `all` | `profitable` | `loss` | `no_data`

```json
{
  "content": [
    {
      "variantId": 1,
      "productTitle": "Camiseta Premium",
      "sku": "CAMISETA-P",
      "revenue": 4200.00,
      "units_sold": 42,
      "cmv": 1800.00,
      "fees": 210.00,
      "taxes": 336.00,
      "adSpend": 480.00,
      "netProfit": 1374.00,
      "marginPct": 32.7
    }
  ],
  "totalElements": 10,
  "totalPages": 1
}
```

### `GET /api/insights`

Retorna `[]` (stub — Fase 2 implementa detectores e Spring AI).

---

## 6. Frontend Dashboard

O scaffold React (Fase 0) já existe com tema Gruvbox, rotas protegidas e layout base.

### Novos componentes

**`DashboardPage.tsx`**
- `KpiStrip`: 4 cards — Lucro Líquido (aqua), Margem Média (yellow), Gasto Ads (neutro), SKUs (neutro). Delta colorido: positivo aqua, negativo red.
- `AlertStrip`: oculta quando `insights === []`
- `ProfitChart`: `BarChart` Recharts — barras Lucro (aqua) + linha Gasto Ads (red). Seletor 7d/30d/90d.

**`SkuPage.tsx`**
- Tabela paginada com colunas: Produto | SKU | Receita | CMV | Taxas | Gasto Ads | **Lucro Real** | **Margem %**
- Linha com `netProfit < 0`: background `#fb493415`
- Ordenação server-side

**`lib/api.ts`** — axios com interceptor JWT.
**`hooks/useProfit.ts`** — `useQuery` para kpis + chart.
**`hooks/useSkus.ts`** — `useQuery` com paginação.

---

## 7. Critério de Conclusão (Definition of Done)

- [ ] Migrations V005–V011 aplicadas sem erro (`./mvnw flyway:validate`)
- [ ] `MockSeedStep` idempotente: rodar 2× não duplica dados
- [ ] `ProfitCalcStep` produz `profit_ledger` com 90 linhas por variante (900 total)
- [ ] 2 variantes com `net_profit < 0` nos dados mock
- [ ] `GET /api/dashboard/kpis` retorna valores corretos para o período
- [ ] `GET /api/skus/profit` paginado e ordenável
- [ ] RLS bloqueia cross-tenant: request com token de org B não vê dados de org A
- [ ] Dashboard exibe KPI Strip, ProfitChart e SkuTable com dados reais do banco
- [ ] Nenhum endpoint aceita request sem JWT válido (401)

---

## 8. O que NÃO está nesta fase

- OAuth Shopify / Google Ads (Fase 2+)
- Listeners RabbitMQ funcionais (Fase 2)
- Detectores Java de insights (Fase 2)
- Spring AI / narrativas LLM (Fase 2)
- Onboarding wizard (Fase 2)
- Drawer lateral de SKU com histórico 30d (pode entrar como extensão da Fase 1)
- Scatter chart ROAS×Margem (pode entrar como extensão da Fase 1)
