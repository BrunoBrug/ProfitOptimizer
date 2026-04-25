package com.profitoptimizer.persistence.repository;

import com.profitoptimizer.persistence.entity.SalesOrderItem;
import com.profitoptimizer.persistence.entity.SalesOrderItemId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalesOrderItemRepository extends JpaRepository<SalesOrderItem, SalesOrderItemId> {}
