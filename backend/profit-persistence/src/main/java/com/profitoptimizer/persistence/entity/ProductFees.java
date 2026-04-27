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
