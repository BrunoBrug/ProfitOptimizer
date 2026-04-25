package com.profitoptimizer.api;

import com.profitoptimizer.api.service.MockSeedService;
import com.profitoptimizer.api.service.ProfitCalculationService;
import com.profitoptimizer.shared.TenantContextHolder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class Phase1IntegrationTest extends BaseIntegrationTest {

    @Autowired MockSeedService mockSeedService;
    @Autowired ProfitCalculationService profitCalcService;
    @Autowired JdbcTemplate jdbc;

    @Test
    void seedAndCalculateProducesLedgerEntries() {
        Long orgId = mockSeedService.ensureDemoOrg();
        TenantContextHolder.set(orgId);
        try {
            if (!mockSeedService.isAlreadySeeded(orgId)) {
                mockSeedService.seed(orgId);
            }
            LocalDate end = LocalDate.now();
            LocalDate start = end.minusDays(89);
            profitCalcService.recalculate(orgId, start, end);

            Integer ledgerCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM profit_ledger WHERE org_id = ?", Integer.class, orgId);
            assertThat(ledgerCount).isGreaterThanOrEqualTo(900);

            Integer lossCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM profit_ledger WHERE org_id = ? AND net_profit < 0",
                Integer.class, orgId);
            assertThat(lossCount).isGreaterThan(0);
        } finally {
            TenantContextHolder.clear();
        }
    }
}
