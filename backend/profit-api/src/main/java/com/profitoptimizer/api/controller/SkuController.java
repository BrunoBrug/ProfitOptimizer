package com.profitoptimizer.api.controller;

import com.profitoptimizer.api.service.SkuService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/skus")
public class SkuController {

    private final SkuService skuService;

    public SkuController(SkuService skuService) {
        this.skuService = skuService;
    }

    @GetMapping("/profit")
    public Map<String, Object> skuProfit(
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "netProfit") String sort,
            @RequestParam(defaultValue = "all") String filter) {
        return skuService.getSkuProfit(days, page, size, sort, filter);
    }
}
