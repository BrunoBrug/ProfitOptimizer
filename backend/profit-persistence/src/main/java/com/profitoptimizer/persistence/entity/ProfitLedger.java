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
