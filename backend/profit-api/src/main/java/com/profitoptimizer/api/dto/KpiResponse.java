package com.profitoptimizer.api.dto;

import java.math.BigDecimal;

public record KpiResponse(
    BigDecimal netProfit,
    BigDecimal netProfitDeltaPct,
    BigDecimal avgMargin,
    BigDecimal avgMarginDeltaPp,
    BigDecimal adSpend,
    BigDecimal realRoas,
    long skuCount,
    long skusWithNegativeProfit
) {}
