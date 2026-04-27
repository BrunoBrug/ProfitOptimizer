package com.profitoptimizer.api.service;

import com.profitoptimizer.api.dto.SkuProfitResponse;
import com.profitoptimizer.shared.TenantContextHolder;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class SkuService {

    private final NamedParameterJdbcTemplate namedJdbc;

    public SkuService(NamedParameterJdbcTemplate namedJdbc) {
        this.namedJdbc = namedJdbc;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getSkuProfit(int days, int page, int size,
                                            String sortBy, String filter) {
        Long orgId = TenantContextHolder.get();
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1);

        String filterClause = switch (filter) {
            case "profitable" -> "AND SUM(pl.net_profit) > 0";
            case "loss"       -> "AND SUM(pl.net_profit) < 0";
            case "no_data"    -> "AND COUNT(pl.day) = 0";
            default           -> "";
        };

        String sortColumn = switch (sortBy) {
            case "revenue"    -> "revenue";
            case "marginPct"  -> "margin_pct";
            case "adSpend"    -> "ad_spend";
            default           -> "net_profit";
        };

        String dataSql = "SELECT pv.id AS variant_id, p.title AS product_title, pv.sku, " +
            "SUM(pl.revenue) AS revenue, SUM(pl.units_sold) AS units_sold, " +
            "SUM(pl.cmv) AS cmv, SUM(pl.fees) AS fees, SUM(pl.taxes) AS taxes, " +
            "SUM(pl.ad_spend) AS ad_spend, SUM(pl.net_profit) AS net_profit, " +
            "CASE WHEN SUM(pl.revenue) = 0 THEN 0 " +
            "ELSE ROUND(SUM(pl.net_profit) / SUM(pl.revenue) * 100, 2) END AS margin_pct " +
            "FROM product_variants pv " +
            "JOIN products p ON pv.product_id = p.id " +
            "JOIN stores s ON p.store_id = s.id " +
            "LEFT JOIN profit_ledger pl " +
            "ON pl.variant_id = pv.id AND pl.org_id = :orgId AND pl.day BETWEEN :start AND :end " +
            "WHERE s.org_id = :orgId " +
            "GROUP BY pv.id, p.title, pv.sku " +
            filterClause + " " +
            "ORDER BY " + sortColumn + " DESC " +
            "LIMIT :size OFFSET :offset";

        String countSql = "SELECT COUNT(*) FROM product_variants pv " +
            "JOIN products p ON pv.product_id = p.id " +
            "JOIN stores s ON p.store_id = s.id " +
            "WHERE s.org_id = :orgId";

        var params = new MapSqlParameterSource()
            .addValue("orgId", orgId)
            .addValue("start", start)
            .addValue("end", end)
            .addValue("size", size)
            .addValue("offset", (long) page * size);

        List<SkuProfitResponse> content = namedJdbc.query(dataSql, params, (rs, row) ->
            new SkuProfitResponse(
                rs.getLong("variant_id"),
                rs.getString("product_title"),
                rs.getString("sku"),
                rs.getBigDecimal("revenue"),
                rs.getInt("units_sold"),
                rs.getBigDecimal("cmv"),
                rs.getBigDecimal("fees"),
                rs.getBigDecimal("taxes"),
                rs.getBigDecimal("ad_spend"),
                rs.getBigDecimal("net_profit"),
                rs.getBigDecimal("margin_pct")
            ));

        Long total = namedJdbc.queryForObject(countSql,
            new MapSqlParameterSource().addValue("orgId", orgId), Long.class);

        return Map.of(
            "content", content,
            "totalElements", total != null ? total : 0L,
            "totalPages", total != null ? (int) Math.ceil((double) total / size) : 0,
            "page", page,
            "size", size
        );
    }
}
