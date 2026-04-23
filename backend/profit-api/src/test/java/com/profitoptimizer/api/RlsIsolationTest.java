package com.profitoptimizer.api;

import com.profitoptimizer.persistence.entity.Organization;
import com.profitoptimizer.persistence.entity.OrganizationMember;
import com.profitoptimizer.persistence.repository.OrganizationMemberRepository;
import com.profitoptimizer.persistence.repository.OrganizationRepository;
import com.profitoptimizer.persistence.repository.UserRepository;
import com.profitoptimizer.persistence.entity.User;
import com.profitoptimizer.shared.TenantContextHolder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RlsIsolationTest extends BaseIntegrationTest {

    @Autowired OrganizationRepository orgRepo;
    @Autowired OrganizationMemberRepository memberRepo;
    @Autowired UserRepository userRepo;
    @Autowired PasswordEncoder encoder;

    @Test
    @Transactional
    void orgA_cannot_see_orgB_members() {
        Organization orgA = new Organization(); orgA.setName("Org A");
        Organization orgB = new Organization(); orgB.setName("Org B");
        orgRepo.saveAll(List.of(orgA, orgB));

        User userA = new User(); userA.setEmail("a@test.com");
        userA.setPasswordHash(encoder.encode("pass")); userA.setName("User A");
        User userB = new User(); userB.setEmail("b@test.com");
        userB.setPasswordHash(encoder.encode("pass")); userB.setName("User B");
        userRepo.saveAll(List.of(userA, userB));

        OrganizationMember mA = new OrganizationMember();
        mA.setOrgId(orgA.getId()); mA.setUserId(userA.getId());
        OrganizationMember mB = new OrganizationMember();
        mB.setOrgId(orgB.getId()); mB.setUserId(userB.getId());
        memberRepo.saveAll(List.of(mA, mB));

        TenantContextHolder.set(orgA.getId());
        List<OrganizationMember> visible = memberRepo.findAll();

        assertThat(visible).hasSize(1);
        assertThat(visible.get(0).getOrgId()).isEqualTo(orgA.getId());

        TenantContextHolder.clear();
    }
}
