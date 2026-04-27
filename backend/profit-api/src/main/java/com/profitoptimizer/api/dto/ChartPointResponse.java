package com.profitoptimizer.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ChartPointResponse(LocalDate day, BigDecimal netProfit, BigDecimal adSpend) {}
