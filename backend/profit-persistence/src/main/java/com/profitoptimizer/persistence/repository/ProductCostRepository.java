package com.profitoptimizer.persistence.repository;

import com.profitoptimizer.persistence.entity.ProductCost;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductCostRepository extends JpaRepository<ProductCost, Long> {}
