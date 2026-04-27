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
