package com.profitoptimizer.persistence.repository;

import com.profitoptimizer.persistence.entity.ProfitLedger;
import com.profitoptimizer.persistence.entity.ProfitLedgerId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfitLedgerRepository extends JpaRepository<ProfitLedger, ProfitLedgerId> {}
