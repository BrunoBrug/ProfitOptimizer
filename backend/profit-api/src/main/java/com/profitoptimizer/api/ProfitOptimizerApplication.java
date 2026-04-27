package com.profitoptimizer.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.profitoptimizer")
@EntityScan(basePackages = "com.profitoptimizer.persistence.entity")
@EnableJpaRepositories(basePackages = "com.profitoptimizer.persistence.repository")
public class ProfitOptimizerApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProfitOptimizerApplication.class, args);
    }
}
