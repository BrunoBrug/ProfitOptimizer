package com.profitoptimizer.persistence.repository;

import com.profitoptimizer.persistence.entity.AdsDailyMetrics;
import com.profitoptimizer.persistence.entity.AdsDailyMetricsId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdsDailyMetricsRepository extends JpaRepository<AdsDailyMetrics, AdsDailyMetricsId> {}
