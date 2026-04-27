# ProfitOptimizer — Contexto de Construção

> Este documento é o ponto de entrada para qualquer agente ou desenvolvedor que precise entender o estado atual do projeto, o que já foi feito e o que falta implementar.

---

## O que é o ProfitOptimizer

SaaS middleware que resolve um problema crítico de e-commerce brasileiro: o Google Ads otimiza por **ROAS** (faturamento ÷ custo de ads), mas o negócio vive de **Lucro Líquido Real**. Um produto com ROAS 5× pode estar gerando prejuízo quando se desconta CMV, taxas de gateway, impostos e frete.

O produto:
1. Ingere dados da Google Ads API (Shopping Standard) e do Shopify (GraphQL Admin API)
2. Calcula diariamente a **Margem de Contribuição Real** por SKU
3. Detecta padrões críticos via regras determinísticas Java + narrativa LLM em PT-BR
4. Exibe alertas acionáveis com deep links diretos ao Google Ads
5. (Pós-MVP) Executará ações autônomas via API

---

## Decisões de Escopo (MVP confirmadas)

| Decisão | Escolha |
|---|---|
| Plataforma e-commerce | Shopify (GraphQL Admin API) |
| Campanha Google Ads | Somente Shopping Standard |
| Ações autônomas | Somente sugerir (MVP). Execução via API → Fase 4 |
| Fonte de CMV | Campo nativo Shopify `cost per item` + override manual |
| Regime fiscal | Simples Nacional e Lucro Presumido via alíquota efetiva |
| Idioma | PT-BR |
| Billing | Fora do MVP (Stripe entra na Fase 4) |

---

## Stack Técnica

### Backend
- **Java 21** + **Spring Boot 3.3.4** com virtual threads (`spring.threads.virtual.enabled=true`)
- **Maven multi-module**: `profit-shared` → `profit-persistence` → `profit-api`
- **Spring Security 6** — JWT stateless (JJWT 0.12.6): access token 15 min + refresh token 7 dias (hash SHA-256)
- **Spring Data JPA** + **Flyway 10** — migrations versionadas
- **Spring Batch** + **Quartz** — jobs de ingestão diária por tenant (fase 1)
- **Spring AI** (Anthropic Claude Sonnet 4.6) — tool-calling para narrativas PT-BR (fase 2)
- **Spring AMQP** + **RabbitMQ** — filas: ads.sync, store.sync, profit.calc, ai.analyze (fase 1)
- **PostgreSQL 16** + **TimescaleDB** — hypertables para séries temporais
- **Row-Level Security (RLS)** via `current_setting('app.current_org_id', TRUE)::BIGINT`
- **Redis 7** + Redisson — cache L2, distributed locks, rate-limit (fase 1)
- **Testcontainers 1.20.1** — testes de integração com Docker

### Frontend
- **React 18** + **TypeScript** + **Vite 5**
- **TailwindCSS 3** + **shadcn/ui** — tema Gruvbox Dark
- **TanStack Query v5** — cache e refetch de dados
- **Recharts** — gráficos (BarChart evolução, Scatter ROAS×Margem)
- **React Router v6** — rotas protegidas

### Infra local
- **Docker Compose**: `timescale/timescaledb:2.17.1-pg16`, `redis:7.4-alpine`, `rabbitmq:3.13.7-management-alpine`, `axllent/mailpit:v1.21.6`

---

## Estrutura de Arquivos

```
ProfitOptimizer/
├── backend/
│   ├── pom.xml                          # parent BOM (Spring Boot 3.3.4, Java 21, JJWT, Testcontainers)
│   ├── profit-shared/                   # TenantContextHolder, ApiException, ErrorResponse
│   ├── profit-persistence/              # Entidades JPA, repositórios, migrations Flyway
│   └── profit-api/                      # App Spring Boot: controllers, security, scheduler
├── frontend/                            # React 18 + Vite + Tailwind + shadcn/ui
├── infra/
│   └── docker-compose.yml              # Postgres+Timescale, Redis, RabbitMQ, Mailpit
└── docs/
    ├── CONTEXT.md                       # Este arquivo
    ├── superpowers/specs/
    │   └── 2026-04-22-profitoptimizer-design.md   # Design spec completo (UI/UX, stack, schema)
    └── superpowers/plans/
        └── 2026-04-22-phase0-fundacao.md           # Plano de implementação da Fase 0
```

---

## Fluxo de Multi-Tenancy (RLS)

```
HTTP Request → JwtAuthenticationFilter
    → parseToken() → extrai userId, orgId, role
    → TenantContextHolder.set(orgId)          # ThreadLocal
    → SecurityContextHolder.setAuthentication(...)

@Transactional method → TenantRlsAspect (@Before)
    → SET LOCAL app.current_org_id = '<orgId>'
    → Postgres RLS filtra automaticamente todas as queries

finally → TenantContextHolder.clear()
```

O RLS está habilitado em `organization_members` e `organizations`. As tabelas `users` e `refresh_tokens` são acessadas via queries explícitas com filtro `WHERE user_id = :currentUserId`.

---

## Paleta de Cores (Gruvbox Dark)

| Token | Valor | Uso |
|---|---|---|
| `bg` | `#282828` | Background principal |
| `bg-soft` | `#32302f` | Cards, nav |
| `bg-hard` | `#1d2021` | Top nav |
| `fg` | `#ebdbb2` | Texto principal |
| `fg-muted` | `#a89984` | Labels, timestamps |
| `accent-aqua` | `#8ec07c` | Lucro positivo, CTA primário, tab ativa |
| `accent-yellow` | `#fabd2f` | Margem média, alertas de atenção |
| `accent-red` | `#fb4934` | Prejuízo, alertas críticos |
| `accent-orange` | `#fe8019` | Risco de estoque |
| `accent-blue` | `#83a598` | Links "Ver no Google Ads →" |
| `border` | `#3c3836` | Bordas de cards |

---

## Roadmap de Implementação

| Fase | Semanas | Entrega |
|---|---|---|
| **0 — Fundação** | 1–2 | Monorepo, Docker Compose, auth JWT, multi-tenant RLS, React scaffold |
| **1 — Ingestão + Lucro** | 3–6 | OAuth Shopify + Google Ads, ingestão 90d, profit_ledger, dashboard |
| **2 — Insights IA** | 7–10 | Detectores Java, Spring AI narrativas PT-BR, feed de insights, e-mail |
| **3 — Insights Premium** | 11–14 | Simulador E-se, Breakeven ROAS, Score de Saúde, Slack/WhatsApp |
| **4 — Ações Autônomas** | 15+ | Execução via API, rollback, Nuvemshop, Stripe billing |

---

## Status Atual — Fase 0 (branch: `phase/0-fundacao`)

### Concluído ✅

| Task | Commits | O que foi feito |
|---|---|---|
| **T1 — Monorepo + infra** | `5a17b4b`, `9faf986` | `backend/pom.xml` (parent BOM), `infra/docker-compose.yml` (4 serviços com tags fixas, healthchecks, portas em 127.0.0.1), `.gitignore` |
| **T2 — profit-shared** | `14cc3ef` | `TenantContextHolder` (ThreadLocal com `.remove()`), `ApiException` (HttpStatus + código), `ErrorResponse` (record com `Instant`) |
| **T3 — Flyway Migrations** | `0270e84` | V001 organizations, V002 users+refresh_tokens, V003 member_role ENUM + organization_members, V004 RLS policies |
| **T4 — Entidades JPA** | `a7d760b`, `dce2c9a` | 4 entidades (Organization, User, OrganizationMember, RefreshToken) + 4 repositórios. `@PrePersist`/`@PreUpdate`, `invitedBy` em OrganizationMember, `@Modifying(clearAutomatically=true)` em revokeAllByUserId |
| **T5 — profit-api setup** | `f71a10a` | `ProfitOptimizerApplication` (component scan multi-module), `application.yml` (virtual threads, ddl-auto=validate, Flyway, JWT config), `application-local.yml`, `BaseIntegrationTest` (Testcontainers TimescaleDB 2.17.1-pg16) |
| **T6 — JWT Security** | `a67b822` | `TokenService` (JJWT 0.12.6, `.claim()` individual), `JwtAuthenticationFilter` (clear safety via `try/finally`, `Locale.ROOT`), `SecurityConfig` (STATELESS, BCrypt, permit `/api/auth/**` + `/actuator/health`) |

> **Nota:** `a67b822` tem dois bugs críticos identificados pelo code reviewer mas ainda **não corrigidos** (subagente atingiu limite de rate). Ver seção "Pendências imediatas" abaixo.

### Pendente 🔴

| Task | Descrição |
|---|---|
| **T6 — fixes pendentes** | Aplicar correções identificadas pelo code reviewer no commit `a67b822` (ver abaixo) |
| **T7 — TenantRlsAspect** | `TenantRlsAspect.java` (Spring AOP `@Before @Transactional` → `SET LOCAL app.current_org_id`) + `RlsIsolationTest.java` (requer Docker/Testcontainers) |
| **T8 — AuthService** | DTOs (RegisterRequest, LoginRequest, AuthResponse) + `AuthService.java` (register/login/refresh/logout) + testes |
| **T9 — AuthController** | `AuthController.java` + `GlobalExceptionHandler.java` + testes de integração |
| **T10 — Frontend scaffold** | Vite + React 18 + TypeScript + TailwindCSS + shadcn/ui, instalar dependências |
| **T11 — Auth pages** | `LoginPage.tsx`, `RegisterPage.tsx`, `useAuth.ts` |
| **T12 — Dashboard layout** | `TopNav.tsx`, `TabBar.tsx`, `DashboardLayout.tsx`, placeholder pages, tema Gruvbox |
| **T13 — E2E smoke test** | Start backend, curl register, verificar 401 em rota protegida, actuator health |

---

## Pendências Imediatas (antes de continuar T7)

O commit `a67b822` (Task 6) tem dois bugs críticos identificados pelo code reviewer:

### Bug 1 — `extractOrgId` ClassCastException (CRÍTICO)

**Arquivo:** `backend/profit-api/src/main/java/com/profitoptimizer/api/service/TokenService.java`

**Problema:** `claims.get("orgId", Long.class)` lança `ClassCastException` para IDs pequenos porque Jackson deserializa números JSON pequenos como `Integer`, não `Long`.

**Fix:**
```java
public Long extractOrgId(Claims claims) {
    Object raw = claims.get("orgId");
    if (raw instanceof Long l) return l;
    if (raw instanceof Integer i) return i.longValue();
    throw new IllegalStateException("orgId claim missing or unexpected type: "
            + (raw == null ? "null" : raw.getClass().getName()));
}
```

Também trocar `.claims(Map.of(...))` por `.claim()` individuais no `generateAccessToken`:
```java
return Jwts.builder()
        .subject(String.valueOf(userId))
        .claim("orgId", orgId)
        .claim("role", role)
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(accessExpiryMinutes, ChronoUnit.MINUTES)))
        .signWith(key)
        .compact();
```

### Bug 2 — TenantContextHolder.clear() gap (CRÍTICO)

**Arquivo:** `backend/profit-api/src/main/java/com/profitoptimizer/api/filter/JwtAuthenticationFilter.java`

**Problema:** Se uma `RuntimeException` escapar antes de `chain.doFilter()`, o `finally` externo não executa e o `ThreadLocal` fica sujo.

**Fix:** Reestruturar o método `doFilterInternal` para um único `try/finally`:
```java
@Override
protected void doFilterInternal(HttpServletRequest request,
                                HttpServletResponse response,
                                FilterChain chain) throws ServletException, IOException {
    String header = request.getHeader("Authorization");
    try {
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                Claims claims = tokenService.parseToken(token);
                Long userId = tokenService.extractUserId(claims);
                Long orgId  = tokenService.extractOrgId(claims);
                String role = tokenService.extractRole(claims);
                TenantContextHolder.set(orgId);
                var auth = new UsernamePasswordAuthenticationToken(
                        userId, null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase(java.util.Locale.ROOT))));
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (JwtException | RuntimeException ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    } finally {
        TenantContextHolder.clear();
    }
}
```

---

## Referências

| Documento | Localização |
|---|---|
| Design spec completo (UI/UX, schema SQL, módulos Java) | `docs/superpowers/specs/2026-04-22-profitoptimizer-design.md` |
| Plano de implementação Fase 0 (todas as tasks com código) | `docs/superpowers/plans/2026-04-22-phase0-fundacao.md` |
| Preferências de workflow | `.claude/` (memória do agente) |

---

## Notas Operacionais

- **Docker Desktop** precisa estar instalado para rodar os testes de integração (Testcontainers). Task 7 e posteriores dependem disso.
- **Branch de trabalho:** `phase/0-fundacao`
- **Pull requests:** Criar apenas quando o usuário solicitar explicitamente.
- **Subagent-Driven Development:** Cada task usa um implementador subagente + spec reviewer + code quality reviewer. Ver skill `superpowers:subagent-driven-development`.
- **Commits:** Um por task, com mensagem `feat:` ou `fix:` descritiva.
