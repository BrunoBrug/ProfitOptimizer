package com.profitoptimizer.api.config;

import com.profitoptimizer.shared.TenantContextHolder;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.Session;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.EntityManagerHolder;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.Statement;

@Configuration
public class TransactionConfig {

    @Bean
    public JpaTransactionManager transactionManager(EntityManagerFactory emf) {
        return new JpaTransactionManager(emf) {
            @Override
            protected void doBegin(Object transaction, TransactionDefinition definition) {
                super.doBegin(transaction, definition);
                Long orgId = TenantContextHolder.get();
                if (orgId == null) return;

                EntityManagerHolder holder = (EntityManagerHolder)
                        TransactionSynchronizationManager.getResource(obtainEntityManagerFactory());
                if (holder == null) return;

                holder.getEntityManager().unwrap(Session.class).doWork(con -> {
                    try (Statement s = con.createStatement()) {
                        s.execute("SET LOCAL ROLE profit_app");
                        s.execute("SELECT set_config('app.current_org_id', '" + orgId + "', true)");
                    }
                });
            }
        };
    }
}
