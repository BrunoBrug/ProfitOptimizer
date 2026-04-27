package com.profitoptimizer.api.config;

import com.profitoptimizer.api.service.MockSeedService;
import com.profitoptimizer.shared.TenantContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.*;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobExecutionAlreadyRunningException;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("local")
public class MockSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MockSeedRunner.class);

    private final JobLauncher jobLauncher;
    private final Job dailyProfitJob;
    private final MockSeedService mockSeedService;

    public MockSeedRunner(JobLauncher jobLauncher, Job dailyProfitJob, MockSeedService mockSeedService) {
        this.jobLauncher = jobLauncher;
        this.dailyProfitJob = dailyProfitJob;
        this.mockSeedService = mockSeedService;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Long orgId = mockSeedService.ensureDemoOrg();
        TenantContextHolder.set(orgId);
        try {
            JobParameters params = new JobParametersBuilder()
                .addLong("orgId", orgId)
                .addLong("run", System.currentTimeMillis())
                .toJobParameters();
            JobExecution execution = jobLauncher.run(dailyProfitJob, params);
            log.info("DailyProfitJob finished with status: {}", execution.getStatus());
        } catch (JobExecutionAlreadyRunningException e) {
            log.info("DailyProfitJob already running, skipping.");
        } finally {
            TenantContextHolder.clear();
        }
    }
}
