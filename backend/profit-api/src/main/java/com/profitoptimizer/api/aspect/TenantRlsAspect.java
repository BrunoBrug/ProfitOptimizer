package com.profitoptimizer.api.aspect;

import com.profitoptimizer.shared.TenantContextHolder;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// Kept for non-JPA @Transactional service methods that need set_config visibility.
// The primary RLS enforcement (SET LOCAL ROLE profit_app) now happens in
// TransactionConfig.JpaTransactionManager.doBegin(), which fires inside the real tx.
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
