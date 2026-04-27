# Phase 0 — Fundação Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Criar o esqueleto completo: monorepo Maven multi-module + React, infraestrutura local Docker Compose, autenticação JWT com multi-tenancy isolado por Row-Level Security no PostgreSQL, scaffold React com tema Gruvbox dark e rotas protegidas.

**Architecture:** Backend Maven multi-module (`profit-shared` → `profit-persistence` → `profit-api`). Frontend Vite + React 18 separado em `frontend/`. PostgreSQL 16+TimescaleDB com RLS via `SET LOCAL app.current_org_id`. JWT access token (15 min) + refresh token (7 dias em cookie HttpOnly).

**Tech Stack:** Java 21 (virtual threads), Spring Boot 3.3.4, Spring Security 6, Flyway 10, Testcontainers 1.20, JJWT 0.12.6, PostgreSQL 16+TimescaleDB, Redis 7, RabbitMQ 3.13, React 18, Vite 5, TailwindCSS 3, shadcn/ui, TanStack Query v5, React Router v6.

---

## File Map

```
ProfitOptimizer/
├── backend/
│   ├── pom.xml                                    # parent BOM
│   ├── profit-shared/
│   │   ├── pom.xml
│   │   └── src/main/java/com/profitoptimizer/shared/
│   │       ├── TenantContextHolder.java
│   │       └── exception/
│   │           ├── ApiException.java
│   │           └── ErrorResponse.java
│   ├── profit-persistence/
│   │   ├── pom.xml
│   │   └── src/
│   │       ├── main/java/com/profitoptimizer/persistence/
│   │       │   ├── entity/Organization.java
│   │       │   ├── entity/User.java
│   │       │   ├── entity/OrganizationMember.java
│   │       │   ├── repository/OrganizationRepository.java
│   │       │   ├── repository/UserRepository.java
│   │       │   └── repository/OrganizationMemberRepository.java
│   │       ├── main/resources/db/migration/
│   │       │   ├── V001__create_organizations.sql
│   │       │   ├── V002__create_users.sql
│   │       │   ├── V003__create_members.sql
│   │       │   └── V004__rls_policies.sql
│   │       └── test/java/com/profitoptimizer/persistence/
│   │           └── RlsIsolationTest.java
│   └── profit-api/
│       ├── pom.xml
│       └── src/
│           ├── main/java/com/profitoptimizer/api/
│           │   ├── ProfitOptimizerApplication.java
│           │   ├── config/SecurityConfig.java
│           │   ├── filter/TenantContextFilter.java
│           │   ├── filter/JwtAuthenticationFilter.java
│           │   ├── aspect/TenantRlsAspect.java
│           │   ├── controller/AuthController.java
│           │   ├── controller/OrganizationController.java
│           │   ├── controller/HealthController.java
│           │   ├── dto/ (RegisterRequest, LoginRequest, AuthResponse, etc.)
│           │   └── service/
│           │       ├── AuthService.java
│           │       ├── TokenService.java
│           │       └── OrganizationService.java
│           ├── main/resources/
│           │   ├── application.yml
│           │   └── application-local.yml
│           └── test/java/com/profitoptimizer/api/
│               ├── BaseIntegrationTest.java
│               ├── AuthControllerTest.java
│               └── RlsFilterTest.java
├── frontend/
│   ├── package.json
│   ├── vite.config.ts
│   ├── tailwind.config.ts
│   ├── index.html
│   └── src/
│       ├── main.tsx
│       ├── App.tsx
│       ├── lib/api.ts
│       ├── lib/queryClient.ts
│       ├── types/auth.ts
│       ├── hooks/useAuth.ts
│       ├── components/
│       │   ├── ui/ (shadcn: button, card, input, badge, tabs)
│       │   └── layout/
│       │       ├── TopNav.tsx
│       │       ├── TabBar.tsx
│       │       └── DashboardLayout.tsx
│       └── pages/
│           ├── LoginPage.tsx
│           ├── RegisterPage.tsx
│           └── dashboard/
│               ├── DashboardPage.tsx   (placeholder)
│               ├── SkuPage.tsx         (placeholder)
│               ├── InsightsPage.tsx    (placeholder)
│               └── SettingsPage.tsx    (placeholder)
└── infra/
    └── docker-compose.yml
```

---

## Task 1: Monorepo + Maven Parent POM

**Files:**
- Create: `backend/pom.xml`
- Create: `infra/docker-compose.yml`
- Create: `.gitignore`

- [ ] **Step 1: Criar estrutura de diretórios**

```bash
mkdir -p backend/profit-shared/src/{main,test}/java/com/profitoptimizer/shared
mkdir -p backend/profit-persistence/src/{main,test}/java/com/profitoptimizer/persistence
mkdir -p backend/profit-persistence/src/main/resources/db/migration
mkdir -p backend/profit-api/src/{main,test}/java/com/profitoptimizer/api
mkdir -p backend/profit-api/src/main/resources
mkdir -p frontend infra
```

- [ ] **Step 2: Criar `backend/pom.xml` (parent BOM)**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.3.4</version>
        <relativePath/>
    </parent>

    <groupId>com.profitoptimizer</groupId>
    <artifactId>profit-parent</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <packaging>pom</packaging>

    <modules>
        <module>profit-shared</module>
        <module>profit-persistence</module>
        <module>profit-api</module>
    </modules>

    <properties>
        <java.version>21</java.version>
        <jjwt.version>0.12.6</jjwt.version>
        <testcontainers.version>1.20.1</testcontainers.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.testcontainers</groupId>
                <artifactId>testcontainers-bom</artifactId>
                <version>${testcontainers.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
            <dependency>
                <groupId>com.profitoptimizer</groupId>
                <artifactId>profit-shared</artifactId>
                <version>${project.version}</version>
            </dependency>
            <dependency>
                <groupId>com.profitoptimizer</groupId>
                <artifactId>profit-persistence</artifactId>
                <version>${project.version}</version>
            </dependency>
            <dependency>
                <groupId>io.jsonwebtoken</groupId>
                <artifactId>jjwt-api</artifactId>
                <version>${jjwt.version}</version>
            </dependency>
            <dependency>
                <groupId>io.jsonwebtoken</groupId>
                <artifactId>jjwt-impl</artifactId>
                <version>${jjwt.version}</version>
                <scope>runtime</scope>
            </dependency>
            <dependency>
                <groupId>io.jsonwebtoken</groupId>
                <artifactId>jjwt-jackson</artifactId>
                <version>${jjwt.version}</version>
                <scope>runtime</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>
</project>
```

- [ ] **Step 3: Criar `infra/docker-compose.yml`**

```yaml
version: '3.9'
services:
  postgres:
    image: timescale/timescaledb:latest-pg16
    container_name: profit_postgres
    environment:
      POSTGRES_DB: profitoptimizer
      POSTGRES_USER: profit
      POSTGRES_PASSWORD: profit_dev
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U profit -d profitoptimizer"]
      interval: 5s
      timeout: 5s
      retries: 5

  redis:
    image: redis:7-alpine
    container_name: profit_redis
    ports:
      - "6379:6379"
    command: redis-server --maxmemory 256mb --maxmemory-policy allkeys-lru

  rabbitmq:
    image: rabbitmq:3.13-management-alpine
    container_name: profit_rabbitmq
    environment:
      RABBITMQ_DEFAULT_USER: profit
      RABBITMQ_DEFAULT_PASS: profit_dev
    ports:
      - "5672:5672"
      - "15672:15672"

  mailhog:
    image: mailhog/mailhog:latest
    container_name: profit_mailhog
    ports:
      - "1025:1025"
      - "8025:8025"

volumes:
  postgres_data:
```

- [ ] **Step 4: Criar `.gitignore`**

```
target/
*.class
.idea/
*.iml
node_modules/
frontend/dist/
.env
.env.local
*.log
.superpowers/
```

- [ ] **Step 5: Subir infraestrutura e verificar**

```bash
cd infra && docker compose up -d
docker compose ps
```

Expected: todos os 4 serviços com status `healthy` ou `running`.

---

## Task 2: profit-shared — TenantContextHolder e Exceções

**Files:**
- Create: `backend/profit-shared/pom.xml`
- Create: `backend/profit-shared/src/main/java/com/profitoptimizer/shared/TenantContextHolder.java`
- Create: `backend/profit-shared/src/main/java/com/profitoptimizer/shared/exception/ApiException.java`
- Create: `backend/profit-shared/src/main/java/com/profitoptimizer/shared/exception/ErrorResponse.java`

- [ ] **Step 1: Criar `backend/profit-shared/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.profitoptimizer</groupId>
        <artifactId>profit-parent</artifactId>
        <version>0.1.0-SNAPSHOT</version>
    </parent>
    <artifactId>profit-shared</artifactId>
    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 2: Criar `TenantContextHolder.java`**

```java
package com.profitoptimizer.shared;

public final class TenantContextHolder {

    private static final ThreadLocal<Long> ORG_ID = new ThreadLocal<>();

    private TenantContextHolder() {}

    public static void set(Long orgId) {
        ORG_ID.set(orgId);
    }

    public static Long get() {
        return ORG_ID.get();
    }

    public static void clear() {
        ORG_ID.remove();
    }

    public static boolean isSet() {
        return ORG_ID.get() != null;
    }
}
```

- [ ] **Step 3: Criar `ApiException.java`**

```java
package com.profitoptimizer.shared.exception;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }

    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", message);
    }

    public static ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", message);
    }

    public static ApiException unauthorized(String message) {
        return new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", message);
    }

    public static ApiException forbidden(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", message);
    }
}
```

- [ ] **Step 4: Criar `ErrorResponse.java`**

```java
package com.profitoptimizer.shared.exception;

import java.time.Instant;

public record ErrorResponse(
    String code,
    String message,
    Instant timestamp
) {
    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(code, message, Instant.now());
    }
}
```

- [ ] **Step 5: Compilar o módulo**

```bash
cd backend && mvn -pl profit-shared clean compile -q
```

Expected: `BUILD SUCCESS`.

---

## Task 3: profit-persistence — Flyway Migrations

**Files:**
- Create: `backend/profit-persistence/pom.xml`
- Create: `backend/profit-persistence/src/main/resources/db/migration/V001__create_organizations.sql`
- Create: `backend/profit-persistence/src/main/resources/db/migration/V002__create_users.sql`
- Create: `backend/profit-persistence/src/main/resources/db/migration/V003__create_members.sql`
- Create: `backend/profit-persistence/src/main/resources/db/migration/V004__rls_policies.sql`

- [ ] **Step 1: Criar `backend/profit-persistence/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.profitoptimizer</groupId>
        <artifactId>profit-parent</artifactId>
        <version>0.1.0-SNAPSHOT</version>
    </parent>
    <artifactId>profit-persistence</artifactId>
    <dependencies>
        <dependency>
            <groupId>com.profitoptimizer</groupId>
            <artifactId>profit-shared</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        <dependency>
            <groupId>org.flywaydb</groupId>
            <artifactId>flyway-core</artifactId>
        </dependency>
        <dependency>
            <groupId>org.flywaydb</groupId>
            <artifactId>flyway-database-postgresql</artifactId>
        </dependency>
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>postgresql</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 2: Criar `V001__create_organizations.sql`**

```sql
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
```

- [ ] **Step 3: Criar `V002__create_users.sql`**

```sql
CREATE TABLE users (
    id             BIGSERIAL PRIMARY KEY,
    email          VARCHAR(255) NOT NULL UNIQUE,
    password_hash  VARCHAR(255) NOT NULL,
    name           VARCHAR(255) NOT NULL,
    locale         VARCHAR(10)  NOT NULL DEFAULT 'pt-BR',
    last_login_at  TIMESTAMPTZ,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE refresh_tokens (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(255) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ  NOT NULL,
    revoked     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);
```

- [ ] **Step 4: Criar `V003__create_members.sql`**

```sql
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
```

- [ ] **Step 5: Criar `V004__rls_policies.sql`**

```sql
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
```

- [ ] **Step 6: Verificar SQL com psql**

```bash
# Com Docker Compose rodando
docker exec -i profit_postgres psql -U profit -d profitoptimizer \
  -c "SELECT tablename FROM pg_tables WHERE schemaname='public';"
```

Expected: tabela `flyway_schema_history` ainda não existe (Flyway roda na app startup).

---

## Task 4: Entidades JPA e Repositórios

**Files:**
- Create: `backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/entity/Organization.java`
- Create: `backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/entity/User.java`
- Create: `backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/entity/OrganizationMember.java`
- Create: `backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/repository/OrganizationRepository.java`
- Create: `backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/repository/UserRepository.java`
- Create: `backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/repository/OrganizationMemberRepository.java`
- Create: `backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/repository/RefreshTokenRepository.java`
- Create: `backend/profit-persistence/src/main/java/com/profitoptimizer/persistence/entity/RefreshToken.java`

- [ ] **Step 1: Criar `Organization.java`**

```java
package com.profitoptimizer.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "organizations")
public class Organization {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "plan_tier", nullable = false)
    private String planTier = "trial";

    @Column(nullable = false)
    private String timezone = "America/Sao_Paulo";

    @Column(name = "fiscal_regime", nullable = false)
    private String fiscalRegime = "simples_nacional";

    @Column(nullable = false)
    private String currency = "BRL";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    void onUpdate() { this.updatedAt = Instant.now(); }

    // Getters and setters
    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPlanTier() { return planTier; }
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public String getFiscalRegime() { return fiscalRegime; }
    public void setFiscalRegime(String fiscalRegime) { this.fiscalRegime = fiscalRegime; }
    public String getCurrency() { return currency; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
```

- [ ] **Step 2: Criar `User.java`**

```java
package com.profitoptimizer.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users")
public class User {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String locale = "pt-BR";

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    void onUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String hash) { this.passwordHash = hash; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLocale() { return locale; }
    public Instant getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(Instant t) { this.lastLoginAt = t; }
    public Instant getCreatedAt() { return createdAt; }
}
```

- [ ] **Step 3: Criar `OrganizationMember.java`**

```java
package com.profitoptimizer.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "organization_members")
public class OrganizationMember {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Role role = Role.analyst;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public enum Role { owner, admin, analyst, viewer }

    public Long getId() { return id; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public Instant getCreatedAt() { return createdAt; }
}
```

- [ ] **Step 4: Criar `RefreshToken.java`**

```java
package com.profitoptimizer.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean revoked = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String hash) { this.tokenHash = hash; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant t) { this.expiresAt = t; }
    public boolean isRevoked() { return revoked; }
    public void setRevoked(boolean revoked) { this.revoked = revoked; }
}
```

- [ ] **Step 5: Criar repositórios**

```java
// OrganizationRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;
public interface OrganizationRepository extends JpaRepository<Organization, Long> {}
```

```java
// UserRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}
```

```java
// OrganizationMemberRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.OrganizationMember;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface OrganizationMemberRepository extends JpaRepository<OrganizationMember, Long> {
    List<OrganizationMember> findByUserId(Long userId);
    Optional<OrganizationMember> findByOrgIdAndUserId(Long orgId, Long userId);
}
```

```java
// RefreshTokenRepository.java
package com.profitoptimizer.persistence.repository;
import com.profitoptimizer.persistence.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);
    @Modifying
    @Query("UPDATE RefreshToken r SET r.revoked = true WHERE r.userId = :userId")
    void revokeAllByUserId(Long userId);
}
```

- [ ] **Step 6: Compilar persistence**

```bash
cd backend && mvn -pl profit-persistence clean compile -q
```

Expected: `BUILD SUCCESS`.

---

## Task 5: profit-api — Setup + Configuração Base

**Files:**
- Create: `backend/profit-api/pom.xml`
- Create: `backend/profit-api/src/main/java/com/profitoptimizer/api/ProfitOptimizerApplication.java`
- Create: `backend/profit-api/src/main/resources/application.yml`
- Create: `backend/profit-api/src/main/resources/application-local.yml`
- Create: `backend/profit-api/src/test/java/com/profitoptimizer/api/BaseIntegrationTest.java`

- [ ] **Step 1: Criar `backend/profit-api/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.profitoptimizer</groupId>
        <artifactId>profit-parent</artifactId>
        <version>0.1.0-SNAPSHOT</version>
    </parent>
    <artifactId>profit-api</artifactId>

    <dependencies>
        <dependency>
            <groupId>com.profitoptimizer</groupId>
            <artifactId>profit-persistence</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-aop</artifactId>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-api</artifactId>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-impl</artifactId>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-jackson</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.security</groupId>
            <artifactId>spring-security-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>postgresql</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: Criar `ProfitOptimizerApplication.java`**

```java
package com.profitoptimizer.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.profitoptimizer")
@EntityScan(basePackages = "com.profitoptimizer.persistence.entity")
@EnableJpaRepositories(basePackages = "com.profitoptimizer.persistence.repository")
public class ProfitOptimizerApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProfitOptimizerApplication.class, args);
    }
}
```

- [ ] **Step 3: Criar `application.yml`**

```yaml
spring:
  application:
    name: profit-optimizer
  threads:
    virtual:
      enabled: true
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: false
    properties:
      hibernate:
        format_sql: true
        default_schema: public
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
  endpoint:
    health:
      show-details: when-authorized

app:
  jwt:
    secret: ${JWT_SECRET:dev-secret-key-must-be-at-least-32-chars-long}
    access-token-expiry-minutes: 15
    refresh-token-expiry-days: 7
```

- [ ] **Step 4: Criar `application-local.yml`**

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/profitoptimizer
    username: profit
    password: profit_dev
  jpa:
    show-sql: true

logging:
  level:
    com.profitoptimizer: DEBUG
    org.flywaydb: INFO
```

- [ ] **Step 5: Criar `BaseIntegrationTest.java`**

```java
package com.profitoptimizer.api;

import org.junit.jupiter.api.BeforeAll;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
public abstract class BaseIntegrationTest {

    @LocalServerPort
    protected int port;

    @Container
    static PostgreSQLContainer<?> postgres =
        new PostgreSQLContainer<>("timescale/timescaledb:latest-pg16")
            .withDatabaseName("profitoptimizer_test")
            .withUsername("profit")
            .withPassword("profit_test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
}
```

---

## Task 6: TokenService e Spring Security Config

**Files:**
- Create: `backend/profit-api/src/main/java/com/profitoptimizer/api/service/TokenService.java`
- Create: `backend/profit-api/src/main/java/com/profitoptimizer/api/config/SecurityConfig.java`
- Create: `backend/profit-api/src/main/java/com/profitoptimizer/api/filter/JwtAuthenticationFilter.java`

- [ ] **Step 1: Criar `TokenService.java`**

```java
package com.profitoptimizer.api.service;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Map;

@Service
public class TokenService {

    private final SecretKey key;
    private final long accessExpiryMinutes;

    public TokenService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-token-expiry-minutes}") long accessExpiryMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpiryMinutes = accessExpiryMinutes;
    }

    public String generateAccessToken(Long userId, Long orgId, String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claims(Map.of("orgId", orgId, "role", role))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessExpiryMinutes, ChronoUnit.MINUTES)))
                .signWith(key)
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public Long extractUserId(Claims claims) {
        return Long.parseLong(claims.getSubject());
    }

    public Long extractOrgId(Claims claims) {
        return claims.get("orgId", Long.class);
    }

    public String extractRole(Claims claims) {
        return claims.get("role", String.class);
    }
}
```

- [ ] **Step 2: Criar `JwtAuthenticationFilter.java`**

```java
package com.profitoptimizer.api.filter;

import com.profitoptimizer.api.service.TokenService;
import com.profitoptimizer.shared.TenantContextHolder;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final TokenService tokenService;

    public JwtAuthenticationFilter(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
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
                        List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase())));
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (JwtException ignored) {
                // invalid token — request proceeds unauthenticated
            }
        }
        try {
            chain.doFilter(request, response);
        } finally {
            TenantContextHolder.clear();
        }
    }
}
```

- [ ] **Step 3: Criar `SecurityConfig.java`**

```java
package com.profitoptimizer.api.config;

import com.profitoptimizer.api.filter.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**", "/actuator/health").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

---

## Task 7: TenantRlsAspect + Teste de Isolamento Cross-Tenant

**Files:**
- Create: `backend/profit-api/src/main/java/com/profitoptimizer/api/aspect/TenantRlsAspect.java`
- Create: `backend/profit-api/src/test/java/com/profitoptimizer/api/RlsIsolationTest.java`

- [ ] **Step 1: Escrever o teste de isolamento (RED)**

```java
package com.profitoptimizer.api;

import com.profitoptimizer.persistence.entity.Organization;
import com.profitoptimizer.persistence.entity.OrganizationMember;
import com.profitoptimizer.persistence.repository.OrganizationMemberRepository;
import com.profitoptimizer.persistence.repository.OrganizationRepository;
import com.profitoptimizer.persistence.repository.UserRepository;
import com.profitoptimizer.persistence.entity.User;
import com.profitoptimizer.shared.TenantContextHolder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RlsIsolationTest extends BaseIntegrationTest {

    @Autowired OrganizationRepository orgRepo;
    @Autowired OrganizationMemberRepository memberRepo;
    @Autowired UserRepository userRepo;
    @Autowired PasswordEncoder encoder;

    @Test
    @Transactional
    void orgA_cannot_see_orgB_members() {
        // Arrange: dois orgs com um membro cada
        Organization orgA = new Organization(); orgA.setName("Org A");
        Organization orgB = new Organization(); orgB.setName("Org B");
        orgRepo.saveAll(List.of(orgA, orgB));

        User userA = new User(); userA.setEmail("a@test.com");
        userA.setPasswordHash(encoder.encode("pass")); userA.setName("User A");
        User userB = new User(); userB.setEmail("b@test.com");
        userB.setPasswordHash(encoder.encode("pass")); userB.setName("User B");
        userRepo.saveAll(List.of(userA, userB));

        OrganizationMember mA = new OrganizationMember();
        mA.setOrgId(orgA.getId()); mA.setUserId(userA.getId());
        OrganizationMember mB = new OrganizationMember();
        mB.setOrgId(orgB.getId()); mB.setUserId(userB.getId());
        memberRepo.saveAll(List.of(mA, mB));

        // Act: contexto de orgA só vê membros de orgA
        TenantContextHolder.set(orgA.getId());
        List<OrganizationMember> visible = memberRepo.findAll();

        // Assert
        assertThat(visible).hasSize(1);
        assertThat(visible.get(0).getOrgId()).isEqualTo(orgA.getId());

        TenantContextHolder.clear();
    }
}
```

- [ ] **Step 2: Rodar o teste — deve FALHAR**

```bash
cd backend && mvn -pl profit-api test -Dtest=RlsIsolationTest -q
```

Expected: FAIL — RLS não está sendo ativado ainda (falta o Aspect).

- [ ] **Step 3: Criar `TenantRlsAspect.java`**

```java
package com.profitoptimizer.api.aspect;

import com.profitoptimizer.shared.TenantContextHolder;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Aspect
@Component
public class TenantRlsAspect {

    @PersistenceContext
    private EntityManager em;

    @Before("@within(org.springframework.transaction.annotation.Transactional) " +
            "|| @annotation(org.springframework.transaction.annotation.Transactional)")
    @Transactional
    public void applyTenantContext() {
        Long orgId = TenantContextHolder.get();
        String value = orgId != null ? String.valueOf(orgId) : "";
        em.createNativeQuery("SELECT set_config('app.current_org_id', :v, true)")
          .setParameter("v", value)
          .getSingleResult();
    }
}
```

- [ ] **Step 4: Rodar o teste — deve PASSAR**

```bash
cd backend && mvn -pl profit-api test -Dtest=RlsIsolationTest -q
```

Expected: `BUILD SUCCESS`, `Tests run: 1, Failures: 0`.

- [ ] **Step 5: Commit**

```bash
git add backend/ infra/ .gitignore
git commit -m "feat: monorepo, migrations, RLS multi-tenant isolation"
```

---

## Task 8: AuthService — Register e Login

**Files:**
- Create: `backend/profit-api/src/main/java/com/profitoptimizer/api/dto/RegisterRequest.java`
- Create: `backend/profit-api/src/main/java/com/profitoptimizer/api/dto/LoginRequest.java`
- Create: `backend/profit-api/src/main/java/com/profitoptimizer/api/dto/AuthResponse.java`
- Create: `backend/profit-api/src/main/java/com/profitoptimizer/api/service/AuthService.java`
- Create: `backend/profit-api/src/test/java/com/profitoptimizer/api/AuthServiceTest.java`

- [ ] **Step 1: Criar DTOs**

```java
// RegisterRequest.java
package com.profitoptimizer.api.dto;
import jakarta.validation.constraints.*;
public record RegisterRequest(
    @NotBlank @Email String email,
    @NotBlank @Size(min = 8) String password,
    @NotBlank String name,
    @NotBlank String organizationName
) {}

// LoginRequest.java
package com.profitoptimizer.api.dto;
import jakarta.validation.constraints.*;
public record LoginRequest(
    @NotBlank @Email String email,
    @NotBlank String password
) {}

// AuthResponse.java
package com.profitoptimizer.api.dto;
public record AuthResponse(
    String accessToken,
    String refreshToken,
    Long userId,
    Long orgId,
    String role,
    String name
) {}
```

- [ ] **Step 2: Escrever testes para AuthService (RED)**

```java
package com.profitoptimizer.api;

import com.profitoptimizer.api.dto.LoginRequest;
import com.profitoptimizer.api.dto.RegisterRequest;
import com.profitoptimizer.api.dto.AuthResponse;
import com.profitoptimizer.api.service.AuthService;
import com.profitoptimizer.shared.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.*;

class AuthServiceTest extends BaseIntegrationTest {

    @Autowired AuthService authService;

    @Test
    void register_creates_user_org_and_returns_tokens() {
        var req = new RegisterRequest("user@test.com", "password123", "Bruno", "Minha Loja");
        AuthResponse resp = authService.register(req);

        assertThat(resp.accessToken()).isNotBlank();
        assertThat(resp.refreshToken()).isNotBlank();
        assertThat(resp.role()).isEqualTo("owner");
        assertThat(resp.orgId()).isPositive();
    }

    @Test
    void register_duplicate_email_throws() {
        var req = new RegisterRequest("dup@test.com", "password123", "X", "Loja X");
        authService.register(req);

        assertThatThrownBy(() -> authService.register(req))
            .isInstanceOf(ApiException.class)
            .hasMessageContaining("já cadastrado");
    }

    @Test
    void login_valid_credentials_returns_tokens() {
        authService.register(new RegisterRequest("login@test.com", "pass1234", "Y", "Loja Y"));
        AuthResponse resp = authService.login(new LoginRequest("login@test.com", "pass1234"));

        assertThat(resp.accessToken()).isNotBlank();
        assertThat(resp.userId()).isPositive();
    }

    @Test
    void login_wrong_password_throws() {
        authService.register(new RegisterRequest("wrong@test.com", "correct", "Z", "Loja Z"));

        assertThatThrownBy(() -> authService.login(new LoginRequest("wrong@test.com", "incorrect")))
            .isInstanceOf(ApiException.class);
    }
}
```

- [ ] **Step 3: Rodar — deve FALHAR (AuthService não existe)**

```bash
cd backend && mvn -pl profit-api test -Dtest=AuthServiceTest -q 2>&1 | tail -5
```

Expected: compilation error.

- [ ] **Step 4: Criar `AuthService.java`**

```java
package com.profitoptimizer.api.service;

import com.profitoptimizer.api.dto.AuthResponse;
import com.profitoptimizer.api.dto.LoginRequest;
import com.profitoptimizer.api.dto.RegisterRequest;
import com.profitoptimizer.persistence.entity.*;
import com.profitoptimizer.persistence.repository.*;
import com.profitoptimizer.shared.exception.ApiException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@Service
public class AuthService {

    private final UserRepository userRepo;
    private final OrganizationRepository orgRepo;
    private final OrganizationMemberRepository memberRepo;
    private final RefreshTokenRepository tokenRepo;
    private final PasswordEncoder encoder;
    private final TokenService tokenService;
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserRepository userRepo, OrganizationRepository orgRepo,
                       OrganizationMemberRepository memberRepo,
                       RefreshTokenRepository tokenRepo,
                       PasswordEncoder encoder, TokenService tokenService) {
        this.userRepo = userRepo;
        this.orgRepo = orgRepo;
        this.memberRepo = memberRepo;
        this.tokenRepo = tokenRepo;
        this.encoder = encoder;
        this.tokenService = tokenService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepo.existsByEmail(req.email())) {
            throw ApiException.badRequest("E-mail já cadastrado");
        }

        User user = new User();
        user.setEmail(req.email());
        user.setPasswordHash(encoder.encode(req.password()));
        user.setName(req.name());
        userRepo.save(user);

        Organization org = new Organization();
        org.setName(req.organizationName());
        orgRepo.save(org);

        OrganizationMember member = new OrganizationMember();
        member.setOrgId(org.getId());
        member.setUserId(user.getId());
        member.setRole(OrganizationMember.Role.owner);
        memberRepo.save(member);

        return buildAuthResponse(user, org.getId(), "owner");
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        User user = userRepo.findByEmail(req.email())
                .orElseThrow(() -> ApiException.unauthorized("Credenciais inválidas"));

        if (!encoder.matches(req.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Credenciais inválidas");
        }

        user.setLastLoginAt(Instant.now());
        userRepo.save(user);

        OrganizationMember member = memberRepo.findByUserId(user.getId()).stream()
                .findFirst()
                .orElseThrow(() -> ApiException.unauthorized("Usuário sem organização"));

        return buildAuthResponse(user, member.getOrgId(), member.getRole().name());
    }

    private AuthResponse buildAuthResponse(User user, Long orgId, String role) {
        String accessToken = tokenService.generateAccessToken(user.getId(), orgId, role);
        String rawRefresh = generateRawToken();
        String refreshHash = sha256(rawRefresh);

        RefreshToken rt = new RefreshToken();
        rt.setUserId(user.getId());
        rt.setTokenHash(refreshHash);
        rt.setExpiresAt(Instant.now().plus(7, ChronoUnit.DAYS));
        tokenRepo.save(rt);

        return new AuthResponse(accessToken, rawRefresh, user.getId(), orgId, role, user.getName());
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
```

- [ ] **Step 5: Rodar testes — devem PASSAR**

```bash
cd backend && mvn -pl profit-api test -Dtest=AuthServiceTest -q
```

Expected: `Tests run: 4, Failures: 0`.

---

## Task 9: AuthController + GlobalExceptionHandler

**Files:**
- Create: `backend/profit-api/src/main/java/com/profitoptimizer/api/controller/AuthController.java`
- Create: `backend/profit-api/src/main/java/com/profitoptimizer/api/controller/GlobalExceptionHandler.java`
- Create: `backend/profit-api/src/test/java/com/profitoptimizer/api/AuthControllerTest.java`

- [ ] **Step 1: Escrever teste de integração para o endpoint (RED)**

```java
package com.profitoptimizer.api;

import com.profitoptimizer.api.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuthControllerTest extends BaseIntegrationTest {

    @Autowired TestRestTemplate http;

    @Test
    void POST_register_returns_201_with_tokens() {
        var body = Map.of(
            "email", "ctrl@test.com",
            "password", "pass1234",
            "name", "Ctrl User",
            "organizationName", "Ctrl Store"
        );
        ResponseEntity<Map> resp = http.postForEntity(
            "http://localhost:" + port + "/api/auth/register",
            new HttpEntity<>(body, jsonHeaders()),
            Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody()).containsKey("accessToken");
        assertThat(resp.getBody()).containsKey("refreshToken");
    }

    @Test
    void POST_register_duplicate_returns_400() {
        var body = Map.of("email","dup2@test.com","password","pass1234",
                          "name","X","organizationName","Y");
        var headers = jsonHeaders();
        http.postForEntity("http://localhost:" + port + "/api/auth/register",
                           new HttpEntity<>(body, headers), Map.class);

        ResponseEntity<Map> resp = http.postForEntity(
            "http://localhost:" + port + "/api/auth/register",
            new HttpEntity<>(body, headers), Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private HttpHeaders jsonHeaders() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }
}
```

- [ ] **Step 2: Criar `AuthController.java`**

```java
package com.profitoptimizer.api.controller;

import com.profitoptimizer.api.dto.AuthResponse;
import com.profitoptimizer.api.dto.LoginRequest;
import com.profitoptimizer.api.dto.RegisterRequest;
import com.profitoptimizer.api.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return authService.register(req);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }
}
```

- [ ] **Step 3: Criar `GlobalExceptionHandler.java`**

```java
package com.profitoptimizer.api.controller;

import com.profitoptimizer.shared.exception.ApiException;
import com.profitoptimizer.shared.exception.ErrorResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApi(ApiException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(ErrorResponse.of(ex.getCode(), ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of("VALIDATION_ERROR", msg));
    }
}
```

- [ ] **Step 4: Rodar testes**

```bash
cd backend && mvn -pl profit-api test -Dtest=AuthControllerTest -q
```

Expected: `Tests run: 2, Failures: 0`.

- [ ] **Step 5: Rodar todos os testes do backend**

```bash
cd backend && mvn test -q
```

Expected: `BUILD SUCCESS`, zero falhas.

- [ ] **Step 6: Commit**

```bash
git add backend/
git commit -m "feat: JWT auth (register, login) with multi-tenant RLS"
```

---

## Task 10: Frontend — Scaffold Vite + React + Tailwind + shadcn

**Files:**
- Create: `frontend/package.json`
- Create: `frontend/vite.config.ts`
- Create: `frontend/tailwind.config.ts`
- Create: `frontend/src/main.tsx`
- Create: `frontend/src/App.tsx`
- Create: `frontend/src/lib/api.ts`
- Create: `frontend/src/lib/queryClient.ts`
- Create: `frontend/src/types/auth.ts`

- [ ] **Step 1: Criar o projeto Vite**

```bash
cd frontend
npm create vite@latest . -- --template react-ts
npm install
```

- [ ] **Step 2: Instalar dependências**

```bash
npm install \
  @tanstack/react-query@5 \
  react-router-dom@6 \
  axios \
  class-variance-authority \
  clsx \
  tailwind-merge \
  lucide-react

npm install -D \
  tailwindcss \
  postcss \
  autoprefixer \
  @types/node

npx tailwindcss init -p
```

- [ ] **Step 3: Instalar shadcn/ui**

```bash
npx shadcn@latest init
# Quando perguntado:
# Style: Default
# Base color: Neutral
# CSS variables: yes
```

Adicionar componentes necessários:

```bash
npx shadcn@latest add button card input badge tabs label
```

- [ ] **Step 4: Configurar tema Gruvbox em `tailwind.config.ts`**

```typescript
import type { Config } from "tailwindcss";

const config: Config = {
  darkMode: ["class"],
  content: ["./index.html", "./src/**/*.{ts,tsx}"],
  theme: {
    extend: {
      colors: {
        gruvbox: {
          bg:         "#282828",
          "bg-soft":  "#32302f",
          "bg-hard":  "#1d2021",
          fg:         "#ebdbb2",
          "fg-muted": "#a89984",
          aqua:       "#8ec07c",
          yellow:     "#fabd2f",
          red:        "#fb4934",
          orange:     "#fe8019",
          blue:       "#83a598",
          border:     "#3c3836",
        },
      },
    },
  },
  plugins: [],
};

export default config;
```

Atualizar `src/index.css`:

```css
@tailwind base;
@tailwind components;
@tailwind utilities;

:root {
  --background: #282828;
  --surface:    #32302f;
  --surface-2:  #1d2021;
  --fg:         #ebdbb2;
  --fg-muted:   #a89984;
  --accent:     #8ec07c;
  --danger:     #fb4934;
  --warning:    #fabd2f;
  --info:       #83a598;
  --border:     #3c3836;
}

body {
  background-color: var(--background);
  color: var(--fg);
  font-family: 'Inter', system-ui, sans-serif;
}
```

- [ ] **Step 5: Criar `src/types/auth.ts`**

```typescript
export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  userId: number;
  orgId: number;
  role: string;
  name: string;
}

export interface AuthUser {
  userId: number;
  orgId: number;
  role: string;
  name: string;
}
```

- [ ] **Step 6: Criar `src/lib/api.ts`**

```typescript
import axios from "axios";

const API_BASE = import.meta.env.VITE_API_URL ?? "http://localhost:8080";

export const api = axios.create({ baseURL: API_BASE });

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

export const authApi = {
  register: (data: { email: string; password: string; name: string; organizationName: string }) =>
    api.post("/api/auth/register", data).then((r) => r.data),
  login: (data: { email: string; password: string }) =>
    api.post("/api/auth/login", data).then((r) => r.data),
};
```

- [ ] **Step 7: Criar `src/lib/queryClient.ts`**

```typescript
import { QueryClient } from "@tanstack/react-query";

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 1000 * 60,
      retry: 1,
    },
  },
});
```

- [ ] **Step 8: Criar `src/main.tsx`**

```tsx
import React from "react";
import ReactDOM from "react-dom/client";
import { QueryClientProvider } from "@tanstack/react-query";
import { queryClient } from "./lib/queryClient";
import App from "./App";
import "./index.css";

ReactDOM.createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    <QueryClientProvider client={queryClient}>
      <App />
    </QueryClientProvider>
  </React.StrictMode>
);
```

---

## Task 11: Frontend — Auth Pages (Login + Register)

**Files:**
- Create: `frontend/src/hooks/useAuth.ts`
- Create: `frontend/src/pages/LoginPage.tsx`
- Create: `frontend/src/pages/RegisterPage.tsx`
- Create: `frontend/src/App.tsx`

- [ ] **Step 1: Criar `src/hooks/useAuth.ts`**

```typescript
import { useMutation } from "@tanstack/react-query";
import { useNavigate } from "react-router-dom";
import { authApi } from "../lib/api";
import type { AuthResponse } from "../types/auth";

function persistAuth(data: AuthResponse) {
  localStorage.setItem("accessToken", data.accessToken);
  localStorage.setItem("refreshToken", data.refreshToken);
  localStorage.setItem("userId", String(data.userId));
  localStorage.setItem("orgId", String(data.orgId));
  localStorage.setItem("name", data.name);
}

export function useLogin() {
  const navigate = useNavigate();
  return useMutation({
    mutationFn: authApi.login,
    onSuccess: (data: AuthResponse) => {
      persistAuth(data);
      navigate("/dashboard");
    },
  });
}

export function useRegister() {
  const navigate = useNavigate();
  return useMutation({
    mutationFn: authApi.register,
    onSuccess: (data: AuthResponse) => {
      persistAuth(data);
      navigate("/dashboard");
    },
  });
}

export function useLogout() {
  const navigate = useNavigate();
  return () => {
    localStorage.clear();
    navigate("/login");
  };
}

export function isAuthenticated(): boolean {
  return !!localStorage.getItem("accessToken");
}
```

- [ ] **Step 2: Criar `src/pages/LoginPage.tsx`**

```tsx
import { useState } from "react";
import { Link } from "react-router-dom";
import { useLogin } from "../hooks/useAuth";
import { Button } from "../components/ui/button";
import { Input } from "../components/ui/input";
import { Label } from "../components/ui/label";
import { Card, CardContent, CardHeader, CardTitle } from "../components/ui/card";

export default function LoginPage() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const login = useLogin();

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    login.mutate({ email, password });
  }

  return (
    <div className="min-h-screen flex items-center justify-center"
         style={{ background: "var(--background)" }}>
      <Card className="w-full max-w-md"
            style={{ background: "var(--surface)", border: "1px solid var(--border)" }}>
        <CardHeader>
          <CardTitle style={{ color: "var(--fg)" }}>
            <span style={{ color: "var(--accent)" }}>Profit</span>Optimizer
          </CardTitle>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <Label style={{ color: "var(--fg-muted)" }}>E-mail</Label>
              <Input
                type="email" required value={email}
                onChange={(e) => setEmail(e.target.value)}
                style={{ background: "var(--bg-hard)", borderColor: "var(--border)", color: "var(--fg)" }}
              />
            </div>
            <div>
              <Label style={{ color: "var(--fg-muted)" }}>Senha</Label>
              <Input
                type="password" required value={password}
                onChange={(e) => setPassword(e.target.value)}
                style={{ background: "var(--bg-hard)", borderColor: "var(--border)", color: "var(--fg)" }}
              />
            </div>
            {login.isError && (
              <p style={{ color: "var(--danger)", fontSize: "0.875rem" }}>
                Credenciais inválidas
              </p>
            )}
            <Button type="submit" className="w-full" disabled={login.isPending}
                    style={{ background: "var(--accent)", color: "#1d2021" }}>
              {login.isPending ? "Entrando..." : "Entrar"}
            </Button>
            <p style={{ color: "var(--fg-muted)", textAlign: "center", fontSize: "0.875rem" }}>
              Sem conta? <Link to="/register" style={{ color: "var(--accent)" }}>Criar conta</Link>
            </p>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
```

- [ ] **Step 3: Criar `src/pages/RegisterPage.tsx`**

```tsx
import { useState } from "react";
import { Link } from "react-router-dom";
import { useRegister } from "../hooks/useAuth";
import { Button } from "../components/ui/button";
import { Input } from "../components/ui/input";
import { Label } from "../components/ui/label";
import { Card, CardContent, CardHeader, CardTitle } from "../components/ui/card";

export default function RegisterPage() {
  const [form, setForm] = useState({ email: "", password: "", name: "", organizationName: "" });
  const register = useRegister();

  const set = (key: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setForm((f) => ({ ...f, [key]: e.target.value }));

  return (
    <div className="min-h-screen flex items-center justify-center"
         style={{ background: "var(--background)" }}>
      <Card className="w-full max-w-md"
            style={{ background: "var(--surface)", border: "1px solid var(--border)" }}>
        <CardHeader>
          <CardTitle style={{ color: "var(--fg)" }}>Criar sua conta</CardTitle>
        </CardHeader>
        <CardContent>
          <form onSubmit={(e) => { e.preventDefault(); register.mutate(form); }}
                className="space-y-4">
            {(["name", "email", "organizationName", "password"] as const).map((field) => (
              <div key={field}>
                <Label style={{ color: "var(--fg-muted)" }}>
                  {{ name: "Nome", email: "E-mail", organizationName: "Nome da Loja", password: "Senha" }[field]}
                </Label>
                <Input
                  type={field === "password" ? "password" : field === "email" ? "email" : "text"}
                  required value={form[field]} onChange={set(field)}
                  style={{ background: "var(--bg-hard)", borderColor: "var(--border)", color: "var(--fg)" }}
                />
              </div>
            ))}
            {register.isError && (
              <p style={{ color: "var(--danger)", fontSize: "0.875rem" }}>
                Erro ao criar conta. Tente outro e-mail.
              </p>
            )}
            <Button type="submit" className="w-full" disabled={register.isPending}
                    style={{ background: "var(--accent)", color: "#1d2021" }}>
              {register.isPending ? "Criando..." : "Criar Conta"}
            </Button>
            <p style={{ color: "var(--fg-muted)", textAlign: "center", fontSize: "0.875rem" }}>
              Já tem conta? <Link to="/login" style={{ color: "var(--accent)" }}>Entrar</Link>
            </p>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
```

---

## Task 12: Frontend — Layout Top Nav + TabBar + Gruvbox

**Files:**
- Create: `frontend/src/components/layout/TopNav.tsx`
- Create: `frontend/src/components/layout/TabBar.tsx`
- Create: `frontend/src/components/layout/DashboardLayout.tsx`
- Create: `frontend/src/pages/dashboard/DashboardPage.tsx`
- Create: `frontend/src/pages/dashboard/SkuPage.tsx`
- Create: `frontend/src/pages/dashboard/InsightsPage.tsx`
- Create: `frontend/src/pages/dashboard/SettingsPage.tsx`
- Create: `frontend/src/App.tsx`

- [ ] **Step 1: Criar `TopNav.tsx`**

```tsx
import { useLogout } from "../../hooks/useAuth";
import { Badge } from "../ui/badge";

interface TopNavProps { alertCount?: number; }

export default function TopNav({ alertCount = 0 }: TopNavProps) {
  const logout = useLogout();
  const name = localStorage.getItem("name") ?? "Usuário";

  return (
    <header style={{
      background: "var(--surface-2)", borderBottom: "1px solid var(--border)",
      padding: "0 1.5rem", height: "52px",
      display: "flex", alignItems: "center", gap: "1rem",
      position: "sticky", top: 0, zIndex: 50,
    }}>
      <div style={{ display: "flex", alignItems: "center", gap: "0.5rem" }}>
        <div style={{
          width: 24, height: 24, background: "var(--accent)",
          borderRadius: 6, flexShrink: 0,
        }} />
        <span style={{ fontWeight: 700, color: "var(--fg)", fontSize: "0.95rem" }}>
          <span style={{ color: "var(--accent)" }}>Profit</span>Optimizer
        </span>
      </div>

      <div style={{ flex: 1 }} />

      {alertCount > 0 && (
        <span style={{
          fontSize: "0.75rem", color: "var(--danger)",
          background: "#fb493420", padding: "2px 10px",
          borderRadius: 999, border: "1px solid #fb493440", fontWeight: 600,
        }}>
          ⚠ {alertCount} alertas
        </span>
      )}

      <button onClick={logout} style={{
        background: "none", border: "none", cursor: "pointer",
        color: "var(--fg-muted)", fontSize: "0.85rem",
      }}>
        {name} · Sair
      </button>
    </header>
  );
}
```

- [ ] **Step 2: Criar `TabBar.tsx`**

```tsx
import { NavLink } from "react-router-dom";

const TABS = [
  { to: "/dashboard", label: "Dashboard" },
  { to: "/dashboard/sku", label: "Lucro por SKU" },
  { to: "/dashboard/insights", label: "Insights IA" },
  { to: "/dashboard/settings", label: "Configurações" },
];

export default function TabBar() {
  return (
    <nav style={{
      background: "var(--background)", borderBottom: "1px solid var(--border)",
      display: "flex", padding: "0 1.5rem",
    }}>
      {TABS.map(({ to, label }) => (
        <NavLink key={to} to={to} end={to === "/dashboard"}
          style={({ isActive }) => ({
            padding: "0.6rem 1rem",
            fontSize: "0.85rem",
            color: isActive ? "var(--fg)" : "var(--fg-muted)",
            borderBottom: isActive ? "2px solid var(--accent)" : "2px solid transparent",
            textDecoration: "none",
            transition: "color 0.15s",
          })}>
          {label}
        </NavLink>
      ))}
    </nav>
  );
}
```

- [ ] **Step 3: Criar `DashboardLayout.tsx`**

```tsx
import { Navigate, Outlet } from "react-router-dom";
import { isAuthenticated } from "../../hooks/useAuth";
import TopNav from "./TopNav";
import TabBar from "./TabBar";

export default function DashboardLayout() {
  if (!isAuthenticated()) return <Navigate to="/login" replace />;

  return (
    <div style={{ minHeight: "100vh", background: "var(--background)" }}>
      <TopNav alertCount={3} />
      <TabBar />
      <main style={{ padding: "1.5rem" }}>
        <Outlet />
      </main>
    </div>
  );
}
```

- [ ] **Step 4: Criar páginas placeholder**

```tsx
// DashboardPage.tsx
export default function DashboardPage() {
  return (
    <div style={{ color: "var(--fg-muted)", textAlign: "center", marginTop: "4rem" }}>
      <p style={{ fontSize: "1.5rem" }}>📊 Dashboard</p>
      <p>KPIs + Alert Strip + Gráfico — Fase 1</p>
    </div>
  );
}
```

```tsx
// SkuPage.tsx
export default function SkuPage() {
  return (
    <div style={{ color: "var(--fg-muted)", textAlign: "center", marginTop: "4rem" }}>
      <p style={{ fontSize: "1.5rem" }}>💰 Lucro por SKU</p>
      <p>Tabela + Scatter ROAS×Margem — Fase 1</p>
    </div>
  );
}
```

```tsx
// InsightsPage.tsx
export default function InsightsPage() {
  return (
    <div style={{ color: "var(--fg-muted)", textAlign: "center", marginTop: "4rem" }}>
      <p style={{ fontSize: "1.5rem" }}>💡 Insights IA</p>
      <p>Feed vertical de alertas — Fase 2</p>
    </div>
  );
}
```

```tsx
// SettingsPage.tsx
export default function SettingsPage() {
  return (
    <div style={{ color: "var(--fg-muted)", textAlign: "center", marginTop: "4rem" }}>
      <p style={{ fontSize: "1.5rem" }}>⚙️ Configurações</p>
      <p>Integrações + Fiscal + Perfil — Fase 1</p>
    </div>
  );
}
```

- [ ] **Step 5: Criar `src/App.tsx` com rotas**

```tsx
import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";
import LoginPage from "./pages/LoginPage";
import RegisterPage from "./pages/RegisterPage";
import DashboardLayout from "./components/layout/DashboardLayout";
import DashboardPage from "./pages/dashboard/DashboardPage";
import SkuPage from "./pages/dashboard/SkuPage";
import InsightsPage from "./pages/dashboard/InsightsPage";
import SettingsPage from "./pages/dashboard/SettingsPage";

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/dashboard" element={<DashboardLayout />}>
          <Route index element={<DashboardPage />} />
          <Route path="sku" element={<SkuPage />} />
          <Route path="insights" element={<InsightsPage />} />
          <Route path="settings" element={<SettingsPage />} />
        </Route>
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
```

- [ ] **Step 6: Criar `frontend/.env.local`**

```
VITE_API_URL=http://localhost:8080
```

- [ ] **Step 7: Testar o frontend**

```bash
cd frontend && npm run dev
```

Navegar para `http://localhost:5173/register`, criar conta, verificar redirect para `/dashboard` com TopNav + TabBar Gruvbox visíveis.

- [ ] **Step 8: Build de produção sem erros**

```bash
npm run build
```

Expected: `dist/` gerado sem erros TypeScript.

---

## Task 13: Iniciar o Backend e Smoke Test End-to-End

**Files:** nenhum novo — verificação de integração.

- [ ] **Step 1: Garantir que infra está rodando**

```bash
cd infra && docker compose ps
```

Expected: postgres, redis, rabbitmq, mailhog todos `running`.

- [ ] **Step 2: Subir o backend**

```bash
cd backend && mvn -pl profit-api spring-boot:run -Dspring-boot.run.profiles=local
```

Expected: `Started ProfitOptimizerApplication` sem erros. Flyway aplica `V001`–`V004`.

- [ ] **Step 3: Smoke test — register via curl**

```bash
curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"smoke@test.com","password":"pass1234","name":"Smoke","organizationName":"Smoke Store"}' \
  | jq '{accessToken: .accessToken[0:20], orgId: .orgId, role: .role}'
```

Expected:
```json
{
  "accessToken": "<primeiros 20 chars>",
  "orgId": 1,
  "role": "owner"
}
```

- [ ] **Step 4: Smoke test — endpoint protegido sem token retorna 401**

```bash
curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/api/organizations
```

Expected: `401`.

- [ ] **Step 5: Health check**

```bash
curl -s http://localhost:8080/actuator/health | jq .status
```

Expected: `"UP"`.

- [ ] **Step 6: Commit final da Phase 0**

```bash
cd ..
git add frontend/ backend/
git commit -m "feat: Phase 0 complete — auth, RLS, React scaffold with Gruvbox theme"
```

---

## Self-Review

**Spec coverage:**
- [x] Monorepo Maven multi-module
- [x] Docker Compose (Postgres+Timescale, Redis, RabbitMQ, Mailhog)
- [x] Spring Boot 3.3+ com virtual threads
- [x] AuthN/AuthZ (cadastro, login, JWT)
- [x] Multi-tenant RLS + TenantContextFilter
- [x] React scaffold + tema Gruvbox dark
- [x] Rotas protegidas
- [x] Observabilidade base (Actuator health)
- [x] Logs estruturados — *nota: Logback JSON config não detalhada acima; adicione `logback-spring.xml` com `JsonEncoder` do Logstash se necessário para Phase 1.*

**Placeholder scan:** nenhum TBD/TODO nos passos acima.

**Type consistency:** `AuthResponse` record Java ↔ `AuthResponse` TypeScript interface coincidem nos campos `accessToken`, `refreshToken`, `userId`, `orgId`, `role`, `name`. `TenantContextHolder.get()` retorna `Long` — consumido como `Long` no Aspect e no Filter.
