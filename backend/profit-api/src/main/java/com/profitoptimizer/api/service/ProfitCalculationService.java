package com.profitoptimizer.api.service;

import com.profitoptimizer.persistence.repository.ProductFeesRepository;
import com.profitoptimizer.persistence.repository.TaxRuleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class ProfitCalculationService {

    private static final Logger log = LoggerFactory.getLogger(ProfitCalculationService.class);

    private final NamedParameterJdbcTemplate namedJdbc;
    private final ProductFeesRepository feesRepo;
    private final TaxRuleRepository taxRepo;

    public ProfitCalculationService(NamedParameterJdbcTemplate namedJdbc,
                                    ProductFeesRepository feesRepo,
                                    TaxRuleRepository taxRepo) {
        this.namedJdbc = namedJdbc;
        this.feesRepo = feesRepo;
        this.taxRepo = taxRepo;
    }

    @Transactional
    public void recalculate(Long orgId, LocalDate startDate, LocalDate endDate) {
        log.info("Calculating profit for org={} from {} to {}", orgId, startDate, endDate);

        BigDecimal feePct = feesRepo.findFirstByOrgIdOrderByEffectiveFromDesc(orgId)
            .map(f -> f.getGatewayFeePct().add(f.getPlatformFeePct()))
            .orElse(new BigDecimal("0.05"));

        BigDecimal taxPct = taxRepo.findFirstByOrgIdOrderByEffectiveFromDesc(orgId)
            .map(t -> t.getAliquotaPct())
            .orElse(new BigDecimal("0.08"));

        String sql = """
            INSERT INTO profit_ledger
                (day, org_id, variant_id, revenue, units_sold, cmv, fees, taxes, ad_spend, net_profit, margin_pct)
            SELECT
                soi.order_date                                                              AS day,
                :orgId                                                                      AS org_id,
                soi.variant_id,
                SUM(soi.unit_price * soi.qty - soi.discount)                              AS revenue,
                SUM(soi.qty)                                                               AS units_sold,
                SUM(COALESCE(pc.cost_unit, 0) * soi.qty)                                 AS cmv,
                SUM(soi.unit_price * soi.qty - soi.discount) * :feePct                   AS fees,
                SUM(soi.unit_price * soi.qty - soi.discount) * :taxPct                   AS taxes,
                COALESCE(adm.ad_spend_sum, 0)                                             AS ad_spend,
                SUM(soi.unit_price * soi.qty - soi.discount)
                    - SUM(COALESCE(pc.cost_unit, 0) * soi.qty)
                    - SUM(soi.unit_price * soi.qty - soi.discount) * :feePct
                    - SUM(soi.unit_price * soi.qty - soi.discount) * :taxPct
                    - COALESCE(adm.ad_spend_sum, 0)                                       AS net_profit,
                CASE WHEN SUM(soi.unit_price * soi.qty - soi.discount) = 0 THEN 0
                     ELSE ROUND(
                         (SUM(soi.unit_price * soi.qty - soi.discount)
                          - SUM(COALESCE(pc.cost_unit, 0) * soi.qty)
                          - SUM(soi.unit_price * soi.qty - soi.discount) * :feePct
                          - SUM(soi.unit_price * soi.qty - soi.discount) * :taxPct
                          - COALESCE(adm.ad_spend_sum, 0))
                         / SUM(soi.unit_price * soi.qty - soi.discount) * 100, 4)
                END                                                                        AS margin_pct
            FROM sales_order_items soi
            LEFT JOIN LATERAL (
                SELECT cost_unit FROM product_costs
                WHERE variant_id = soi.variant_id AND effective_from <= soi.order_date
                ORDER BY effective_from DESC LIMIT 1
            ) pc ON TRUE
            LEFT JOIN LATERAL (
                SELECT SUM(cost_micros) / 1000000.0 AS ad_spend_sum
                FROM ads_daily_metrics
                WHERE variant_id = soi.variant_id AND day = soi.order_date
            ) adm ON TRUE
            WHERE soi.org_id = :orgId
              AND soi.order_date BETWEEN :startDate AND :endDate
            GROUP BY soi.order_date, soi.variant_id, adm.ad_spend_sum
            ON CONFLICT (day, variant_id) DO UPDATE SET
                revenue    = EXCLUDED.revenue,
                units_sold = EXCLUDED.units_sold,
                cmv        = EXCLUDED.cmv,
                fees       = EXCLUDED.fees,
                taxes      = EXCLUDED.taxes,
                ad_spend   = EXCLUDED.ad_spend,
                net_profit = EXCLUDED.net_profit,
                margin_pct = EXCLUDED.margin_pct
            """;

        var params = new MapSqlParameterSource()
            .addValue("orgId", orgId)
            .addValue("feePct", feePct)
            .addValue("taxPct", taxPct)
            .addValue("startDate", startDate)
            .addValue("endDate", endDate);

        int rows = namedJdbc.update(sql, params);
        log.info("profit_ledger UPSERT: {} rows for org={}", rows, orgId);
    }
}
