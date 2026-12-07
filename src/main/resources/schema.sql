-- =========================================================
-- 모뉴(MoNew) PostgreSQL 스키마
-- API 명세서(v3/api-docs) 기준
-- =========================================================

-- 사용자
CREATE TABLE IF NOT EXISTS users
(
    id         UUID PRIMARY KEY,
    email      VARCHAR(100) NOT NULL UNIQUE,
    nickname   VARCHAR(20)  NOT NULL,
    password   VARCHAR(100) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE,
    deleted_at TIMESTAMP WITH TIME ZONE          -- 논리 삭제 시각 (NULL이면 활성)
);

-- 관심사
CREATE TABLE IF NOT EXISTS interests
(
    id               UUID PRIMARY KEY,
    name             VARCHAR(50) NOT NULL UNIQUE,
    subscriber_count BIGINT      NOT NULL DEFAULT 0,  -- 정렬/조회용 비정규화 카운트
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at       TIMESTAMP WITH TIME ZONE
);

-- 관심사 키워드 (관심사 1 : N 키워드)
CREATE TABLE IF NOT EXISTS interest_keywords
(
    interest_id UUID         NOT NULL REFERENCES interests (id) ON DELETE CASCADE,
    keyword     VARCHAR(100) NOT NULL,
    PRIMARY KEY (interest_id, keyword)
);

-- 구독 (사용자 N : M 관심사)
CREATE TABLE IF NOT EXISTS subscriptions
(
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    interest_id UUID NOT NULL REFERENCES interests (id) ON DELETE CASCADE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    UNIQUE (user_id, interest_id)
);

-- 뉴스 기사
CREATE TABLE IF NOT EXISTS articles
(
    id            UUID PRIMARY KEY,
    source        VARCHAR(20)   NOT NULL,          -- NAVER, HANKYUNG, CHOSUN, YEONHAP
    source_url    VARCHAR(2048) NOT NULL UNIQUE,   -- 중복 수집 방지 기준
    title         VARCHAR(500)  NOT NULL,
    publish_date  TIMESTAMP WITH TIME ZONE NOT NULL,
    summary       TEXT,
    comment_count BIGINT        NOT NULL DEFAULT 0,
    view_count    BIGINT        NOT NULL DEFAULT 0,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at    TIMESTAMP WITH TIME ZONE,
    deleted_at    TIMESTAMP WITH TIME ZONE
);

-- 기사-관심사 매핑 (어떤 관심사 키워드로 수집된 기사인지 → interestId 필터, 알림에 사용)
CREATE TABLE IF NOT EXISTS article_interests
(
    article_id  UUID NOT NULL REFERENCES articles (id) ON DELETE CASCADE,
    interest_id UUID NOT NULL REFERENCES interests (id) ON DELETE CASCADE,
    PRIMARY KEY (article_id, interest_id)
);

-- 기사 조회 기록 (사용자당 기사 1회만 카운트)
CREATE TABLE IF NOT EXISTS article_views
(
    id         UUID PRIMARY KEY,
    article_id UUID NOT NULL REFERENCES articles (id) ON DELETE CASCADE,
    user_id    UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    UNIQUE (article_id, user_id)
);

-- 댓글
CREATE TABLE IF NOT EXISTS comments
(
    id         UUID PRIMARY KEY,
    article_id UUID         NOT NULL REFERENCES articles (id) ON DELETE CASCADE,
    user_id    UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    content    VARCHAR(500) NOT NULL,
    like_count BIGINT       NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE,
    deleted_at TIMESTAMP WITH TIME ZONE
);

-- 댓글 좋아요 (사용자당 댓글 1회)
CREATE TABLE IF NOT EXISTS comment_likes
(
    id         UUID PRIMARY KEY,
    comment_id UUID NOT NULL REFERENCES comments (id) ON DELETE CASCADE,
    user_id    UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    UNIQUE (comment_id, user_id)
);

-- 알림
CREATE TABLE IF NOT EXISTS notifications
(
    id            UUID PRIMARY KEY,
    user_id       UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    content       VARCHAR(500) NOT NULL,
    resource_type VARCHAR(20)  NOT NULL,           -- interest, comment
    resource_id   UUID         NOT NULL,
    confirmed     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at    TIMESTAMP WITH TIME ZONE         -- 확인한 시각
);

-- 조회 성능용 인덱스
CREATE INDEX IF NOT EXISTS idx_articles_publish_date ON articles (publish_date);
CREATE INDEX IF NOT EXISTS idx_comments_article_created ON comments (article_id, created_at);
CREATE INDEX IF NOT EXISTS idx_notifications_user_confirmed ON notifications (user_id, confirmed, created_at);
