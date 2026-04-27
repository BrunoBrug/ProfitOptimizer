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
