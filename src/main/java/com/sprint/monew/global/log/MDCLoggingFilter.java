package com.sprint.monew.global.log;

import com.sprint.monew.global.constant.HeaderConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 요청마다 requestId를 만들어 MDC에 넣는다.
 * → 로그 한 줄 한 줄에 [requestId, userId]가 찍혀서 "이 에러가 어떤 요청에서 났는지" 추적할 수 있다.
 * 응답 헤더(Monew-Request-ID)에도 같은 값을 넣어 프론트에서 확인할 수 있게 한다.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class MDCLoggingFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID = "requestId";
    public static final String USER_ID = "userId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
        FilterChain filterChain) throws ServletException, IOException {

        String requestId = UUID.randomUUID().toString().substring(0, 8);
        String userId = request.getHeader(HeaderConstants.REQUEST_USER_ID);
        long start = System.currentTimeMillis();

        try {
            MDC.put(REQUEST_ID, requestId);
            MDC.put(USER_ID, userId != null ? userId : "-");
            response.setHeader(HeaderConstants.REQUEST_ID, requestId);

            filterChain.doFilter(request, response);
        } finally {
            log.info("{} {} → {} ({}ms)", request.getMethod(), request.getRequestURI(),
                response.getStatus(), System.currentTimeMillis() - start);
            MDC.clear();
        }
    }

    /** Swagger, 헬스체크, 정적 리소스는 로그에서 제외 */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.startsWith("/swagger") || uri.startsWith("/v3/api-docs")
            || uri.startsWith("/actuator") || !uri.startsWith("/api");
    }
}
