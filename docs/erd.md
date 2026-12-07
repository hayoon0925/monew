# 모뉴 ERD

GitHub에서 이 파일을 열면 다이어그램으로 보입니다.

```mermaid
erDiagram
    users ||--o{ subscriptions : "구독"
    interests ||--o{ subscriptions : "구독됨"
    interests ||--o{ interest_keywords : "키워드"
    interests ||--o{ article_interests : ""
    articles ||--o{ article_interests : "관심사 매핑"
    articles ||--o{ article_views : "조회"
    users ||--o{ article_views : "조회"
    articles ||--o{ comments : "댓글"
    users ||--o{ comments : "작성"
    comments ||--o{ comment_likes : "좋아요"
    users ||--o{ comment_likes : "누름"
    users ||--o{ notifications : "받음"

    users {
        UUID id PK
        VARCHAR email UK
        VARCHAR nickname
        VARCHAR password
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
        TIMESTAMPTZ deleted_at "논리 삭제"
    }
    interests {
        UUID id PK
        VARCHAR name UK
        BIGINT subscriber_count
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }
    interest_keywords {
        UUID interest_id PK,FK
        VARCHAR keyword PK
    }
    subscriptions {
        UUID id PK
        UUID user_id FK
        UUID interest_id FK
        TIMESTAMPTZ created_at
    }
    articles {
        UUID id PK
        VARCHAR source "NAVER/HANKYUNG/CHOSUN/YEONHAP"
        VARCHAR source_url UK
        VARCHAR title
        TIMESTAMPTZ publish_date
        TEXT summary
        BIGINT comment_count
        BIGINT view_count
        TIMESTAMPTZ created_at
        TIMESTAMPTZ deleted_at "논리 삭제"
    }
    article_interests {
        UUID article_id PK,FK
        UUID interest_id PK,FK
    }
    article_views {
        UUID id PK
        UUID article_id FK
        UUID user_id FK
        TIMESTAMPTZ created_at
    }
    comments {
        UUID id PK
        UUID article_id FK
        UUID user_id FK
        VARCHAR content
        BIGINT like_count
        TIMESTAMPTZ created_at
        TIMESTAMPTZ deleted_at "논리 삭제"
    }
    comment_likes {
        UUID id PK
        UUID comment_id FK
        UUID user_id FK
        TIMESTAMPTZ created_at
    }
    notifications {
        UUID id PK
        UUID user_id FK
        VARCHAR content
        VARCHAR resource_type "interest/comment"
        UUID resource_id
        BOOLEAN confirmed
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at "확인 시각"
    }
```

## 설계 포인트

| 결정 | 이유 |
|---|---|
| 모든 PK는 UUID | 명세서의 모든 ID가 `format: uuid` |
| `deleted_at`으로 논리 삭제 | 사용자·기사·댓글은 논리 삭제와 물리 삭제(`/hard`) API가 따로 있음 |
| `subscriber_count`, `comment_count`, `view_count`, `like_count`를 컬럼으로 보관 | 이 값으로 정렬·커서 페이지네이션을 해야 해서 매번 COUNT하면 느림 |
| `article_interests` 매핑 테이블 | 기사 목록의 `interestId` 필터, 관심사 기사 알림에 필요 |
| `article_views`, `comment_likes`, `subscriptions`에 UNIQUE | 같은 사용자의 중복 조회·좋아요·구독 방지 |
| 물리 삭제는 `ON DELETE CASCADE` | 사용자/기사 물리 삭제 시 관련 데이터 함께 정리 |
| 활동 내역은 MongoDB | `/api/user-activities/{userId}`는 구독·댓글·좋아요·조회 기록을 한 번에 반환 → 문서 하나로 저장해 조회 최적화 (8단계) |
