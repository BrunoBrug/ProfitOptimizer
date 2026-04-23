package com.profitoptimizer.api.aspect;

import com.profitoptimizer.shared.TenantContextHolder;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 1)
public class TenantRlsAspect {

    @PersistenceContext
    private EntityManager em;

    @Before("@within(org.springframework.transaction.annotation.Transactional) " +
            "|| @annotation(org.springframework.transaction.annotation.Transactional)")
    public void applyTenantContext() {
        Long orgId = TenantContextHolder.get();
        String value = orgId != null ? String.valueOf(orgId) : "";
        em.createNativeQuery("SELECT set_config('app.current_org_id', :v, true)")
          .setParameter("v", value)
          .getSingleResult();
    }
}
