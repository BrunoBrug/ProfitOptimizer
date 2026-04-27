package com.profitoptimizer.persistence.repository;

import com.profitoptimizer.persistence.entity.OrganizationMember;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OrganizationMemberRepository extends JpaRepository<OrganizationMember, Long> {
    List<OrganizationMember> findByUserId(Long userId);
    Optional<OrganizationMember> findByOrgIdAndUserId(Long orgId, Long userId);
}
