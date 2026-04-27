package com.profitoptimizer.api.dto;

import java.math.BigDecimal;

public record SkuProfitResponse(
    Long variantId,
    String productTitle,
    String sku,
    BigDecimal revenue,
    int unitsSold,
    BigDecimal cmv,
    BigDecimal fees,
    BigDecimal taxes,
    BigDecimal adSpend,
    BigDecimal netProfit,
    BigDecimal marginPct
) {}
