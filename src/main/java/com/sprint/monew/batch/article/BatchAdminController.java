package com.sprint.monew.batch.article;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.StepExecution;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 개발/테스트용: 한 시간을 기다리지 않고 수집 배치를 바로 실행한다.
 * 명세서에 없는 API라 프론트에서는 쓰지 않는다.
 */
@Tag(name = "배치 관리 (개발용)")
@RestController
@RequestMapping("/api/admin/batch")
@Profile("!test")
@RequiredArgsConstructor
public class BatchAdminController {

    private final ArticleCollectScheduler articleCollectScheduler;

    @Operation(summary = "기사 수집 배치 즉시 실행")
    @PostMapping("/article-collect")
    public ResponseEntity<Map<String, Object>> runArticleCollect() {
        JobExecution execution = articleCollectScheduler.launch();
        StepExecution step = execution.getStepExecutions().stream().findFirst().orElse(null);
        return ResponseEntity.ok(Map.of(
            "status", execution.getStatus().toString(),
            "fetched", step == null ? 0
                : step.getExecutionContext().getInt(ArticleCollectJobConfig.FETCHED_COUNT_KEY, 0),
            "saved", step == null ? 0 : step.getWriteCount()
        ));
    }
}
