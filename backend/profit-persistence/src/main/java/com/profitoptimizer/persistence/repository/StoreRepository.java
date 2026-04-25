package com.profitoptimizer.persistence.repository;

import com.profitoptimizer.persistence.entity.Store;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StoreRepository extends JpaRepository<Store, Long> {
    List<Store> findByOrgId(Long orgId);
}
