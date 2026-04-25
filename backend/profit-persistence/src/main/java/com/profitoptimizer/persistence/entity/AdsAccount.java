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
