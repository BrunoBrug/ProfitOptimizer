# ProfitOptimizer Bidding Engine — Design Spec

**Data:** 2026-04-22  
**Status:** Aprovado para implementação

---

## 1. Contexto

Donos de e-commerce no Brasil perdem margem porque o Google Ads otimiza por ROAS (faturamento/custo de Ads), enquanto o negócio sobrevive de **Lucro Líquido Real**. Um produto com ROAS de 5× pode estar gerando prejuízo após descontar CMV, taxas de gateway, impostos e frete.

O ProfitOptimizer é um **SaaS middleware** que:
1. Ingere dados da Google Ads API (Shopping Standard) e da plataforma Shopify
2. Calcula diariamente a **Margem de Contribuição Real** por SKU
3. Detecta padrões críticos via regras determinísticas + narrativa LLM
4. Exibe alertas acionáveis e deep links diretos ao Google Ads (MVP)
5. Executará ações autônomas via API no pós-MVP (Fase 4)

---

## 2. Decisões de Escopo (MVP)

| Decisão | Escolha |
|---|---|
| Plataforma e-commerce | Shopify (GraphQL Admin API) |
| Campanha Google Ads | Somente Shopping Standard |
| Modo de ações autônomas | Somente sugerir (MVP). Execução via API → Fase 4 |
| Fonte de CMV | Campo nativo Shopify `cost per item` + override manual |
| Regime fiscal | Simples Nacional e Lucro Presumido via alíquota efetiva |
| Idioma | PT-BR |
| Billing | Fora do MVP (Stripe entra na Fase 4) |

---

## 3. Stack Técnica

### Backend
- **Java 21** + **Spring Boot 3.3+** com virtual threads habilitadas (`spring.threads.virtual.enabled=true`)
- **Spring Security** — OAuth2 Resource Server (JWT) + OAuth2 Client para Google Ads/Shopify
- **Spring Batch** — jobs de ingestão diária por tenant
- **Quartz** (persistido no PostgreSQL) — scheduler cluster-safe por tenant
- **Spring AI** (provider Anthropic Claude Sonnet 4.6) — tool-calling para narrativas PT-BR
- **Spring AMQP** + **RabbitMQ** — filas: `ads.sync`, `store.sync`, `profit.calc`, `ai.analyze`
- **Spring Data JPA** + **Flyway** — migrations versionadas
- **Redisson** (Redis 7) — distributed locks, idempotency keys, cache

### Frontend
- **React 18** + **TypeScript** + **Vite**
- **TailwindCSS** + **shadcn/ui** — componentes e tema dark
- **TanStack Query v5** — cache/refetch de dados
- **Recharts** — gráficos (bar chart evolução, scatter ROAS×Margem)
- **React Router v6** — roteamento com rotas protegidas

### Banco de Dados
- **PostgreSQL 16** + extensão **TimescaleDB** — mesma instância
- Row-Level Security (RLS) com `current_setting('app.current_org_id')`
- Hypertables TimescaleDB: `ads_daily_metrics`, `inventory_snapshots`, `profit_ledger`
- **Redis 7** — cache L2, locks, rate-limit por integration_id

### Infra (MVP)
- **Docker Compose** — desenvolvimento local (Postgres+Timescale, Redis, RabbitMQ, Mailhog)
- **GitHub Actions** — CI: build, testes, Flyway validate
- Deploy inicial: VPS única ou GCP Cloud Run + Cloud SQL

---

## 4. UI/UX Design (decisões aprovadas em brainstorming)

### 4.1 Estrutura de navegação: Top Nav + Tab Bar

```
┌─────────────────────────────────────────────────────────┐
│  [Logo] ProfitOptimizer          [Loja: Minha Loja ▾]  │
│                                   [⚠ 3 alertas] [👤]   │
├──────────┬───────────┬────────────┬────────────────────┤
│ Dashboard│ Lucro SKU │ Insights IA│ Configurações      │
└──────────┴───────────┴────────────┴────────────────────┘
```

- Top nav fixo: logo, seletor de loja (multi-store futuro), badge de alertas, avatar
- Tab bar abaixo: Dashboard | Lucro por SKU | Insights IA | Configurações
- Tab ativa com underline Gruvbox aqua

**Paleta Gruvbox Dark (toque):**

| Token | Valor | Uso |
|---|---|---|
| `bg` | `#282828` | Background principal (páginas) |
| `bg-soft` | `#32302f` | Superfícies (cards, nav, sidebar) |
| `bg-hard` | `#1d2021` | Fundos mais profundos (top nav) |
| `fg` | `#ebdbb2` | Texto principal (warm cream) |
| `fg-muted` | `#a89984` | Labels, timestamps, placeholders |
| `accent-aqua` | `#8ec07c` | Lucro positivo, CTA primário, tab ativa |
| `accent-yellow` | `#fabd2f` | Margem média, alertas de atenção |
| `accent-red` | `#fb4934` | Prejuízo, alertas críticos, badges urgentes |
| `accent-orange` | `#fe8019` | Risco de estoque, avisos intermediários |
| `accent-blue` | `#83a598` | Links "Ver no Google Ads →" |
| `border` | `#3c3836` | Bordas de cards e divisores |

> O verde `#10b981` (Tailwind emerald) **não é usado** — substituído pelo aqua Gruvbox `#8ec07c`. Isso dá o toque retrô-quente característico sem perder legibilidade.

### 4.2 Aba Dashboard — Analytics First + Alert Strip

Layout vertical em 3 blocos:

**Bloco 1 — KPI Strip** (4 cards horizontais)
- Lucro Líquido (30d) — verde com delta vs mês anterior
- Margem Média — amarelo com delta em pp
- Gasto Ads — neutro com ROAS real
- SKUs com dados — neutro com contagem de incompletos (CTA para preencher CMV no Shopify)

**Bloco 2 — Alert Strip** (faixa sempre visível entre KPIs e gráfico)
- Label: "🤖 Alertas da IA — hoje"
- 3 cards horizontais (scroll se mais), cor de borda por severidade:
  - `#ef4444` Falso Campeão | `#10b981` Herói Oculto | `#f59e0b` Risco Estoque | `#8b5cf6` Competitivo
- Cada card: tipo + nome SKU + impacto em R$ + link "Ver no Google Ads →"
- Zero alertas: faixa oculta (não ocupa espaço)

**Bloco 3 — Gráfico de Evolução** (ocupa resto da viewport)
- Recharts BarChart: Lucro Líquido vs Gasto Ads, últimos 30 dias
- Tooltip com detalhe do dia ao hover
- Seletor de período: 7d / 30d / 90d

### 4.3 Aba Lucro por SKU — Tabela com filtros

- Tabela paginada (shadcn/ui DataTable com TanStack Table)
- Colunas: Produto | SKU | Receita | CMV | Taxas | Gasto Ads | **Lucro Real** | **Margem %** | Estoque
- Ordenação por qualquer coluna; padrão: Lucro Real DESC
- Filtros: período, categoria, status (com lucro / prejuízo / sem dados)
- Linha com lucro negativo: highlight vermelho sutil (`#ef444410` background)
- Clique na linha: drawer lateral com detalhamento por dia + histórico 30d
- Scatter chart ROAS×Margem no topo (visão do "caos" — pontos vermelhos = falso campeão, verdes = herói oculto)

### 4.4 Aba Insights IA — Feed Vertical

- Filtros por tipo: chips horizontais filtráveis (Todos | Falso Campeão | Herói Oculto | Risco Estoque | Competitivo) com contagem
- Cards cronológicos (mais recente primeiro), cada card:
  - Borda esquerda colorida por tipo
  - Badge de severidade (CRÍTICO / OPORTUNIDADE / ATENÇÃO / INFO)
  - Cabeçalho: tipo + nome SKU + timestamp relativo
  - Corpo: **narrativa gerada pelo LLM em PT-BR** (2-3 linhas) com números em destaque
  - Ações: `[→ Ver no Google Ads]` `[Dispensar]` `[Simular ajuste ↗]`
- Estado vazio: ilustração + "Nenhum alerta hoje. Seu portfolio está saudável!"
- Cards dispensados ficam em seção colapsada "Dispensados (N)"

### 4.5 Onboarding (modal/wizard ao primeiro login)

Passo 1: Conectar Google Ads (OAuth)  
Passo 2: Conectar Shopify (OAuth)  
Passo 3: Configurar regime fiscal + taxas de gateway  
Passo 4: Aguardar primeira sincronização (progress bar, ~2 min para 90 dias)  
Passo 5: Widget "Cobertura de CMV" — mostra % de SKUs com custo preenchido no Shopify e link para o admin da loja

---

## 5. Modelo de Dados (tabelas críticas)

```sql
-- Tenant isolation
organizations (id, name, plan_tier, timezone, fiscal_regime, currency)
organization_members (org_id, user_id, role)

-- Integrações com tokens encriptados
integrations (id, org_id, provider, access_token_enc, refresh_token_enc,
              token_expires_at, external_account_id, last_sync_at, status)
stores (id, org_id, integration_id, external_store_id, domain, currency)

-- Catálogo
products (id, store_id, external_product_id, title, category, status)
product_variants (id, product_id, sku, gtin, external_variant_id, price)
product_costs (id, variant_id, effective_from, cost_unit, source)  -- versionado
product_fees (org_id, gateway_fee_pct, platform_fee_pct, effective_from)
tax_rules (org_id, regime, aliquota_pct, effective_from)
inventory_snapshots (variant_id, snapshot_date, quantity)  -- hypertable

-- Google Ads mirror
ads_accounts (id, integration_id, customer_id)
ads_campaigns (id, ads_account_id, external_id, name, channel_type, status, budget_micros)
ads_product_groups (id, ads_account_id, external_id, product_listing_id)
sku_external_mapping (variant_id, external_system, external_id)  -- cola fundamental

-- Séries temporais (hypertables)
ads_daily_metrics (day, org_id, campaign_id, variant_id, impressions, clicks,
                   cost_micros, conversions, conversion_value_micros)
sales_order_items (order_id, variant_id, qty, unit_price, unit_cost_snapshot,
                   discount, gateway_fee, tax_paid)

-- Coração do produto
profit_ledger (day, org_id, variant_id, revenue, units_sold, cmv, fees,
               taxes, ad_spend, gross_profit, net_profit, margin_pct)  -- hypertable

-- IA
ai_insights (id, org_id, day, variant_id, rule_code, severity,
             payload jsonb, narrative text, status)
ai_insight_rules (org_id, rule_code, enabled, thresholds jsonb)

-- Auditoria
audit_log (id, org_id, user_id, action, resource, diff jsonb, created_at)
```

**Decisões críticas de schema:**
- `product_costs.effective_from` — CMV versionado para recálculo histórico
- `sku_external_mapping` — desacopla IDs internos dos IDs do Google Ads/feed
- `cost_micros` — mantido fiel ao formato da API do Google (1 BRL = 1.000.000)
- RLS com `current_setting('app.current_org_id')` em todas as tabelas de negócio

---

## 6. Fluxo Core — Cálculo de Lucro

```
Quartz trigger (2h manhã, por tenant)
  → RabbitMQ: ads.sync + store.sync em paralelo
  → ShopifyIngestionJob: products, variants, orders (90d retroativo), inventory
  → GoogleAdsIngestionJob: campaigns, product_groups, daily_metrics (Shopping only)
  → profit.calc: Spring Batch Step por (tenant, day)
      revenue        = SUM(order_items.unit_price × qty) WHERE day
      cmv            = SUM(product_costs.cost_unit × qty)  [effective_from ≤ day]
      fees           = revenue × (gateway_fee_pct + platform_fee_pct)
      taxes          = revenue × tax_rules.aliquota_pct
      ad_spend       = ads_daily_metrics.cost_micros / 1_000_000  [por variant_id]
      net_profit     = revenue - cmv - fees - taxes - ad_spend
      margin_pct     = net_profit / revenue × 100
  → UPSERT profit_ledger
  → ai.analyze: detectores Java
      FalsoCampeaoDetector  (revenue alto ∧ net_profit < 0 ou margin < threshold)
      HeroiOcultoDetector   (margin > 50% ∧ ad_spend < median_category × 0.3)
      RiscoEstoqueDetector  (ad_spend/day > R$50 ∧ inventory ≤ 2)
      CompetitivoDetector   (CTR queda > 30% em 14d vs baseline)
  → Spring AI: gera narrativa PT-BR via tool-calling (nunca inventa números)
  → UPSERT ai_insights
  → Notificação por e-mail (digest diário)
```

---

## 7. Módulos Java (estrutura Maven)

```
profit-parent/
├── profit-shared/          # DTOs, exceções, utils, TenantContext
├── profit-persistence/     # Entidades JPA, repositórios, Flyway migrations
├── profit-core/            # Lógica de domínio: fórmulas, detectores, regras
├── profit-ingestion-google/ # Cliente Google Ads SDK, GAQL queries, sync jobs
├── profit-ingestion-commerce/ # Interface CommercePlatformAdapter + ShopifyAdapter
├── profit-ai/              # Spring AI config, prompts, tool definitions
└── profit-api/             # Spring Boot app: controllers, security, scheduler
```

---

## 8. Estrutura de Pastas Frontend

```
frontend/
├── src/
│   ├── app/
│   │   ├── (auth)/login, register, onboarding/
│   │   └── (dashboard)/
│   │       ├── layout.tsx           # Top Nav + Tab Bar
│   │       ├── page.tsx             # Dashboard (KPIs + Alert Strip + Chart)
│   │       ├── sku/page.tsx         # Lucro por SKU (tabela + scatter)
│   │       ├── insights/page.tsx    # Feed de Insights IA
│   │       └── settings/page.tsx    # Integrações, fiscal, perfil
│   ├── components/
│   │   ├── ui/                      # shadcn/ui base
│   │   ├── dashboard/
│   │   │   ├── KpiStrip.tsx
│   │   │   ├── AlertStrip.tsx
│   │   │   └── ProfitChart.tsx
│   │   ├── sku/
│   │   │   ├── SkuTable.tsx
│   │   │   └── RoasMarginScatter.tsx
│   │   └── insights/
│   │       ├── InsightFeed.tsx
│   │       └── InsightCard.tsx
│   ├── hooks/                       # useProfit, useInsights, useAlerts
│   ├── lib/api.ts                   # TanStack Query + axios client
│   └── types/                       # tipos TypeScript
```

---

## 9. Roadmap de Implementação

| Fase | Semanas | Entrega |
|---|---|---|
| **0 — Fundação** | 1–2 | Monorepo, Docker Compose, auth, multi-tenant RLS, React scaffold |
| **1 — Ingestão + Lucro** | 3–6 | OAuth Shopify + Google Ads, ingestão 90d, profit_ledger, dashboard |
| **2 — Insights IA** | 7–10 | Detectores, Spring AI narrativas, feed de insights, notificações e-mail |
| **3 — Insights Premium** | 11–14 | Simulador E-se, Breakeven ROAS, Score de Saúde, Slack/WhatsApp |
| **4 — Ações Autônomas** | 15+ | Execução via API, rollback, Nuvemshop, Stripe billing |

---

## 10. Critérios de Verificação (Definition of Done por fase)

- **Fase 0:** RLS bloqueia cross-tenant em teste automatizado; onboarding cria org + convida membro
- **Fase 1:** dashboard mostra `net_profit` para ≥ 80% dos SKUs com pedidos nos últimos 30d; widget "Cobertura de CMV" funcional
- **Fase 2:** ≥ 1 insight de cada tipo gerado em tenant de teste; narrativa PT-BR sem números inventados (validado via prompt-eval)
- **Fase 3:** Simulador reflete mudança de CMV em < 500ms; relatório semanal gerado e entregue por e-mail

---

## 11. Próximo Passo

Invocar `superpowers:writing-plans` para detalhar a **Fase 0 (Fundação)** em tarefas executáveis com arquivos, comandos e ordem de implementação.
