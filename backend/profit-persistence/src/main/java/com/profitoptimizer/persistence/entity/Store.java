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
    @Column(name = "created_at", updatable = false, nullable = false)
    private Instant createdAt;
    @PrePersist
    protected void onCreate() { createdAt = Instant.now(); }

    public Long getId() { return id; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public Long getIntegrationId() { return integrationId; }
    public void setIntegrationId(Long integrationId) { this.integrationId = integrationId; }
    public String getExternalStoreId() { return externalStoreId; }
    public void setExternalStoreId(String externalStoreId) { this.externalStoreId = externalStoreId; }
    public String getDomain() { return domain; }
    public void setDomain(String domain) { this.domain = domain; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public Instant getCreatedAt() { return createdAt; }
}
