package com.profitoptimizer.persistence.repository;

import com.profitoptimizer.persistence.entity.TaxRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TaxRuleRepository extends JpaRepository<TaxRule, Long> {
    Optional<TaxRule> findFirstByOrgIdOrderByEffectiveFromDesc(Long orgId);
}
