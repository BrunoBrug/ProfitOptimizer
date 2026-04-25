package com.profitoptimizer.api.config;

import com.profitoptimizer.api.service.MockSeedService;
import com.profitoptimizer.api.service.ProfitCalculationService;
import com.profitoptimizer.shared.TenantContextHolder;
import org.springframework.batch.core.*;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.LocalDate;

@Configuration
public class BatchConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final MockSeedService mockSeedService;
    private final ProfitCalculationService profitCalcService;

    public BatchConfig(JobRepository jobRepository,
                       PlatformTransactionManager transactionManager,
                       MockSeedService mockSeedService,
                       ProfitCalculationService profitCalcService) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
        this.mockSeedService = mockSeedService;
        this.profitCalcService = profitCalcService;
    }

    @Bean
    public Job dailyProfitJob() {
        return new JobBuilder("dailyProfitJob", jobRepository)
            .start(mockSeedStep())
            .next(profitCalcStep())
            .build();
    }

    @Bean
    public Step mockSeedStep() {
        return new StepBuilder("mockSeedStep", jobRepository)
            .tasklet((contribution, chunkContext) -> {
                Long orgId = (Long) chunkContext.getStepContext()
                    .getJobParameters().get("orgId");
                TenantContextHolder.set(orgId);
                if (!mockSeedService.isAlreadySeeded(orgId)) {
                    mockSeedService.seed(orgId);
                }
                return RepeatStatus.FINISHED;
            }, transactionManager)
            .build();
    }

    @Bean
    public Step profitCalcStep() {
        return new StepBuilder("profitCalcStep", jobRepository)
            .tasklet((contribution, chunkContext) -> {
                Long orgId = (Long) chunkContext.getStepContext()
                    .getJobParameters().get("orgId");
                TenantContextHolder.set(orgId);
                LocalDate end = LocalDate.now();
                LocalDate start = end.minusDays(89);
                profitCalcService.recalculate(orgId, start, end);
                return RepeatStatus.FINISHED;
            }, transactionManager)
            .build();
    }
}
