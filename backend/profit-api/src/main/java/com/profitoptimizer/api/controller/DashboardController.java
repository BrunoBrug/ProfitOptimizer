package com.profitoptimizer.api.controller;

import com.profitoptimizer.api.dto.ChartPointResponse;
import com.profitoptimizer.api.dto.KpiResponse;
import com.profitoptimizer.api.service.DashboardService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/kpis")
    public KpiResponse kpis(@RequestParam(defaultValue = "30") int days) {
        return dashboardService.getKpis(days);
    }

    @GetMapping("/chart")
    public List<ChartPointResponse> chart(@RequestParam(defaultValue = "30") int days) {
        return dashboardService.getChart(days);
    }
}
