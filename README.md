# 모뉴 (MoNew)

여러 뉴스 API를 통합해 맞춤형 뉴스를 제공하고, 의견을 나눌 수 있는 소셜 기능을 갖춘 서비스.

## 로컬 실행

```bash
docker compose up -d      # PostgreSQL + MongoDB 실행
./gradlew bootRun         # 앱 실행 (dev 프로필)
```

- Swagger: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

## 패키지 구조

```
com.sprint.monew
├── domain
│   ├── user           # 사용자 관리
│   ├── interest       # 관심사 관리
│   ├── article        # 뉴스 기사 관리 (+ 수집기)
│   ├── comment        # 댓글 관리
│   ├── activity       # 활동 내역 (MongoDB)
│   └── notification   # 알림 관리
├── batch              # Spring Batch Job (기사 수집, 알림 정리)
├── backup             # S3 백업 / 복구
└── global
    ├── config         # Swagger, S3, Batch 등 설정
    ├── exception      # 커스텀 예외 + 전역 핸들러
    ├── entity         # BaseEntity (createdAt, updatedAt)
    └── log            # 로그 관리 (MDC, 요청 로깅)
```

## 테스트 커버리지

```bash
./gradlew test jacocoTestReport
# build/reports/jacoco/test/html/index.html
```
