package com.sprint.monew.batch.article;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 기사 수집 Job을 주기적으로 실행한다. 주기는 monew.batch.article-collect.cron (기본: 매시 정각).
 */
@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class ArticleCollectScheduler {

    private final JobLauncher jobLauncher;
    private final Job articleCollectJob;   // 필드 이름이 Bean 이름과 같아서 이 Job이 주입된다

    @Scheduled(cron = "${monew.batch.article-collect.cron:0 0 * * * *}", zone = "Asia/Seoul")
    public void run() {
        launch();
    }

    /** 스케줄러와 수동 실행 API가 함께 사용 */
    public JobExecution launch() {
        try {
            JobExecution execution = jobLauncher.run(articleCollectJob, new JobParametersBuilder()
                .addLong("requestedAt", System.currentTimeMillis())   // 매번 다른 파라미터여야 새 실행으로 인식
                .toJobParameters());
            log.info("[배치] {} 종료: status={}", ArticleCollectJobConfig.JOB_NAME, execution.getStatus());
            return execution;
        } catch (Exception e) {
            log.error("[배치] {} 실행 실패", ArticleCollectJobConfig.JOB_NAME, e);
            throw new IllegalStateException("기사 수집 배치 실행 실패", e);
        }
    }
}
