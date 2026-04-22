package com.profitoptimizer.persistence.repository;

import com.profitoptimizer.persistence.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {}
