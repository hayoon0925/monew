package com.sprint.monew.global.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI monewOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("모뉴 API")
                .description("여러 뉴스 출처를 통합한 맞춤형 뉴스 서비스 API")
                .version("v1"));
    }
}
