package com.profitoptimizer.api;

import com.profitoptimizer.persistence.entity.Organization;
import com.profitoptimizer.persistence.entity.OrganizationMember;
import com.profitoptimizer.persistence.repository.OrganizationMemberRepository;
import com.profitoptimizer.persistence.repository.OrganizationRepository;
import com.profitoptimizer.persistence.entity.User;
import com.profitoptimizer.shared.TenantContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RlsIsolationTest extends BaseIntegrationTest {

    @Autowired OrganizationRepository orgRepo;
    @Autowired OrganizationMemberRepository memberRepo;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;

    private Long orgAId;
    private Long orgBId;

    @AfterEach
    void cleanup() {
        TenantContextHolder.clear();
        if (orgAId != null) {
            jdbc.update("DELETE FROM organization_members WHERE org_id IN (?, ?)", orgAId, orgBId);
            jdbc.update("DELETE FROM users WHERE email LIKE '%@rls.test'");
            jdbc.update("DELETE FROM organizations WHERE id IN (?, ?)", orgAId, orgBId);
            orgAId = null;
            orgBId = null;
        }
    }

    @Test
    void orgA_cannot_see_orgB_members() {
        Organization orgA = new Organization(); orgA.setName("Org A");
        Organization orgB = new Organization(); orgB.setName("Org B");
        orgRepo.saveAll(List.of(orgA, orgB));
        orgAId = orgA.getId();
        orgBId = orgB.getId();

        User userA = new User(); userA.setEmail("a@rls.test");
        userA.setPasswordHash(encoder.encode("pass")); userA.setName("User A");
        User userB = new User(); userB.setEmail("b@rls.test");
        userB.setPasswordHash(encoder.encode("pass")); userB.setName("User B");
        jdbc.update("INSERT INTO users (email, password_hash, name, created_at, updated_at) VALUES (?,?,?,now(),now())",
                userA.getEmail(), userA.getPasswordHash(), userA.getName());
        jdbc.update("INSERT INTO users (email, password_hash, name, created_at, updated_at) VALUES (?,?,?,now(),now())",
                userB.getEmail(), userB.getPasswordHash(), userB.getName());
        Long userAId = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, userA.getEmail());
        Long userBId = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, userB.getEmail());

        OrganizationMember mA = new OrganizationMember();
        mA.setOrgId(orgAId); mA.setUserId(userAId);
        OrganizationMember mB = new OrganizationMember();
        mB.setOrgId(orgBId); mB.setUserId(userBId);
        memberRepo.saveAll(List.of(mA, mB));

        try {
            TenantContextHolder.set(orgAId);
            List<OrganizationMember> visible = memberRepo.findAll();

            assertThat(visible).hasSize(1);
            assertThat(visible.get(0).getOrgId()).isEqualTo(orgAId);
        } finally {
            TenantContextHolder.clear();
        }
    }
}
