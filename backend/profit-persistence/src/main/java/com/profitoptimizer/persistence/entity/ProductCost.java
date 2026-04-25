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
