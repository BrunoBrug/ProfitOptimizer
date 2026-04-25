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
    @Column(name = "name", length = 500)
    private String name;
    @Column(name = "channel_type", length = 50)
    private String channelType = "SHOPPING";
    @Column(name = "status", length = 30)
    private String status = "ENABLED";
    @Column(name = "budget_micros")
    private Long budgetMicros;

    public Long getId() { return id; }
    public Long getAdsAccountId() { return adsAccountId; }
    public void setAdsAccountId(Long adsAccountId) { this.adsAccountId = adsAccountId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getBudgetMicros() { return budgetMicros; }
    public void setBudgetMicros(Long b) { this.budgetMicros = b; }
    public String getChannelType() { return channelType; }
    public void setChannelType(String t) { this.channelType = t; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
}
