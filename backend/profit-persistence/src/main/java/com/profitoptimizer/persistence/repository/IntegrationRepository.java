package com.profitoptimizer.persistence.repository;

import com.profitoptimizer.persistence.entity.Integration;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IntegrationRepository extends JpaRepository<Integration, Long> {}
