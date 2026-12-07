package com.sprint.monew.global.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 스케줄러 설정. 테스트 중에는 배치가 저절로 돌지 않도록 test 프로필에서는 끈다.
 */
@Configuration
@EnableScheduling
@Profile("!test")
public class SchedulingConfig {
}
