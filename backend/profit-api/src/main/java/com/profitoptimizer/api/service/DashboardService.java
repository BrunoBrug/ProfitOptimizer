package com.profitoptimizer.api.service;

import com.profitoptimizer.api.dto.ChartPointResponse;
import com.profitoptimizer.api.dto.KpiResponse;
import com.profitoptimizer.shared.TenantContextHolder;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final NamedParameterJdbcTemplate namedJdbc;

    public DashboardService(NamedParameterJdbcTemplate namedJdbc) {
        this.namedJdbc = namedJdbc;
    }

    @Transactional(readOnly = true)
    public KpiResponse getKpis(int days) {
        Long orgId = TenantContextHolder.get();
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1);
        LocalDate prevEnd = start.minusDays(1);
        LocalDate prevStart = prevEnd.minusDays(days - 1);

        var params = new MapSqlParameterSource()
            .addValue("orgId", orgId)
            .addValue("start", start)
            .addValue("end", end);

        Map<String, Object> cur = namedJdbc.queryForMap("""
            SELECT
                COALESCE(SUM(net_profit), 0)                                          AS net_profit,
                COALESCE(SUM(ad_spend), 0)                                            AS ad_spend,
                COALESCE(SUM(revenue), 0)                                             AS revenue,
                CASE WHEN COALESCE(SUM(revenue), 0) = 0 THEN 0
                     ELSE ROUND(SUM(net_profit) / SUM(revenue) * 100, 2) END          AS avg_margin,
                COUNT(DISTINCT variant_id)                                             AS sku_count,
                COUNT(DISTINCT CASE WHEN net_profit < 0 THEN variant_id END)          AS loss_skus
            FROM profit_ledger
            WHERE org_id = :orgId AND day BETWEEN :start AND :end
            """, params);

        var prevParams = new MapSqlParameterSource()
            .addValue("orgId", orgId)
            .addValue("start", prevStart)
            .addValue("end", prevEnd);

        Map<String, Object> prev = namedJdbc.queryForMap("""
            SELECT
                COALESCE(SUM(net_profit), 0) AS net_profit,
                COALESCE(SUM(revenue), 0)    AS revenue,
                CASE WHEN COALESCE(SUM(revenue), 0) = 0 THEN 0
                     ELSE ROUND(SUM(net_profit) / SUM(revenue) * 100, 2) END AS avg_margin
            FROM profit_ledger
            WHERE org_id = :orgId AND day BETWEEN :start AND :end
            """, prevParams);

        BigDecimal curProfit  = toBD(cur.get("net_profit"));
        BigDecimal prevProfit = toBD(prev.get("net_profit"));
        BigDecimal curRevenue = toBD(cur.get("revenue"));
        BigDecimal curAdSpend = toBD(cur.get("ad_spend"));
        BigDecimal curMargin  = toBD(cur.get("avg_margin"));
        BigDecimal prevMargin = toBD(prev.get("avg_margin"));

        BigDecimal profitDelta = prevProfit.compareTo(BigDecimal.ZERO) == 0
            ? BigDecimal.ZERO
            : curProfit.subtract(prevProfit)
                .divide(prevProfit.abs(), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));

        BigDecimal marginDelta = curMargin.subtract(prevMargin).setScale(2, RoundingMode.HALF_UP);

        BigDecimal realRoas = curAdSpend.compareTo(BigDecimal.ZERO) == 0
            ? BigDecimal.ZERO
            : curRevenue.divide(curAdSpend, 2, RoundingMode.HALF_UP);

        return new KpiResponse(
            curProfit.setScale(2, RoundingMode.HALF_UP),
            profitDelta.setScale(2, RoundingMode.HALF_UP),
            curMargin,
            marginDelta,
            curAdSpend.setScale(2, RoundingMode.HALF_UP),
            realRoas,
            toLong(cur.get("sku_count")),
            toLong(cur.get("loss_skus"))
        );
    }

    @Transactional(readOnly = true)
    public List<ChartPointResponse> getChart(int days) {
        Long orgId = TenantContextHolder.get();
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1);

        return namedJdbc.query("""
            SELECT day,
                   SUM(net_profit) AS net_profit,
                   SUM(ad_spend)   AS ad_spend
            FROM profit_ledger
            WHERE org_id = :orgId AND day BETWEEN :start AND :end
            GROUP BY day
            ORDER BY day
            """,
            new MapSqlParameterSource()
                .addValue("orgId", orgId)
                .addValue("start", start)
                .addValue("end", end),
            (rs, row) -> new ChartPointResponse(
                rs.getObject("day", LocalDate.class),
                rs.getBigDecimal("net_profit"),
                rs.getBigDecimal("ad_spend")
            ));
    }

    private BigDecimal toBD(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal bd) return bd;
        return new BigDecimal(o.toString());
    }

    private long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Long l) return l;
        if (o instanceof Number n) return n.longValue();
        return Long.parseLong(o.toString());
    }
}
