package com.profitoptimizer.api;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
public abstract class BaseIntegrationTest {

    @LocalServerPort
    protected int port;

    static final DockerImageName TIMESCALE_IMAGE =
        DockerImageName.parse("timescale/timescaledb:2.17.1-pg16")
                       .asCompatibleSubstituteFor("postgres");

    @Container
    static PostgreSQLContainer<?> postgres =
        new PostgreSQLContainer<>(TIMESCALE_IMAGE)
            .withDatabaseName("profitoptimizer_test")
            .withUsername("profit")
            .withPassword("profit_test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
}
