package com.sprint.monew.batch.article;

import com.sprint.monew.domain.article.service.ArticleCollectService;
import com.sprint.monew.domain.article.service.ArticleCollectService.CollectResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 기사 수집 배치 Job.
 *
 * <p>왜 그냥 @Scheduled 메서드가 아니라 Spring Batch를 쓰나?
 * <ul>
 *   <li>실행 이력(언제 시작/종료, 성공/실패, 몇 건 처리)이 BATCH_* 테이블에 자동으로 남는다</li>
 *   <li>실패한 실행을 찾아 다시 돌리기 쉽다</li>
 *   <li>같은 Job이 동시에 두 번 실행되는 것을 막아 준다</li>
 * </ul>
 *
 * <p>수집은 "외부 피드를 한 번에 받아서 거르는" 작업이라 한 덩어리로 처리하는 Tasklet 방식을 썼다.
 */
@Slf4j
@Configuration
public class ArticleCollectJobConfig {

    public static final String JOB_NAME = "articleCollectJob";
    public static final String FETCHED_COUNT_KEY = "fetchedCount";

    @Bean
    public Job articleCollectJob(JobRepository jobRepository, Step articleCollectStep) {
        return new JobBuilder(JOB_NAME, jobRepository)
            .incrementer(new RunIdIncrementer())
            .start(articleCollectStep)
            .build();
    }

    @Bean
    public Step articleCollectStep(JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        ArticleCollectService articleCollectService) {
        return new StepBuilder("articleCollectStep", jobRepository)
            .tasklet((contribution, chunkContext) -> {
                CollectResult result = articleCollectService.collectAll();
                contribution.incrementWriteCount(result.savedCount());
                // 가져온 건수는 Step 실행 기록에 따로 남긴다 (BATCH_STEP_EXECUTION_CONTEXT 테이블)
                chunkContext.getStepContext().getStepExecution().getExecutionContext()
                    .putInt(FETCHED_COUNT_KEY, result.fetchedCount());
                return RepeatStatus.FINISHED;
            }, transactionManager)
            .build();
    }
}
