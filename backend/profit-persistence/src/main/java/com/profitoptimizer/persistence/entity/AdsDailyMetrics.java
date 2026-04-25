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
