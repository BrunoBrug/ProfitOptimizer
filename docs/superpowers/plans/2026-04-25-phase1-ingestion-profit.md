# Phase 1 — Ingestão + Lucro Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implementar o pipeline completo de cálculo de lucro real por SKU com dados mock — migrations V005–V011, entidades JPA, Spring Batch (MockSeedStep + ProfitCalcStep), endpoints REST de dashboard e frontend React com KPIs, gráfico e tabela de SKUs.

**Architecture:** `DailyProfitJob` (Spring Batch 5) com dois Tasklet Steps: `mockSeedStep` (idempotente, popula demo data no perfil local) e `profitCalcStep` (UPSERT nativo em `profit_ledger`). Um `ApplicationRunner` (`@Profile("local")`) dispara o job uma vez no startup se `profit_ledger` estiver vazio. Três REST controllers (`/api/dashboard`, `/api/skus`, `/api/insights`) servem dados para o frontend React com TanStack Query v5. RLS ativo via `TenantContextHolder` + `TenantRlsAspect` já existentes.

**Tech Stack:** Java 21, Spring Boot 3.3.4, Spring Batch 5, Spring AMQP, Quartz (RAM store), JPA + Flyway 10, TimescaleDB, NamedParameterJdbcTemplate, React 19, Vite, Recharts 2, TanStack Query v5, axios.

**Padrão de entidades:** sem Lombok — getters/setters manuais, `@PrePersist`/`@PreUpdate` para timestamps. Todos os testes em `profit-api/src/test/java` estendendo `BaseIntegrationTest`.

---

## File Map

```
backend/profit-api/pom.xml                                            MODIFY
backend/profit-api/src/main/resources/application.yml                 MODIFY
backend/profit-api/src/main/resources/application-local.yml           MODIFY
backend/profit-persistence/src/main/resources/db/migration/
  V005__create_integrations.sql                                        CREATE
  V006__create_catalog.sql                                             CREATE
  V007__create_costs_rules.sql                                         CREATE
  V008__create_ads_structure.sql                                       CREATE
  V009__create_ads_daily_metrics.sql                                   CREATE
  V010__create_sales_order_items.sql                                   CREATE
  V011__create_profit_ledger.sql                                       CREATE
backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/
  entity/Integration.java                                              CREATE
  entity/Store.java                                                    CREATE
  entity/Product.java                                                  CREATE
  entity/ProductVariant.java                                           CREATE
  entity/ProductCost.java                                              CREATE
  entity/ProductFees.java                                              CREATE
  entity/TaxRule.java                                                  CREATE
  entity/AdsAccount.java                                               CREATE
  entity/AdsCampaign.java                                              CREATE
  entity/AdsDailyMetrics.java                                          CREATE
  entity/AdsDailyMetricsId.java                                        CREATE
  entity/SalesOrderItem.java                                           CREATE
  entity/SalesOrderItemId.java                                         CREATE
  entity/ProfitLedger.java                                             CREATE
  entity/ProfitLedgerId.java                                           CREATE
  repository/IntegrationRepository.java                                CREATE
  repository/StoreRepository.java                                      CREATE
  repository/ProductRepository.java                                    CREATE
  repository/ProductVariantRepository.java                             CREATE
  repository/ProductCostRepository.java                                CREATE
  repository/ProductFeesRepository.java                                CREATE
  repository/TaxRuleRepository.java                                    CREATE
  repository/AdsAccountRepository.java                                 CREATE
  repository/AdsCampaignRepository.java                                CREATE
  repository/AdsDailyMetricsRepository.java                            CREATE
  repository/SalesOrderItemRepository.java                             CREATE
  repository/ProfitLedgerRepository.java                               CREATE
backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/
  repository/OrganizationRepository.java                               MODIFY (add findByName)
backend/profit-api/src/main/java/com/profitoptimizer/api/
  config/RabbitConfig.java                                             CREATE
  listener/NoOpMessageListener.java                                    CREATE
  service/MockSeedService.java                                         CREATE
  service/ProfitCalculationService.java                                CREATE
  config/BatchConfig.java                                              CREATE
  config/MockSeedRunner.java                                           CREATE
  dto/KpiResponse.java                                                 CREATE
  dto/ChartPointResponse.java                                          CREATE
  dto/SkuProfitResponse.java                                           CREATE
  service/DashboardService.java                                        CREATE
  service/SkuService.java                                              CREATE
  controller/DashboardController.java                                  CREATE
  controller/SkuController.java                                        CREATE
  controller/InsightController.java                                    CREATE
backend/profit-api/src/test/java/com/profitoptimizer/api/
  Phase1IntegrationTest.java                                           CREATE
frontend/src/
  lib/api.ts                                                           CREATE
  hooks/useProfit.ts                                                   CREATE
  hooks/useSkus.ts                                                     CREATE
  components/dashboard/KpiStrip.tsx                                    CREATE
  components/dashboard/ProfitChart.tsx                                 CREATE
  pages/dashboard/DashboardPage.tsx                                    MODIFY
  pages/dashboard/SkuPage.tsx                                          MODIFY
```

---

### Task 1: Dependências e Configuração

**Files:**
- Modify: `backend/profit-api/pom.xml`
- Modify: `backend/profit-api/src/main/resources/application.yml`
- Modify: `backend/profit-api/src/main/resources/application-local.yml`

- [ ] **Step 1: Adicionar deps ao profit-api/pom.xml**

Dentro de `<dependencies>`, após as deps existentes:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-batch</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-amqp</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-quartz</artifactId>
</dependency>
```

- [ ] **Step 2: Adicionar configuração ao application.yml**

Adicionar ao final do arquivo:

```yaml
spring:
  batch:
    job:
      enabled: false
    jdbc:
      initialize-schema: always
  rabbitmq:
    host: ${RABBITMQ_HOST:localhost}
    port: ${RABBITMQ_PORT:5672}
    username: ${RABBITMQ_USER:guest}
    password: ${RABBITMQ_PASS:guest}
    virtual-host: /
  quartz:
    job-store-type: memory
    properties:
      org.quartz.threadPool.threadCount: 4
```

- [ ] **Step 3: Adicionar ao application-local.yml**

```yaml
logging:
  level:
    com.profitoptimizer: DEBUG
    org.flywaydb: INFO
    org.springframework.batch: INFO
```

- [ ] **Step 4: Verificar compilação**

```bash
cd backend && ./mvnw compile -pl profit-api -am -q
```

Expected: `BUILD SUCCESS`

- [ ] **Step 5: Commit**

```bash
git add backend/profit-api/pom.xml \
        backend/profit-api/src/main/resources/application.yml \
        backend/profit-api/src/main/resources/application-local.yml
git commit -m "feat: add Spring Batch, AMQP, Quartz deps and config"
```

---

### Task 2: Flyway Migrations V005–V011

**Files:** `backend/profit-persistence/src/main/resources/db/migration/V005` a `V011`

- [ ] **Step 1: Criar V005__create_integrations.sql**

```sql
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
    USING (org_id = current_setting('app.current_org_id', TRUE)::BIGINT);
```

- [ ] **Step 2: Criar V006__create_catalog.sql**

```sql
CREATE TABLE stores (
    id                BIGSERIAL PRIMARY KEY,
    org_id            BIGINT NOT NULL REFERENCES organizations(id),
    integration_id    BIGINT REFERENCES integrations(id),
    external_store_id VARCHAR(255),
    domain            VARCHAR(255),
    currency          VARCHAR(10) NOT NULL DEFAULT 'BRL',
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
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
    USING (store_id IN (
        SELECT id FROM stores WHERE org_id = current_setting('app.current_org_id', TRUE)::BIGINT));
CREATE POLICY variants_tenant ON product_variants
    USING (product_id IN (
        SELECT p.id FROM products p JOIN stores s ON p.store_id = s.id
        WHERE s.org_id = current_setting('app.current_org_id', TRUE)::BIGINT));
```

- [ ] **Step 3: Criar V007__create_costs_rules.sql**

```sql
CREATE TABLE product_costs (
    id             BIGSERIAL PRIMARY KEY,
    variant_id     BIGINT NOT NULL REFERENCES product_variants(id),
    effective_from DATE NOT NULL,
    cost_unit      NUMERIC(14,2) NOT NULL,
    source         VARCHAR(30) NOT NULL DEFAULT 'shopify'
);
CREATE TABLE product_fees (
    id               BIGSERIAL PRIMARY KEY,
    org_id           BIGINT NOT NULL REFERENCES organizations(id),
    gateway_fee_pct  NUMERIC(5,4) NOT NULL DEFAULT 0.0300,
    platform_fee_pct NUMERIC(5,4) NOT NULL DEFAULT 0.0200,
    effective_from   DATE NOT NULL
);
CREATE TABLE tax_rules (
    id             BIGSERIAL PRIMARY KEY,
    org_id         BIGINT NOT NULL REFERENCES organizations(id),
    regime         VARCHAR(50) NOT NULL DEFAULT 'simples_nacional',
    aliquota_pct   NUMERIC(5,4) NOT NULL DEFAULT 0.0800,
    effective_from DATE NOT NULL
);
```

- [ ] **Step 4: Criar V008__create_ads_structure.sql**

```sql
CREATE TABLE ads_accounts (
    id             BIGSERIAL PRIMARY KEY,
    integration_id BIGINT REFERENCES integrations(id),
    customer_id    VARCHAR(50) NOT NULL
);
CREATE TABLE ads_campaigns (
    id             BIGSERIAL PRIMARY KEY,
    ads_account_id BIGINT NOT NULL REFERENCES ads_accounts(id),
    external_id    VARCHAR(100),
    name           VARCHAR(500),
    channel_type   VARCHAR(50),
    status         VARCHAR(30),
    budget_micros  BIGINT
);
CREATE TABLE sku_external_mapping (
    id              BIGSERIAL PRIMARY KEY,
    variant_id      BIGINT NOT NULL REFERENCES product_variants(id),
    external_system VARCHAR(50) NOT NULL,
    external_id     VARCHAR(255) NOT NULL
);
```

- [ ] **Step 5: Criar V009__create_ads_daily_metrics.sql**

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

- [ ] **Step 6: Criar V010__create_sales_order_items.sql**

```sql
CREATE TABLE sales_order_items (
    id                 BIGSERIAL,
    order_date         DATE NOT NULL,
    org_id             BIGINT NOT NULL,
    variant_id         BIGINT NOT NULL REFERENCES product_variants(id),
    qty                INT NOT NULL DEFAULT 1,
    unit_price         NUMERIC(14,2) NOT NULL,
    unit_cost_snapshot NUMERIC(14,2),
    discount           NUMERIC(14,2) NOT NULL DEFAULT 0,
    gateway_fee        NUMERIC(14,2) NOT NULL DEFAULT 0,
    tax_paid           NUMERIC(14,2) NOT NULL DEFAULT 0,
    PRIMARY KEY (order_date, id)
);
SELECT create_hypertable('sales_order_items', 'order_date');
ALTER TABLE sales_order_items ENABLE ROW LEVEL SECURITY;
CREATE POLICY sales_items_tenant ON sales_order_items
    USING (org_id = current_setting('app.current_org_id', TRUE)::BIGINT);
```

- [ ] **Step 7: Criar V011__create_profit_ledger.sql**

```sql
CREATE TABLE profit_ledger (
    day        DATE NOT NULL,
    org_id     BIGINT NOT NULL,
    variant_id BIGINT NOT NULL REFERENCES product_variants(id),
    revenue    NUMERIC(14,2) NOT NULL DEFAULT 0,
    units_sold INT NOT NULL DEFAULT 0,
    cmv        NUMERIC(14,2) NOT NULL DEFAULT 0,
    fees       NUMERIC(14,2) NOT NULL DEFAULT 0,
    taxes      NUMERIC(14,2) NOT NULL DEFAULT 0,
    ad_spend   NUMERIC(14,2) NOT NULL DEFAULT 0,
    net_profit NUMERIC(14,2) NOT NULL DEFAULT 0,
    margin_pct NUMERIC(7,4) NOT NULL DEFAULT 0,
    PRIMARY KEY (day, variant_id)
);
SELECT create_hypertable('profit_ledger', 'day');
ALTER TABLE profit_ledger ENABLE ROW LEVEL SECURITY;
CREATE POLICY profit_ledger_tenant ON profit_ledger
    USING (org_id = current_setting('app.current_org_id', TRUE)::BIGINT);
```

- [ ] **Step 8: Rodar testes do módulo para verificar migrations**

```bash
cd backend && ./mvnw test -pl profit-api -Dtest=RlsIsolationTest -q
```

Expected: `BUILD SUCCESS` (RlsIsolationTest já existente deve continuar passando com as novas tabelas).

- [ ] **Step 9: Commit**

```bash
git add backend/profit-persistence/src/main/resources/db/migration/
git commit -m "feat: Flyway V005-V011 — catalog, ads, hypertables profit_ledger"
```

---

### Task 3: Entidades JPA — Catálogo

**Files:** `entity/Integration.java`, `entity/Store.java`, `entity/Product.java`, `entity/ProductVariant.java` e seus repositórios.

- [ ] **Step 1: Criar Integration.java**

```java
package com.profitoptimizer.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "integrations")
public class Integration {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "org_id", nullable = false)
    private Long orgId;
    @Column(nullable = false, length = 50)
    private String provider;
    @Column(name = "access_token_enc")
    private String accessTokenEnc;
    @Column(name = "refresh_token_enc")
    private String refreshTokenEnc;
    @Column(name = "token_expires_at")
    private Instant tokenExpiresAt;
    @Column(name = "external_account_id")
    private String externalAccountId;
    @Column(name = "last_sync_at")
    private Instant lastSyncAt;
    @Column(nullable = false, length = 30)
    private String status = "pending";
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at")
    private Instant updatedAt;
    @PrePersist
    protected void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate
    protected void onUpdate() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
}
```

- [ ] **Step 2: Criar Store.java**

```java
package com.profitoptimizer.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "stores")
public class Store {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "org_id", nullable = false)
    private Long orgId;
    @Column(name = "integration_id")
    private Long integrationId;
    @Column(name = "external_store_id")
    private String externalStoreId;
    @Column
    private String domain;
    @Column(nullable = false, length = 10)
    private String currency = "BRL";
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
    @PrePersist
    protected void onCreate() { createdAt = Instant.now(); }

    public Long getId() { return id; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public Long getIntegrationId() { return integrationId; }
    public void setIntegrationId(Long integrationId) { this.integrationId = integrationId; }
    public String getDomain() { return domain; }
    public void setDomain(String domain) { this.domain = domain; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public Instant getCreatedAt() { return createdAt; }
}
```

- [ ] **Step 3: Criar Product.java**

```java
package com.profitoptimizer.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "products")
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "store_id", nullable = false)
    private Long storeId;
    @Column(name = "external_product_id")
    private String externalProductId;
    @Column(nullable = false, length = 500)
    private String title;
    @Column
    private String category;
    @Column(nullable = false, length = 30)
    private String status = "active";
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
    @PrePersist
    protected void onCreate() { createdAt = Instant.now(); }

    public Long getId() { return id; }
    public Long getStoreId() { return storeId; }
    public void setStoreId(Long storeId) { this.storeId = storeId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
}
```

- [ ] **Step 4: Criar ProductVariant.java**

```java
package com.profitoptimizer.persistence.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "product_variants")
public class ProductVariant {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "product_id", nullable = false)
    private Long productId;
    @Column(nullable = false, length = 255)
    private String sku;
    @Column(length = 50)
    private String gtin;
    @Column(name = "external_variant_id")
    private String externalVariantId;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal price;
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
    @PrePersist
    protected void onCreate() { createdAt = Instant.now(); }

    public Long getId() { return id; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Instant getCreatedAt() { return createdAt; }
}
```

- [ ] **Step 5: Criar repositórios do catálogo**

```java
// IntegrationRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.Integration;
import org.springframework.data.jpa.repository.JpaRepository;
public interface IntegrationRepository extends JpaRepository<Integration, Long> {}
```

```java
// StoreRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.Store;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface StoreRepository extends JpaRepository<Store, Long> {
    List<Store> findByOrgId(Long orgId);
}
```

```java
// ProductRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByStoreId(Long storeId);
}
```

```java
// ProductVariantRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {
    List<ProductVariant> findByProductId(Long productId);
}
```

- [ ] **Step 6: Adicionar `findByName` ao OrganizationRepository**

```java
// Adicionar ao OrganizationRepository existente:
import java.util.Optional;
Optional<Organization> findByName(String name);
```

- [ ] **Step 7: Verificar compilação**

```bash
cd backend && ./mvnw compile -pl profit-api -am -q
```

Expected: `BUILD SUCCESS`

- [ ] **Step 8: Commit**

```bash
git add backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/entity/Integration.java \
        backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/entity/Store.java \
        backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/entity/Product.java \
        backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/entity/ProductVariant.java \
        backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/repository/
git commit -m "feat: catalog entities and repositories (Integration, Store, Product, ProductVariant)"
```

---

### Task 4: Entidades JPA — Custos, Taxas e Ads

**Files:** `ProductCost`, `ProductFees`, `TaxRule`, `AdsAccount`, `AdsCampaign` e seus repositórios.

- [ ] **Step 1: Criar ProductCost.java**

```java
package com.profitoptimizer.persistence.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "product_costs")
public class ProductCost {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "variant_id", nullable = false)
    private Long variantId;
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;
    @Column(name = "cost_unit", nullable = false, precision = 14, scale = 2)
    private BigDecimal costUnit;
    @Column(nullable = false, length = 30)
    private String source = "shopify";

    public Long getId() { return id; }
    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
    public BigDecimal getCostUnit() { return costUnit; }
    public void setCostUnit(BigDecimal costUnit) { this.costUnit = costUnit; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
}
```

- [ ] **Step 2: Criar ProductFees.java**

```java
package com.profitoptimizer.persistence.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "product_fees")
public class ProductFees {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "org_id", nullable = false)
    private Long orgId;
    @Column(name = "gateway_fee_pct", nullable = false, precision = 5, scale = 4)
    private BigDecimal gatewayFeePct = new BigDecimal("0.0300");
    @Column(name = "platform_fee_pct", nullable = false, precision = 5, scale = 4)
    private BigDecimal platformFeePct = new BigDecimal("0.0200");
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    public Long getId() { return id; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public BigDecimal getGatewayFeePct() { return gatewayFeePct; }
    public void setGatewayFeePct(BigDecimal pct) { this.gatewayFeePct = pct; }
    public BigDecimal getPlatformFeePct() { return platformFeePct; }
    public void setPlatformFeePct(BigDecimal pct) { this.platformFeePct = pct; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate d) { this.effectiveFrom = d; }
}
```

- [ ] **Step 3: Criar TaxRule.java**

```java
package com.profitoptimizer.persistence.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "tax_rules")
public class TaxRule {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "org_id", nullable = false)
    private Long orgId;
    @Column(nullable = false, length = 50)
    private String regime = "simples_nacional";
    @Column(name = "aliquota_pct", nullable = false, precision = 5, scale = 4)
    private BigDecimal aliquotaPct = new BigDecimal("0.0800");
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    public Long getId() { return id; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public BigDecimal getAliquotaPct() { return aliquotaPct; }
    public void setAliquotaPct(BigDecimal pct) { this.aliquotaPct = pct; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate d) { this.effectiveFrom = d; }
    public String getRegime() { return regime; }
    public void setRegime(String regime) { this.regime = regime; }
}
```

- [ ] **Step 4: Criar AdsAccount.java e AdsCampaign.java**

```java
// AdsAccount.java
package com.profitoptimizer.persistence.entity;
import jakarta.persistence.*;

@Entity
@Table(name = "ads_accounts")
public class AdsAccount {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "integration_id")
    private Long integrationId;
    @Column(name = "customer_id", nullable = false, length = 50)
    private String customerId;

    public Long getId() { return id; }
    public Long getIntegrationId() { return integrationId; }
    public void setIntegrationId(Long integrationId) { this.integrationId = integrationId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
}
```

```java
// AdsCampaign.java
package com.profitoptimizer.persistence.entity;
import jakarta.persistence.*;

@Entity
@Table(name = "ads_campaigns")
public class AdsCampaign {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "ads_account_id", nullable = false)
    private Long adsAccountId;
    @Column(name = "external_id", length = 100)
    private String externalId;
    @Column(length = 500)
    private String name;
    @Column(name = "channel_type", length = 50)
    private String channelType = "SHOPPING";
    @Column(length = 30)
    private String status = "ENABLED";
    @Column(name = "budget_micros")
    private Long budgetMicros;

    public Long getId() { return id; }
    public Long getAdsAccountId() { return adsAccountId; }
    public void setAdsAccountId(Long id) { this.adsAccountId = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getBudgetMicros() { return budgetMicros; }
    public void setBudgetMicros(Long b) { this.budgetMicros = b; }
    public String getChannelType() { return channelType; }
    public void setChannelType(String t) { this.channelType = t; }
}
```

- [ ] **Step 5: Criar repositórios de custo/ads**

```java
// ProductCostRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.ProductCost;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProductCostRepository extends JpaRepository<ProductCost, Long> {}
```

```java
// ProductFeesRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.ProductFees;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface ProductFeesRepository extends JpaRepository<ProductFees, Long> {
    Optional<ProductFees> findFirstByOrgIdOrderByEffectiveFromDesc(Long orgId);
}
```

```java
// TaxRuleRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.TaxRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface TaxRuleRepository extends JpaRepository<TaxRule, Long> {
    Optional<TaxRule> findFirstByOrgIdOrderByEffectiveFromDesc(Long orgId);
}
```

```java
// AdsAccountRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.AdsAccount;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AdsAccountRepository extends JpaRepository<AdsAccount, Long> {}
```

```java
// AdsCampaignRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.AdsCampaign;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AdsCampaignRepository extends JpaRepository<AdsCampaign, Long> {
    List<AdsCampaign> findByAdsAccountId(Long adsAccountId);
}
```

- [ ] **Step 6: Compilar e commitar**

```bash
cd backend && ./mvnw compile -pl profit-api -am -q
git add backend/profit-persistence/src/main/java/
git commit -m "feat: cost, tax, ads entities and repositories"
```

---

### Task 5: Entidades JPA — Séries Temporais (Hypertables)

**Files:** `AdsDailyMetrics`, `SalesOrderItem`, `ProfitLedger` com `@IdClass` para chaves compostas.

- [ ] **Step 1: Criar AdsDailyMetricsId.java**

```java
package com.profitoptimizer.persistence.entity;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

public class AdsDailyMetricsId implements Serializable {
    private LocalDate day;
    private Long variantId;

    public AdsDailyMetricsId() {}
    public AdsDailyMetricsId(LocalDate day, Long variantId) { this.day = day; this.variantId = variantId; }

    public LocalDate getDay() { return day; }
    public void setDay(LocalDate day) { this.day = day; }
    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdsDailyMetricsId that)) return false;
        return Objects.equals(day, that.day) && Objects.equals(variantId, that.variantId);
    }
    @Override
    public int hashCode() { return Objects.hash(day, variantId); }
}
```

- [ ] **Step 2: Criar AdsDailyMetrics.java**

```java
package com.profitoptimizer.persistence.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "ads_daily_metrics")
@IdClass(AdsDailyMetricsId.class)
public class AdsDailyMetrics {
    @Id
    @Column(name = "day", nullable = false)
    private LocalDate day;
    @Id
    @Column(name = "variant_id", nullable = false)
    private Long variantId;
    @Column(name = "org_id", nullable = false)
    private Long orgId;
    @Column(name = "campaign_id")
    private Long campaignId;
    @Column(nullable = false)
    private Long impressions = 0L;
    @Column(nullable = false)
    private Long clicks = 0L;
    @Column(name = "cost_micros", nullable = false)
    private Long costMicros = 0L;

    public LocalDate getDay() { return day; }
    public void setDay(LocalDate day) { this.day = day; }
    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public Long getImpressions() { return impressions; }
    public void setImpressions(Long impressions) { this.impressions = impressions; }
    public Long getClicks() { return clicks; }
    public void setClicks(Long clicks) { this.clicks = clicks; }
    public Long getCostMicros() { return costMicros; }
    public void setCostMicros(Long costMicros) { this.costMicros = costMicros; }
}
```

- [ ] **Step 3: Criar SalesOrderItemId.java**

```java
package com.profitoptimizer.persistence.entity;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

public class SalesOrderItemId implements Serializable {
    private LocalDate orderDate;
    private Long id;

    public SalesOrderItemId() {}
    public SalesOrderItemId(LocalDate orderDate, Long id) { this.orderDate = orderDate; this.id = id; }

    public LocalDate getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDate orderDate) { this.orderDate = orderDate; }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SalesOrderItemId that)) return false;
        return Objects.equals(orderDate, that.orderDate) && Objects.equals(id, that.id);
    }
    @Override
    public int hashCode() { return Objects.hash(orderDate, id); }
}
```

- [ ] **Step 4: Criar SalesOrderItem.java**

```java
package com.profitoptimizer.persistence.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "sales_order_items")
@IdClass(SalesOrderItemId.class)
public class SalesOrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;
    @Id
    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate;
    @Column(name = "org_id", nullable = false)
    private Long orgId;
    @Column(name = "variant_id", nullable = false)
    private Long variantId;
    @Column(nullable = false)
    private Integer qty = 1;
    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice;
    @Column(name = "unit_cost_snapshot", precision = 14, scale = 2)
    private BigDecimal unitCostSnapshot;
    @Column(precision = 14, scale = 2)
    private BigDecimal discount = BigDecimal.ZERO;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDate getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDate orderDate) { this.orderDate = orderDate; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }
    public Integer getQty() { return qty; }
    public void setQty(Integer qty) { this.qty = qty; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getUnitCostSnapshot() { return unitCostSnapshot; }
    public void setUnitCostSnapshot(BigDecimal s) { this.unitCostSnapshot = s; }
    public BigDecimal getDiscount() { return discount; }
    public void setDiscount(BigDecimal discount) { this.discount = discount; }
}
```

- [ ] **Step 5: Criar ProfitLedgerId.java e ProfitLedger.java**

```java
// ProfitLedgerId.java
package com.profitoptimizer.persistence.entity;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

public class ProfitLedgerId implements Serializable {
    private LocalDate day;
    private Long variantId;
    public ProfitLedgerId() {}
    public ProfitLedgerId(LocalDate day, Long variantId) { this.day = day; this.variantId = variantId; }
    public LocalDate getDay() { return day; }
    public void setDay(LocalDate day) { this.day = day; }
    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }
    @Override
    public boolean equals(Object o) {
        if (!(o instanceof ProfitLedgerId that)) return false;
        return Objects.equals(day, that.day) && Objects.equals(variantId, that.variantId);
    }
    @Override
    public int hashCode() { return Objects.hash(day, variantId); }
}
```

```java
// ProfitLedger.java
package com.profitoptimizer.persistence.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "profit_ledger")
@IdClass(ProfitLedgerId.class)
public class ProfitLedger {
    @Id
    @Column(name = "day", nullable = false)
    private LocalDate day;
    @Id
    @Column(name = "variant_id", nullable = false)
    private Long variantId;
    @Column(name = "org_id", nullable = false)
    private Long orgId;
    @Column(precision = 14, scale = 2)
    private BigDecimal revenue = BigDecimal.ZERO;
    @Column(name = "units_sold")
    private Integer unitsSold = 0;
    @Column(precision = 14, scale = 2)
    private BigDecimal cmv = BigDecimal.ZERO;
    @Column(precision = 14, scale = 2)
    private BigDecimal fees = BigDecimal.ZERO;
    @Column(precision = 14, scale = 2)
    private BigDecimal taxes = BigDecimal.ZERO;
    @Column(name = "ad_spend", precision = 14, scale = 2)
    private BigDecimal adSpend = BigDecimal.ZERO;
    @Column(name = "net_profit", precision = 14, scale = 2)
    private BigDecimal netProfit = BigDecimal.ZERO;
    @Column(name = "margin_pct", precision = 7, scale = 4)
    private BigDecimal marginPct = BigDecimal.ZERO;

    public LocalDate getDay() { return day; }
    public void setDay(LocalDate day) { this.day = day; }
    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public BigDecimal getRevenue() { return revenue; }
    public void setRevenue(BigDecimal revenue) { this.revenue = revenue; }
    public Integer getUnitsSold() { return unitsSold; }
    public void setUnitsSold(Integer unitsSold) { this.unitsSold = unitsSold; }
    public BigDecimal getCmv() { return cmv; }
    public void setCmv(BigDecimal cmv) { this.cmv = cmv; }
    public BigDecimal getFees() { return fees; }
    public void setFees(BigDecimal fees) { this.fees = fees; }
    public BigDecimal getTaxes() { return taxes; }
    public void setTaxes(BigDecimal taxes) { this.taxes = taxes; }
    public BigDecimal getAdSpend() { return adSpend; }
    public void setAdSpend(BigDecimal adSpend) { this.adSpend = adSpend; }
    public BigDecimal getNetProfit() { return netProfit; }
    public void setNetProfit(BigDecimal netProfit) { this.netProfit = netProfit; }
    public BigDecimal getMarginPct() { return marginPct; }
    public void setMarginPct(BigDecimal marginPct) { this.marginPct = marginPct; }
}
```

- [ ] **Step 6: Criar repositórios das séries temporais**

```java
// AdsDailyMetricsRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.AdsDailyMetrics;
import com.profitoptimizer.persistence.entity.AdsDailyMetricsId;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AdsDailyMetricsRepository extends JpaRepository<AdsDailyMetrics, AdsDailyMetricsId> {}
```

```java
// SalesOrderItemRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.SalesOrderItem;
import com.profitoptimizer.persistence.entity.SalesOrderItemId;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SalesOrderItemRepository extends JpaRepository<SalesOrderItem, SalesOrderItemId> {}
```

```java
// ProfitLedgerRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.ProfitLedger;
import com.profitoptimizer.persistence.entity.ProfitLedgerId;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProfitLedgerRepository extends JpaRepository<ProfitLedger, ProfitLedgerId> {}
```

- [ ] **Step 7: Compilar e commitar**

```bash
cd backend && ./mvnw compile -pl profit-api -am -q
git add backend/profit-persistence/src/main/java/
git commit -m "feat: time-series entities with @IdClass (AdsDailyMetrics, SalesOrderItem, ProfitLedger)"
```

---

### Task 6: RabbitMQ Config + No-op Listeners

**Files:** `config/RabbitConfig.java`, `listener/NoOpMessageListener.java`

- [ ] **Step 1: Criar RabbitConfig.java**

```java
package com.profitoptimizer.api.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String ADS_SYNC      = "ads.sync";
    public static final String STORE_SYNC    = "store.sync";
    public static final String PROFIT_CALC   = "profit.calc";
    public static final String AI_ANALYZE    = "ai.analyze";

    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }

    @Bean public Queue adsSyncQueue()    { return new Queue(ADS_SYNC,    true); }
    @Bean public Queue storeSyncQueue()  { return new Queue(STORE_SYNC,  true); }
    @Bean public Queue profitCalcQueue() { return new Queue(PROFIT_CALC, true); }
    @Bean public Queue aiAnalyzeQueue()  { return new Queue(AI_ANALYZE,  true); }
}
```

- [ ] **Step 2: Criar NoOpMessageListener.java**

```java
package com.profitoptimizer.api.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class NoOpMessageListener {

    private static final Logger log = LoggerFactory.getLogger(NoOpMessageListener.class);

    @RabbitListener(queues = "ads.sync")
    public void onAdsSync(String message) { log.debug("ads.sync received (no-op): {}", message); }

    @RabbitListener(queues = "store.sync")
    public void onStoreSync(String message) { log.debug("store.sync received (no-op): {}", message); }

    @RabbitListener(queues = "profit.calc")
    public void onProfitCalc(String message) { log.debug("profit.calc received (no-op): {}", message); }

    @RabbitListener(queues = "ai.analyze")
    public void onAiAnalyze(String message) { log.debug("ai.analyze received (no-op): {}", message); }
}
```

- [ ] **Step 3: Compilar**

```bash
cd backend && ./mvnw compile -pl profit-api -am -q
```

Expected: `BUILD SUCCESS`

- [ ] **Step 4: Commit**

```bash
git add backend/profit-api/src/main/java/com/profitoptimizer/api/config/RabbitConfig.java \
        backend/profit-api/src/main/java/com/profitoptimizer/api/listener/NoOpMessageListener.java
git commit -m "feat: RabbitMQ config with declared queues and no-op listeners"
```

---

### Task 7: MockSeedService

Popula org demo + 5 produtos + 10 variantes + 90 dias de `ads_daily_metrics` e `sales_order_items`. Variantes dos produtos 4 e 5 (índices 7-9) são intencionalmente deficitárias.

**File:** `service/MockSeedService.java`

- [ ] **Step 1: Criar MockSeedService.java**

```java
package com.profitoptimizer.api.service;

import com.profitoptimizer.persistence.entity.*;
import com.profitoptimizer.persistence.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Service
public class MockSeedService {

    private static final Logger log = LoggerFactory.getLogger(MockSeedService.class);
    private static final long SEED = 42L;

    private final OrganizationRepository orgRepo;
    private final UserRepository userRepo;
    private final OrganizationMemberRepository memberRepo;
    private final IntegrationRepository integrationRepo;
    private final StoreRepository storeRepo;
    private final ProductRepository productRepo;
    private final ProductVariantRepository variantRepo;
    private final ProductCostRepository costRepo;
    private final ProductFeesRepository feesRepo;
    private final TaxRuleRepository taxRepo;
    private final AdsAccountRepository adsAccountRepo;
    private final AdsCampaignRepository campaignRepo;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;

    public MockSeedService(OrganizationRepository orgRepo,
                           UserRepository userRepo,
                           OrganizationMemberRepository memberRepo,
                           IntegrationRepository integrationRepo,
                           StoreRepository storeRepo,
                           ProductRepository productRepo,
                           ProductVariantRepository variantRepo,
                           ProductCostRepository costRepo,
                           ProductFeesRepository feesRepo,
                           TaxRuleRepository taxRepo,
                           AdsAccountRepository adsAccountRepo,
                           AdsCampaignRepository campaignRepo,
                           JdbcTemplate jdbc,
                           PasswordEncoder encoder) {
        this.orgRepo = orgRepo;
        this.userRepo = userRepo;
        this.memberRepo = memberRepo;
        this.integrationRepo = integrationRepo;
        this.storeRepo = storeRepo;
        this.productRepo = productRepo;
        this.variantRepo = variantRepo;
        this.costRepo = costRepo;
        this.feesRepo = feesRepo;
        this.taxRepo = taxRepo;
        this.adsAccountRepo = adsAccountRepo;
        this.campaignRepo = campaignRepo;
        this.jdbc = jdbc;
        this.encoder = encoder;
    }

    @Transactional
    public Long ensureDemoOrg() {
        return orgRepo.findByName("Demo Organization")
            .map(Organization::getId)
            .orElseGet(() -> {
                Organization org = new Organization();
                org.setName("Demo Organization");
                org.setPlanTier("starter");
                Organization saved = orgRepo.save(org);

                User user = new User();
                user.setEmail("demo@profitoptimizer.com");
                user.setPasswordHash(encoder.encode("Demo@1234"));
                user.setName("Demo User");
                User savedUser = userRepo.save(user);

                OrganizationMember member = new OrganizationMember();
                member.setOrgId(saved.getId());
                member.setUserId(savedUser.getId());
                member.setRole("OWNER");
                memberRepo.save(member);

                log.info("Created demo org id={}, user=demo@profitoptimizer.com / Demo@1234", saved.getId());
                return saved.getId();
            });
    }

    public boolean isAlreadySeeded(Long orgId) {
        Integer count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM sales_order_items WHERE org_id = ?",
            Integer.class, orgId);
        return count != null && count > 0;
    }

    @Transactional
    public void seed(Long orgId) {
        log.info("Seeding mock data for org={}", orgId);
        Random rng = new Random(SEED);
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(89);

        // Integration + store
        Integration integration = new Integration();
        integration.setOrgId(orgId);
        integration.setProvider("mock");
        integration.setStatus("active");
        Integration savedIntegration = integrationRepo.save(integration);

        Store store = new Store();
        store.setOrgId(orgId);
        store.setIntegrationId(savedIntegration.getId());
        store.setDomain("demo-store.myshopify.com");
        Store savedStore = storeRepo.save(store);

        // Fees + tax
        ProductFees fees = new ProductFees();
        fees.setOrgId(orgId);
        fees.setGatewayFeePct(new BigDecimal("0.0300"));
        fees.setPlatformFeePct(new BigDecimal("0.0200"));
        fees.setEffectiveFrom(startDate.minusDays(1));
        feesRepo.save(fees);

        TaxRule tax = new TaxRule();
        tax.setOrgId(orgId);
        tax.setAliquotaPct(new BigDecimal("0.0800"));
        tax.setEffectiveFrom(startDate.minusDays(1));
        taxRepo.save(tax);

        // Ads account
        AdsAccount adsAccount = new AdsAccount();
        adsAccount.setIntegrationId(savedIntegration.getId());
        adsAccount.setCustomerId("123-456-7890");
        AdsAccount savedAdsAccount = adsAccountRepo.save(adsAccount);

        // Products data: title, category, price, cost_pct, isLoss
        Object[][] products = {
            {"Camiseta Premium Algodão", "Vestuário",     89.90,  0.35, false},
            {"Tênis Running Pro",        "Calçados",     349.90,  0.40, false},
            {"Mochila Urbana 30L",       "Acessórios",   199.90,  0.38, false},
            {"Fone Bluetooth ANC",       "Eletrônicos",  499.90,  0.45, false},
            {"Whey Protein 1kg",         "Suplementos",   89.90,  0.90, true},
        };

        List<Long> variantIds = new ArrayList<>();

        for (Object[] pd : products) {
            String title    = (String) pd[0];
            String category = (String) pd[1];
            double price    = (Double) pd[2];
            double costPct  = (Double) pd[3];
            boolean isLoss  = (Boolean) pd[4];

            Product product = new Product();
            product.setStoreId(savedStore.getId());
            product.setTitle(title);
            product.setCategory(category);
            Product savedProduct = productRepo.save(product);

            AdsCampaign campaign = new AdsCampaign();
            campaign.setAdsAccountId(savedAdsAccount.getId());
            campaign.setName("Shopping — " + title);
            campaign.setBudgetMicros(50_000_000L);
            AdsCampaign savedCampaign = campaignRepo.save(campaign);

            // 2 variants per product
            for (int v = 1; v <= 2; v++) {
                String[] sizes = {"P", "M", "G", "GG", "Único"};
                String size = (v == 1) ? sizes[0] : sizes[1];

                ProductVariant variant = new ProductVariant();
                variant.setProductId(savedProduct.getId());
                variant.setSku(title.substring(0, 3).toUpperCase().replace(" ", "") + "-" + size);
                variant.setPrice(BigDecimal.valueOf(price));
                ProductVariant savedVariant = variantRepo.save(variant);

                ProductCost cost = new ProductCost();
                cost.setVariantId(savedVariant.getId());
                cost.setEffectiveFrom(startDate.minusDays(1));
                cost.setCostUnit(BigDecimal.valueOf(price * costPct).setScale(2, java.math.RoundingMode.HALF_UP));
                cost.setSource("mock");
                costRepo.save(cost);

                variantIds.add(savedVariant.getId());

                // Seed 90 days of ads + sales
                for (int d = 0; d < 90; d++) {
                    LocalDate day = startDate.plusDays(d);

                    // ads_daily_metrics — insert via jdbc (bypass composite-key JPA complexity)
                    long costMicros;
                    if (isLoss) {
                        costMicros = (long)((120_000 + rng.nextInt(60_000)) * 1000L);
                    } else {
                        costMicros = (long)((30_000 + rng.nextInt(120_000)) * 1000L);
                    }
                    jdbc.update("""
                        INSERT INTO ads_daily_metrics
                            (day, org_id, campaign_id, variant_id, impressions, clicks, cost_micros)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        ON CONFLICT (day, variant_id) DO NOTHING
                        """,
                        day, orgId, savedCampaign.getId(), savedVariant.getId(),
                        1000 + rng.nextInt(9000),
                        10 + rng.nextInt(200),
                        costMicros);

                    // sales_order_items — insert via jdbc
                    int salesCount = isLoss ? 1 + rng.nextInt(2) : 2 + rng.nextInt(7);
                    for (int s = 0; s < salesCount; s++) {
                        int qty = 1 + rng.nextInt(3);
                        jdbc.update("""
                            INSERT INTO sales_order_items
                                (order_date, org_id, variant_id, qty, unit_price, unit_cost_snapshot, discount)
                            VALUES (?, ?, ?, ?, ?, ?, ?)
                            """,
                            day, orgId, savedVariant.getId(),
                            qty,
                            price,
                            price * costPct,
                            0.0);
                    }
                }
            }
        }

        log.info("Mock seed complete: {} variants, 90 days each", variantIds.size());
    }
}
```

- [ ] **Step 2: Compilar**

```bash
cd backend && ./mvnw compile -pl profit-api -am -q
```

Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add backend/profit-api/src/main/java/com/profitoptimizer/api/service/MockSeedService.java
git commit -m "feat: MockSeedService — demo org + 5 products + 90 days of ads/sales data"
```

---

### Task 8: ProfitCalculationService + Spring Batch DailyProfitJob

**Files:** `service/ProfitCalculationService.java`, `config/BatchConfig.java`, `config/MockSeedRunner.java`

- [ ] **Step 1: Criar ProfitCalculationService.java**

```java
package com.profitoptimizer.api.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class ProfitCalculationService {

    private static final Logger log = LoggerFactory.getLogger(ProfitCalculationService.class);

    private final NamedParameterJdbcTemplate namedJdbc;
    private final ProductFeesRepository feesRepo;
    private final TaxRuleRepository taxRepo;

    public ProfitCalculationService(NamedParameterJdbcTemplate namedJdbc,
                                    ProductFeesRepository feesRepo,
                                    TaxRuleRepository taxRepo) {
        this.namedJdbc = namedJdbc;
        this.feesRepo = feesRepo;
        this.taxRepo = taxRepo;
    }

    @Transactional
    public void recalculate(Long orgId, LocalDate startDate, LocalDate endDate) {
        log.info("Calculating profit for org={} from {} to {}", orgId, startDate, endDate);

        BigDecimal feePct = feesRepo.findFirstByOrgIdOrderByEffectiveFromDesc(orgId)
            .map(f -> f.getGatewayFeePct().add(f.getPlatformFeePct()))
            .orElse(new BigDecimal("0.05"));

        BigDecimal taxPct = taxRepo.findFirstByOrgIdOrderByEffectiveFromDesc(orgId)
            .map(t -> t.getAliquotaPct())
            .orElse(new BigDecimal("0.08"));

        String sql = """
            INSERT INTO profit_ledger
                (day, org_id, variant_id, revenue, units_sold, cmv, fees, taxes, ad_spend, net_profit, margin_pct)
            SELECT
                soi.order_date                                                              AS day,
                :orgId                                                                      AS org_id,
                soi.variant_id,
                SUM(soi.unit_price * soi.qty - soi.discount)                              AS revenue,
                SUM(soi.qty)                                                               AS units_sold,
                SUM(COALESCE(pc.cost_unit, 0) * soi.qty)                                 AS cmv,
                SUM(soi.unit_price * soi.qty - soi.discount) * :feePct                   AS fees,
                SUM(soi.unit_price * soi.qty - soi.discount) * :taxPct                   AS taxes,
                COALESCE(adm.ad_spend_sum, 0)                                             AS ad_spend,
                SUM(soi.unit_price * soi.qty - soi.discount)
                    - SUM(COALESCE(pc.cost_unit, 0) * soi.qty)
                    - SUM(soi.unit_price * soi.qty - soi.discount) * :feePct
                    - SUM(soi.unit_price * soi.qty - soi.discount) * :taxPct
                    - COALESCE(adm.ad_spend_sum, 0)                                       AS net_profit,
                CASE WHEN SUM(soi.unit_price * soi.qty - soi.discount) = 0 THEN 0
                     ELSE ROUND(
                         (SUM(soi.unit_price * soi.qty - soi.discount)
                          - SUM(COALESCE(pc.cost_unit, 0) * soi.qty)
                          - SUM(soi.unit_price * soi.qty - soi.discount) * :feePct
                          - SUM(soi.unit_price * soi.qty - soi.discount) * :taxPct
                          - COALESCE(adm.ad_spend_sum, 0))
                         / SUM(soi.unit_price * soi.qty - soi.discount) * 100, 4)
                END                                                                        AS margin_pct
            FROM sales_order_items soi
            LEFT JOIN LATERAL (
                SELECT cost_unit FROM product_costs
                WHERE variant_id = soi.variant_id AND effective_from <= soi.order_date
                ORDER BY effective_from DESC LIMIT 1
            ) pc ON TRUE
            LEFT JOIN LATERAL (
                SELECT SUM(cost_micros) / 1000000.0 AS ad_spend_sum
                FROM ads_daily_metrics
                WHERE variant_id = soi.variant_id AND day = soi.order_date
            ) adm ON TRUE
            WHERE soi.org_id = :orgId
              AND soi.order_date BETWEEN :startDate AND :endDate
            GROUP BY soi.order_date, soi.variant_id, adm.ad_spend_sum
            ON CONFLICT (day, variant_id) DO UPDATE SET
                revenue    = EXCLUDED.revenue,
                units_sold = EXCLUDED.units_sold,
                cmv        = EXCLUDED.cmv,
                fees       = EXCLUDED.fees,
                taxes      = EXCLUDED.taxes,
                ad_spend   = EXCLUDED.ad_spend,
                net_profit = EXCLUDED.net_profit,
                margin_pct = EXCLUDED.margin_pct
            """;

        var params = new MapSqlParameterSource()
            .addValue("orgId", orgId)
            .addValue("feePct", feePct)
            .addValue("taxPct", taxPct)
            .addValue("startDate", startDate)
            .addValue("endDate", endDate);

        int rows = namedJdbc.update(sql, params);
        log.info("profit_ledger UPSERT: {} rows for org={}", rows, orgId);
    }
}
```

- [ ] **Step 2: Adicionar import de ProductFeesRepository e TaxRuleRepository no ProfitCalculationService**

Verificar que o arquivo importa corretamente:

```java
import com.profitoptimizer.persistence.repository.ProductFeesRepository;
import com.profitoptimizer.persistence.repository.TaxRuleRepository;
```

- [ ] **Step 3: Criar BatchConfig.java**

```java
package com.profitoptimizer.api.config;

import com.profitoptimizer.api.service.MockSeedService;
import com.profitoptimizer.api.service.ProfitCalculationService;
import com.profitoptimizer.shared.TenantContextHolder;
import org.springframework.batch.core.*;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.LocalDate;

@Configuration
public class BatchConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final MockSeedService mockSeedService;
    private final ProfitCalculationService profitCalcService;

    public BatchConfig(JobRepository jobRepository,
                       PlatformTransactionManager transactionManager,
                       MockSeedService mockSeedService,
                       ProfitCalculationService profitCalcService) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
        this.mockSeedService = mockSeedService;
        this.profitCalcService = profitCalcService;
    }

    @Bean
    public Job dailyProfitJob() {
        return new JobBuilder("dailyProfitJob", jobRepository)
            .start(mockSeedStep())
            .next(profitCalcStep())
            .build();
    }

    @Bean
    public Step mockSeedStep() {
        return new StepBuilder("mockSeedStep", jobRepository)
            .tasklet((contribution, chunkContext) -> {
                Long orgId = chunkContext.getStepContext()
                    .getJobParameters().getLong("orgId");
                TenantContextHolder.set(orgId);
                if (!mockSeedService.isAlreadySeeded(orgId)) {
                    mockSeedService.seed(orgId);
                }
                return RepeatStatus.FINISHED;
            }, transactionManager)
            .build();
    }

    @Bean
    public Step profitCalcStep() {
        return new StepBuilder("profitCalcStep", jobRepository)
            .tasklet((contribution, chunkContext) -> {
                Long orgId = chunkContext.getStepContext()
                    .getJobParameters().getLong("orgId");
                TenantContextHolder.set(orgId);
                LocalDate end = LocalDate.now();
                LocalDate start = end.minusDays(89);
                profitCalcService.recalculate(orgId, start, end);
                return RepeatStatus.FINISHED;
            }, transactionManager)
            .build();
    }
}
```

- [ ] **Step 4: Criar MockSeedRunner.java**

```java
package com.profitoptimizer.api.config;

import com.profitoptimizer.api.service.MockSeedService;
import com.profitoptimizer.shared.TenantContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.*;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobExecutionAlreadyRunningException;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("local")
public class MockSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MockSeedRunner.class);

    private final JobLauncher jobLauncher;
    private final Job dailyProfitJob;
    private final MockSeedService mockSeedService;

    public MockSeedRunner(JobLauncher jobLauncher, Job dailyProfitJob, MockSeedService mockSeedService) {
        this.jobLauncher = jobLauncher;
        this.dailyProfitJob = dailyProfitJob;
        this.mockSeedService = mockSeedService;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Long orgId = mockSeedService.ensureDemoOrg();
        TenantContextHolder.set(orgId);
        try {
            JobParameters params = new JobParametersBuilder()
                .addLong("orgId", orgId)
                .addLong("run", System.currentTimeMillis())
                .toJobParameters();
            JobExecution execution = jobLauncher.run(dailyProfitJob, params);
            log.info("DailyProfitJob finished with status: {}", execution.getStatus());
        } catch (JobExecutionAlreadyRunningException e) {
            log.info("DailyProfitJob already running, skipping.");
        } finally {
            TenantContextHolder.clear();
        }
    }
}
```

- [ ] **Step 5: Compilar**

```bash
cd backend && ./mvnw compile -pl profit-api -am -q
```

Expected: `BUILD SUCCESS`

- [ ] **Step 6: Escrever teste de integração do pipeline**

```java
// backend/profit-api/src/test/java/com/profitoptimizer/api/Phase1IntegrationTest.java
package com.profitoptimizer.api;

import com.profitoptimizer.api.service.MockSeedService;
import com.profitoptimizer.api.service.ProfitCalculationService;
import com.profitoptimizer.shared.TenantContextHolder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class Phase1IntegrationTest extends BaseIntegrationTest {

    @Autowired MockSeedService mockSeedService;
    @Autowired ProfitCalculationService profitCalcService;
    @Autowired JdbcTemplate jdbc;

    @Test
    void seedAndCalculateProducesLedgerEntries() {
        Long orgId = mockSeedService.ensureDemoOrg();
        TenantContextHolder.set(orgId);
        try {
            if (!mockSeedService.isAlreadySeeded(orgId)) {
                mockSeedService.seed(orgId);
            }
            LocalDate end = LocalDate.now();
            LocalDate start = end.minusDays(89);
            profitCalcService.recalculate(orgId, start, end);

            Integer ledgerCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM profit_ledger WHERE org_id = ?", Integer.class, orgId);
            assertThat(ledgerCount).isGreaterThanOrEqualTo(900);

            Integer lossCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM profit_ledger WHERE org_id = ? AND net_profit < 0",
                Integer.class, orgId);
            assertThat(lossCount).isGreaterThan(0);
        } finally {
            TenantContextHolder.clear();
        }
    }
}
```

- [ ] **Step 7: Rodar o teste**

```bash
cd backend && ./mvnw test -pl profit-api -Dtest=Phase1IntegrationTest -q
```

Expected: `BUILD SUCCESS`, 1 test PASSED.

- [ ] **Step 8: Commit**

```bash
git add backend/profit-api/src/main/java/com/profitoptimizer/api/service/ProfitCalculationService.java \
        backend/profit-api/src/main/java/com/profitoptimizer/api/config/BatchConfig.java \
        backend/profit-api/src/main/java/com/profitoptimizer/api/config/MockSeedRunner.java \
        backend/profit-api/src/test/java/com/profitoptimizer/api/Phase1IntegrationTest.java
git commit -m "feat: ProfitCalculationService, Spring Batch DailyProfitJob, MockSeedRunner"
```

---

### Task 9: Dashboard REST — DTOs, Service e Controller

**Files:** `dto/KpiResponse.java`, `dto/ChartPointResponse.java`, `service/DashboardService.java`, `controller/DashboardController.java`

- [ ] **Step 1: Criar DTOs**

```java
// KpiResponse.java
package com.profitoptimizer.api.dto;
import java.math.BigDecimal;

public record KpiResponse(
    BigDecimal netProfit,
    BigDecimal netProfitDeltaPct,
    BigDecimal avgMargin,
    BigDecimal avgMarginDeltaPp,
    BigDecimal adSpend,
    BigDecimal realRoas,
    long skuCount,
    long skusWithNegativeProfit
) {}
```

```java
// ChartPointResponse.java
package com.profitoptimizer.api.dto;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ChartPointResponse(LocalDate day, BigDecimal netProfit, BigDecimal adSpend) {}
```

- [ ] **Step 2: Criar DashboardService.java**

```java
package com.profitoptimizer.api.service;

import com.profitoptimizer.api.dto.ChartPointResponse;
import com.profitoptimizer.api.dto.KpiResponse;
import com.profitoptimizer.shared.TenantContextHolder;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final NamedParameterJdbcTemplate namedJdbc;

    public DashboardService(NamedParameterJdbcTemplate namedJdbc) {
        this.namedJdbc = namedJdbc;
    }

    @Transactional(readOnly = true)
    public KpiResponse getKpis(int days) {
        Long orgId = TenantContextHolder.get();
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1);
        LocalDate prevEnd = start.minusDays(1);
        LocalDate prevStart = prevEnd.minusDays(days - 1);

        var params = new MapSqlParameterSource()
            .addValue("orgId", orgId)
            .addValue("start", start)
            .addValue("end", end);

        Map<String, Object> cur = namedJdbc.queryForMap("""
            SELECT
                COALESCE(SUM(net_profit), 0)                                          AS net_profit,
                COALESCE(SUM(ad_spend), 0)                                            AS ad_spend,
                COALESCE(SUM(revenue), 0)                                             AS revenue,
                CASE WHEN COALESCE(SUM(revenue), 0) = 0 THEN 0
                     ELSE ROUND(SUM(net_profit) / SUM(revenue) * 100, 2) END          AS avg_margin,
                COUNT(DISTINCT variant_id)                                             AS sku_count,
                COUNT(DISTINCT CASE WHEN net_profit < 0 THEN variant_id END)          AS loss_skus
            FROM profit_ledger
            WHERE org_id = :orgId AND day BETWEEN :start AND :end
            """, params);

        var prevParams = new MapSqlParameterSource()
            .addValue("orgId", orgId)
            .addValue("start", prevStart)
            .addValue("end", prevEnd);

        Map<String, Object> prev = namedJdbc.queryForMap("""
            SELECT
                COALESCE(SUM(net_profit), 0) AS net_profit,
                COALESCE(SUM(revenue), 0)    AS revenue,
                CASE WHEN COALESCE(SUM(revenue), 0) = 0 THEN 0
                     ELSE ROUND(SUM(net_profit) / SUM(revenue) * 100, 2) END AS avg_margin
            FROM profit_ledger
            WHERE org_id = :orgId AND day BETWEEN :start AND :end
            """, prevParams);

        BigDecimal curProfit  = toBD(cur.get("net_profit"));
        BigDecimal prevProfit = toBD(prev.get("net_profit"));
        BigDecimal curRevenue = toBD(cur.get("revenue"));
        BigDecimal curAdSpend = toBD(cur.get("ad_spend"));
        BigDecimal curMargin  = toBD(cur.get("avg_margin"));
        BigDecimal prevMargin = toBD(prev.get("avg_margin"));

        BigDecimal profitDelta = prevProfit.compareTo(BigDecimal.ZERO) == 0
            ? BigDecimal.ZERO
            : curProfit.subtract(prevProfit)
                .divide(prevProfit.abs(), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));

        BigDecimal marginDelta = curMargin.subtract(prevMargin).setScale(2, RoundingMode.HALF_UP);

        BigDecimal realRoas = curAdSpend.compareTo(BigDecimal.ZERO) == 0
            ? BigDecimal.ZERO
            : curRevenue.divide(curAdSpend, 2, RoundingMode.HALF_UP);

        return new KpiResponse(
            curProfit.setScale(2, RoundingMode.HALF_UP),
            profitDelta.setScale(2, RoundingMode.HALF_UP),
            curMargin,
            marginDelta,
            curAdSpend.setScale(2, RoundingMode.HALF_UP),
            realRoas,
            toLong(cur.get("sku_count")),
            toLong(cur.get("loss_skus"))
        );
    }

    @Transactional(readOnly = true)
    public List<ChartPointResponse> getChart(int days) {
        Long orgId = TenantContextHolder.get();
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1);

        return namedJdbc.query("""
            SELECT day,
                   SUM(net_profit) AS net_profit,
                   SUM(ad_spend)   AS ad_spend
            FROM profit_ledger
            WHERE org_id = :orgId AND day BETWEEN :start AND :end
            GROUP BY day
            ORDER BY day
            """,
            new MapSqlParameterSource()
                .addValue("orgId", orgId)
                .addValue("start", start)
                .addValue("end", end),
            (rs, row) -> new ChartPointResponse(
                rs.getObject("day", LocalDate.class),
                rs.getBigDecimal("net_profit"),
                rs.getBigDecimal("ad_spend")
            ));
    }

    private BigDecimal toBD(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal bd) return bd;
        return new BigDecimal(o.toString());
    }

    private long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Long l) return l;
        if (o instanceof Number n) return n.longValue();
        return Long.parseLong(o.toString());
    }
}
```

- [ ] **Step 3: Criar DashboardController.java**

```java
package com.profitoptimizer.api.controller;

import com.profitoptimizer.api.dto.ChartPointResponse;
import com.profitoptimizer.api.dto.KpiResponse;
import com.profitoptimizer.api.service.DashboardService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/kpis")
    public KpiResponse kpis(@RequestParam(defaultValue = "30") int days) {
        return dashboardService.getKpis(days);
    }

    @GetMapping("/chart")
    public List<ChartPointResponse> chart(@RequestParam(defaultValue = "30") int days) {
        return dashboardService.getChart(days);
    }
}
```

- [ ] **Step 4: Adicionar `/api/dashboard/**` ao SecurityConfig como rota protegida**

Verificar em `SecurityConfig.java` que `/api/auth/**` continua público mas todas as outras rotas exigem autenticação. Se já estiver configurado como `.anyRequest().authenticated()`, nada precisa mudar.

- [ ] **Step 5: Compilar**

```bash
cd backend && ./mvnw compile -pl profit-api -am -q
```

Expected: `BUILD SUCCESS`

- [ ] **Step 6: Commit**

```bash
git add backend/profit-api/src/main/java/com/profitoptimizer/api/dto/ \
        backend/profit-api/src/main/java/com/profitoptimizer/api/service/DashboardService.java \
        backend/profit-api/src/main/java/com/profitoptimizer/api/controller/DashboardController.java
git commit -m "feat: DashboardController with /kpis and /chart endpoints"
```

---

### Task 10: SKU REST + Insights Stub

**Files:** `dto/SkuProfitResponse.java`, `service/SkuService.java`, `controller/SkuController.java`, `controller/InsightController.java`

- [ ] **Step 1: Criar SkuProfitResponse.java**

```java
package com.profitoptimizer.api.dto;
import java.math.BigDecimal;

public record SkuProfitResponse(
    Long variantId,
    String productTitle,
    String sku,
    BigDecimal revenue,
    int unitsSold,
    BigDecimal cmv,
    BigDecimal fees,
    BigDecimal taxes,
    BigDecimal adSpend,
    BigDecimal netProfit,
    BigDecimal marginPct
) {}
```

- [ ] **Step 2: Criar SkuService.java**

```java
package com.profitoptimizer.api.service;

import com.profitoptimizer.api.dto.SkuProfitResponse;
import com.profitoptimizer.shared.TenantContextHolder;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class SkuService {

    private final NamedParameterJdbcTemplate namedJdbc;

    public SkuService(NamedParameterJdbcTemplate namedJdbc) {
        this.namedJdbc = namedJdbc;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getSkuProfit(int days, int page, int size,
                                            String sortBy, String filter) {
        Long orgId = TenantContextHolder.get();
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1);

        String filterClause = switch (filter) {
            case "profitable" -> "AND SUM(pl.net_profit) > 0";
            case "loss"       -> "AND SUM(pl.net_profit) < 0";
            case "no_data"    -> "AND COUNT(pl.day) = 0";
            default           -> "";
        };

        String sortColumn = switch (sortBy) {
            case "revenue"    -> "revenue";
            case "marginPct"  -> "margin_pct";
            case "adSpend"    -> "ad_spend";
            default           -> "net_profit";
        };

        String dataSql = """
            SELECT
                pv.id                          AS variant_id,
                p.title                        AS product_title,
                pv.sku,
                SUM(pl.revenue)                AS revenue,
                SUM(pl.units_sold)             AS units_sold,
                SUM(pl.cmv)                    AS cmv,
                SUM(pl.fees)                   AS fees,
                SUM(pl.taxes)                  AS taxes,
                SUM(pl.ad_spend)               AS ad_spend,
                SUM(pl.net_profit)             AS net_profit,
                CASE WHEN SUM(pl.revenue) = 0 THEN 0
                     ELSE ROUND(SUM(pl.net_profit) / SUM(pl.revenue) * 100, 2) END AS margin_pct
            FROM product_variants pv
            JOIN products p ON pv.product_id = p.id
            JOIN stores s ON p.store_id = s.id
            LEFT JOIN profit_ledger pl
                ON pl.variant_id = pv.id
               AND pl.org_id = :orgId
               AND pl.day BETWEEN :start AND :end
            WHERE s.org_id = :orgId
            GROUP BY pv.id, p.title, pv.sku
            """ + filterClause + """
            ORDER BY """ + sortColumn + """ DESC
            LIMIT :size OFFSET :offset
            """;

        String countSql = """
            SELECT COUNT(*) FROM product_variants pv
            JOIN products p ON pv.product_id = p.id
            JOIN stores s ON p.store_id = s.id
            WHERE s.org_id = :orgId
            """;

        var params = new MapSqlParameterSource()
            .addValue("orgId", orgId)
            .addValue("start", start)
            .addValue("end", end)
            .addValue("size", size)
            .addValue("offset", (long) page * size);

        List<SkuProfitResponse> content = namedJdbc.query(dataSql, params, (rs, row) ->
            new SkuProfitResponse(
                rs.getLong("variant_id"),
                rs.getString("product_title"),
                rs.getString("sku"),
                rs.getBigDecimal("revenue"),
                rs.getInt("units_sold"),
                rs.getBigDecimal("cmv"),
                rs.getBigDecimal("fees"),
                rs.getBigDecimal("taxes"),
                rs.getBigDecimal("ad_spend"),
                rs.getBigDecimal("net_profit"),
                rs.getBigDecimal("margin_pct")
            ));

        Long total = namedJdbc.queryForObject(countSql,
            new MapSqlParameterSource().addValue("orgId", orgId), Long.class);

        return Map.of(
            "content", content,
            "totalElements", total != null ? total : 0L,
            "totalPages", total != null ? (int) Math.ceil((double) total / size) : 0,
            "page", page,
            "size", size
        );
    }
}
```

- [ ] **Step 3: Criar SkuController.java**

```java
package com.profitoptimizer.api.controller;

import com.profitoptimizer.api.service.SkuService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/skus")
public class SkuController {

    private final SkuService skuService;

    public SkuController(SkuService skuService) {
        this.skuService = skuService;
    }

    @GetMapping("/profit")
    public Map<String, Object> skuProfit(
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "netProfit") String sort,
            @RequestParam(defaultValue = "all") String filter) {
        return skuService.getSkuProfit(days, page, size, sort, filter);
    }
}
```

- [ ] **Step 4: Criar InsightController.java**

```java
package com.profitoptimizer.api.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/insights")
public class InsightController {

    @GetMapping
    public List<Object> list() {
        return List.of();
    }
}
```

- [ ] **Step 5: Compilar e rodar todos os testes**

```bash
cd backend && ./mvnw test -pl profit-api -q
```

Expected: `BUILD SUCCESS`, todos os testes passando.

- [ ] **Step 6: Commit**

```bash
git add backend/profit-api/src/main/java/com/profitoptimizer/api/dto/SkuProfitResponse.java \
        backend/profit-api/src/main/java/com/profitoptimizer/api/service/SkuService.java \
        backend/profit-api/src/main/java/com/profitoptimizer/api/controller/SkuController.java \
        backend/profit-api/src/main/java/com/profitoptimizer/api/controller/InsightController.java
git commit -m "feat: SkuController (/api/skus/profit) and InsightController stub"
```

---

### Task 11: Frontend — api.ts, Hooks e Componentes Dashboard

**Files:** `frontend/src/lib/api.ts`, `hooks/useProfit.ts`, `hooks/useSkus.ts`, `components/dashboard/KpiStrip.tsx`, `components/dashboard/ProfitChart.tsx`, páginas `DashboardPage.tsx` e `SkuPage.tsx`.

- [ ] **Step 1: Instalar Recharts**

```bash
cd frontend && npm install recharts
```

Expected: `added N packages`

- [ ] **Step 2: Criar frontend/src/lib/api.ts**

```typescript
import axios from "axios";

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? "http://localhost:8080",
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem("accessToken");
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401) {
      localStorage.removeItem("accessToken");
      window.location.href = "/login";
    }
    return Promise.reject(err);
  }
);

export default api;
```

- [ ] **Step 3: Criar frontend/src/hooks/useProfit.ts**

```typescript
import { useQuery } from "@tanstack/react-query";
import api from "../lib/api";

export interface KpiData {
  netProfit: number;
  netProfitDeltaPct: number;
  avgMargin: number;
  avgMarginDeltaPp: number;
  adSpend: number;
  realRoas: number;
  skuCount: number;
  skusWithNegativeProfit: number;
}

export interface ChartPoint {
  day: string;
  netProfit: number;
  adSpend: number;
}

export function useKpis(days = 30) {
  return useQuery<KpiData>({
    queryKey: ["kpis", days],
    queryFn: () => api.get(`/api/dashboard/kpis?days=${days}`).then((r) => r.data),
    staleTime: 5 * 60 * 1000,
  });
}

export function useChart(days = 30) {
  return useQuery<ChartPoint[]>({
    queryKey: ["chart", days],
    queryFn: () => api.get(`/api/dashboard/chart?days=${days}`).then((r) => r.data),
    staleTime: 5 * 60 * 1000,
  });
}
```

- [ ] **Step 4: Criar frontend/src/hooks/useSkus.ts**

```typescript
import { useQuery } from "@tanstack/react-query";
import api from "../lib/api";

export interface SkuProfit {
  variantId: number;
  productTitle: string;
  sku: string;
  revenue: number;
  unitsSold: number;
  cmv: number;
  fees: number;
  taxes: number;
  adSpend: number;
  netProfit: number;
  marginPct: number;
}

export interface SkuPage {
  content: SkuProfit[];
  totalElements: number;
  totalPages: number;
  page: number;
  size: number;
}

export function useSkus(days = 30, page = 0, size = 20, sort = "netProfit", filter = "all") {
  return useQuery<SkuPage>({
    queryKey: ["skus", days, page, size, sort, filter],
    queryFn: () =>
      api
        .get(`/api/skus/profit?days=${days}&page=${page}&size=${size}&sort=${sort}&filter=${filter}`)
        .then((r) => r.data),
    staleTime: 5 * 60 * 1000,
  });
}
```

- [ ] **Step 5: Criar frontend/src/components/dashboard/KpiStrip.tsx**

```tsx
import { KpiData } from "../../hooks/useProfit";

function formatBRL(value: number) {
  return new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" }).format(value);
}

function Delta({ value, unit = "%" }: { value: number; unit?: string }) {
  const positive = value >= 0;
  const color = positive ? "var(--accent)" : "var(--danger)";
  return (
    <span style={{ color, fontSize: "0.8rem", fontWeight: 600 }}>
      {positive ? "▲" : "▼"} {Math.abs(value).toFixed(1)}{unit}
    </span>
  );
}

function KpiCard({
  label, value, delta, deltaUnit, accent,
}: {
  label: string; value: string; delta?: number; deltaUnit?: string; accent?: string;
}) {
  return (
    <div style={{
      background: "var(--surface)", border: "1px solid var(--border)",
      borderRadius: 8, padding: "1rem 1.25rem", flex: 1, minWidth: 160,
    }}>
      <p style={{ color: "var(--fg-muted)", fontSize: "0.75rem", marginBottom: 4 }}>{label}</p>
      <p style={{ color: accent ?? "var(--fg)", fontSize: "1.4rem", fontWeight: 700 }}>{value}</p>
      {delta !== undefined && <Delta value={delta} unit={deltaUnit} />}
    </div>
  );
}

export default function KpiStrip({ data }: { data: KpiData }) {
  return (
    <div style={{ display: "flex", gap: "1rem", flexWrap: "wrap" }}>
      <KpiCard
        label="Lucro Líquido (período)"
        value={formatBRL(data.netProfit)}
        delta={data.netProfitDeltaPct}
        accent="var(--accent)"
      />
      <KpiCard
        label="Margem Média"
        value={`${data.avgMargin.toFixed(1)}%`}
        delta={data.avgMarginDeltaPp}
        deltaUnit="pp"
        accent="var(--warning)"
      />
      <KpiCard
        label="Gasto Ads"
        value={formatBRL(data.adSpend)}
        delta={data.realRoas}
        deltaUnit="× ROAS"
      />
      <KpiCard
        label="SKUs Monitorados"
        value={String(data.skuCount)}
        delta={data.skusWithNegativeProfit > 0 ? -data.skusWithNegativeProfit : undefined}
        deltaUnit=" prejuízo"
      />
    </div>
  );
}
```

- [ ] **Step 6: Criar frontend/src/components/dashboard/ProfitChart.tsx**

```tsx
import {
  BarChart, Bar, Line, XAxis, YAxis, CartesianGrid,
  Tooltip, Legend, ResponsiveContainer, ComposedChart,
} from "recharts";
import { ChartPoint } from "../../hooks/useProfit";

function formatDay(day: string) {
  return new Date(day).toLocaleDateString("pt-BR", { day: "2-digit", month: "2-digit" });
}

function formatBRL(value: number) {
  return `R$ ${value.toFixed(0)}`;
}

export default function ProfitChart({ data }: { data: ChartPoint[] }) {
  return (
    <div style={{
      background: "var(--surface)", border: "1px solid var(--border)",
      borderRadius: 8, padding: "1rem",
    }}>
      <p style={{ color: "var(--fg-muted)", fontSize: "0.8rem", marginBottom: "0.75rem" }}>
        Evolução — Lucro Líquido vs Gasto Ads
      </p>
      <ResponsiveContainer width="100%" height={300}>
        <ComposedChart data={data}>
          <CartesianGrid strokeDasharray="3 3" stroke="var(--border)" />
          <XAxis dataKey="day" tickFormatter={formatDay} tick={{ fill: "var(--fg-muted)", fontSize: 11 }} />
          <YAxis tickFormatter={formatBRL} tick={{ fill: "var(--fg-muted)", fontSize: 11 }} />
          <Tooltip
            formatter={(value: number, name: string) => [formatBRL(value), name]}
            labelFormatter={formatDay}
            contentStyle={{ background: "var(--surface-2)", border: "1px solid var(--border)" }}
          />
          <Legend />
          <Bar dataKey="netProfit" name="Lucro Líquido" fill="var(--accent)" radius={[2, 2, 0, 0]} />
          <Line dataKey="adSpend" name="Gasto Ads" stroke="var(--danger)" dot={false} strokeWidth={2} />
        </ComposedChart>
      </ResponsiveContainer>
    </div>
  );
}
```

- [ ] **Step 7: Atualizar frontend/src/pages/dashboard/DashboardPage.tsx**

```tsx
import { useState } from "react";
import { useKpis, useChart } from "../../hooks/useProfit";
import KpiStrip from "../../components/dashboard/KpiStrip";
import ProfitChart from "../../components/dashboard/ProfitChart";

const PERIODS = [
  { label: "7d", value: 7 },
  { label: "30d", value: 30 },
  { label: "90d", value: 90 },
];

export default function DashboardPage() {
  const [days, setDays] = useState(30);
  const { data: kpis, isLoading: kpiLoading } = useKpis(days);
  const { data: chart, isLoading: chartLoading } = useChart(days);

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: "1.5rem" }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
        <h2 style={{ color: "var(--fg)", fontSize: "1.1rem", fontWeight: 600 }}>Dashboard</h2>
        <div style={{ display: "flex", gap: "0.5rem" }}>
          {PERIODS.map((p) => (
            <button
              key={p.value}
              onClick={() => setDays(p.value)}
              style={{
                padding: "0.25rem 0.75rem",
                borderRadius: 6,
                border: "1px solid var(--border)",
                background: days === p.value ? "var(--accent)" : "transparent",
                color: days === p.value ? "var(--surface-2)" : "var(--fg-muted)",
                cursor: "pointer",
                fontSize: "0.85rem",
                fontWeight: 600,
              }}
            >
              {p.label}
            </button>
          ))}
        </div>
      </div>

      {kpiLoading ? (
        <p style={{ color: "var(--fg-muted)" }}>Carregando KPIs...</p>
      ) : kpis ? (
        <KpiStrip data={kpis} />
      ) : null}

      {chartLoading ? (
        <p style={{ color: "var(--fg-muted)" }}>Carregando gráfico...</p>
      ) : chart && chart.length > 0 ? (
        <ProfitChart data={chart} />
      ) : null}
    </div>
  );
}
```

- [ ] **Step 8: Atualizar frontend/src/pages/dashboard/SkuPage.tsx**

```tsx
import { useState } from "react";
import { useSkus } from "../../hooks/useSkus";

function formatBRL(value: number) {
  return new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" }).format(value);
}

export default function SkuPage() {
  const [days, setDays] = useState(30);
  const [page, setPage] = useState(0);
  const [sort, setSort] = useState("netProfit");
  const [filter, setFilter] = useState("all");
  const { data, isLoading } = useSkus(days, page, 20, sort, filter);

  const filters = [
    { label: "Todos", value: "all" },
    { label: "Lucro", value: "profitable" },
    { label: "Prejuízo", value: "loss" },
  ];

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: "1rem" }}>
      <div style={{ display: "flex", gap: "0.5rem", flexWrap: "wrap" }}>
        {filters.map((f) => (
          <button
            key={f.value}
            onClick={() => { setFilter(f.value); setPage(0); }}
            style={{
              padding: "0.25rem 0.75rem", borderRadius: 6,
              border: "1px solid var(--border)",
              background: filter === f.value ? "var(--accent)" : "transparent",
              color: filter === f.value ? "var(--surface-2)" : "var(--fg-muted)",
              cursor: "pointer", fontSize: "0.85rem", fontWeight: 600,
            }}
          >{f.label}</button>
        ))}
      </div>

      {isLoading ? (
        <p style={{ color: "var(--fg-muted)" }}>Carregando SKUs...</p>
      ) : (
        <div style={{ overflowX: "auto" }}>
          <table style={{ width: "100%", borderCollapse: "collapse", fontSize: "0.875rem" }}>
            <thead>
              <tr style={{ borderBottom: "1px solid var(--border)" }}>
                {["Produto", "SKU", "Receita", "CMV", "Taxas", "Ads", "Lucro Real", "Margem %"].map((h) => (
                  <th key={h} style={{ padding: "0.5rem 0.75rem", textAlign: "right",
                    color: "var(--fg-muted)", fontWeight: 600,
                    ...(h === "Produto" || h === "SKU" ? { textAlign: "left" } : {}) }}>
                    {h}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {data?.content.map((sku) => (
                <tr
                  key={sku.variantId}
                  style={{
                    borderBottom: "1px solid var(--border)",
                    background: sku.netProfit < 0 ? "#fb493415" : "transparent",
                  }}
                >
                  <td style={{ padding: "0.5rem 0.75rem", color: "var(--fg)" }}>{sku.productTitle}</td>
                  <td style={{ padding: "0.5rem 0.75rem", color: "var(--fg-muted)", fontFamily: "monospace" }}>{sku.sku}</td>
                  <td style={{ padding: "0.5rem 0.75rem", textAlign: "right" }}>{formatBRL(sku.revenue)}</td>
                  <td style={{ padding: "0.5rem 0.75rem", textAlign: "right", color: "var(--fg-muted)" }}>{formatBRL(sku.cmv)}</td>
                  <td style={{ padding: "0.5rem 0.75rem", textAlign: "right", color: "var(--fg-muted)" }}>{formatBRL(sku.fees + sku.taxes)}</td>
                  <td style={{ padding: "0.5rem 0.75rem", textAlign: "right", color: "var(--fg-muted)" }}>{formatBRL(sku.adSpend)}</td>
                  <td style={{ padding: "0.5rem 0.75rem", textAlign: "right", fontWeight: 700,
                    color: sku.netProfit >= 0 ? "var(--accent)" : "var(--danger)" }}>
                    {formatBRL(sku.netProfit)}
                  </td>
                  <td style={{ padding: "0.5rem 0.75rem", textAlign: "right",
                    color: sku.marginPct >= 0 ? "var(--accent)" : "var(--danger)" }}>
                    {sku.marginPct?.toFixed(1)}%
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {data && data.totalPages > 1 && (
        <div style={{ display: "flex", gap: "0.5rem", justifyContent: "center" }}>
          <button disabled={page === 0} onClick={() => setPage(p => p - 1)}
            style={{ padding: "0.25rem 0.75rem", cursor: "pointer" }}>← Anterior</button>
          <span style={{ color: "var(--fg-muted)", alignSelf: "center" }}>
            {page + 1} / {data.totalPages}
          </span>
          <button disabled={page >= data.totalPages - 1} onClick={() => setPage(p => p + 1)}
            style={{ padding: "0.25rem 0.75rem", cursor: "pointer" }}>Próxima →</button>
        </div>
      )}
    </div>
  );
}
```

- [ ] **Step 9: Configurar QueryClient no main.tsx**

Verificar se `main.tsx` já tem `QueryClientProvider`. Se não tiver, adicionar:

```tsx
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";

const queryClient = new QueryClient();

// Envolver <App /> com:
<QueryClientProvider client={queryClient}>
  <App />
</QueryClientProvider>
```

- [ ] **Step 10: Build do frontend**

```bash
cd frontend && npm run build
```

Expected: `dist/` criado sem erros de TypeScript.

- [ ] **Step 11: Commit**

```bash
git add frontend/
git commit -m "feat: Dashboard e SkuPage com dados reais — KpiStrip, ProfitChart, tabela paginada"
```

---

### Task 12: Verificação end-to-end

- [ ] **Step 1: Subir infra**

```bash
cd infra && docker compose up -d
```

Expected: containers `postgres`, `redis`, `rabbitmq`, `mailpit` em estado `healthy`.

- [ ] **Step 2: Subir backend com perfil local**

```bash
cd backend && ./mvnw spring-boot:run -pl profit-api -Dspring-boot.run.profiles=local -q
```

Expected: aplicação sobe, MockSeedRunner executa, logs mostram `Mock seed complete: 10 variants`, `profit_ledger UPSERT: 900 rows`.

- [ ] **Step 3: Verificar endpoints autenticados**

```bash
# Registrar usuário
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"demo@profitoptimizer.com","password":"Demo@1234"}' | python -m json.tool
```

Expected: JSON com `accessToken`.

```bash
# Guardar token
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"demo@profitoptimizer.com","password":"Demo@1234"}' | python -c "import sys,json; print(json.load(sys.stdin)['accessToken'])")

# KPIs
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/dashboard/kpis?days=30" | python -m json.tool

# SKUs
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/skus/profit?days=30&size=5" | python -m json.tool
```

Expected: JSON com dados reais (netProfit, skuCount, etc).

- [ ] **Step 4: Verificar frontend**

```bash
cd frontend && npm run dev
```

Abrir `http://localhost:5173/login`, fazer login com `demo@profitoptimizer.com / Demo@1234`. Verificar:
- Dashboard mostra 4 KPI cards com valores em BRL
- Gráfico de barras renderiza 30 dias de dados
- Aba "Lucro por SKU" mostra tabela com 10 linhas, 2 com highlight vermelho (prejuízo)

- [ ] **Step 5: Rodar todos os testes backend**

```bash
cd backend && ./mvnw test -pl profit-api -q
```

Expected: `BUILD SUCCESS`, todos os testes PASSED.

- [ ] **Step 6: Commit final**

```bash
git add .
git commit -m "feat: Phase 1 complete — mock pipeline, profit_ledger, dashboard REST e frontend"
```

---

## Self-Review

**Spec coverage:**
- ✅ Migrations V005-V011 — Task 2
- ✅ MockSeedStep (5 products, 10 variants, 90 days, 2 loss variants) — Task 7
- ✅ ProfitCalcStep (UPSERT nativo em profit_ledger) — Task 8
- ✅ RabbitMQ filas declaradas + no-op listeners — Task 6
- ✅ GET /api/dashboard/kpis com delta vs período anterior — Task 9
- ✅ GET /api/dashboard/chart com série temporal — Task 9
- ✅ GET /api/skus/profit paginado e filtrado — Task 10
- ✅ GET /api/insights retorna [] — Task 10
- ✅ RLS ativo via TenantContextHolder (já existente) — usado em Tasks 8-10
- ✅ Frontend KpiStrip + ProfitChart + SkuPage — Task 11
- ✅ 401 sem JWT válido — garantido pelo SecurityConfig existente

**Consistência de tipos:**
- `TenantContextHolder.get()` retorna `Long` — usado corretamente em DashboardService e SkuService
- `NamedParameterJdbcTemplate` — usado em ProfitCalculationService, DashboardService, SkuService
- `@IdClass` nos hypertable entities — AdsDailyMetricsId, SalesOrderItemId, ProfitLedgerId
- Repositórios `ProductFeesRepository` e `TaxRuleRepository` — declarados em Task 4, usados em Task 8
