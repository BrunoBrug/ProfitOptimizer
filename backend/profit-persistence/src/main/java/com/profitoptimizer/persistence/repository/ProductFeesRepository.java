package com.profitoptimizer.persistence.repository;

import com.profitoptimizer.persistence.entity.ProductFees;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ProductFeesRepository extends JpaRepository<ProductFees, Long> {
    Optional<ProductFees> findFirstByOrgIdOrderByEffectiveFromDesc(Long orgId);
}
