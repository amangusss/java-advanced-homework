CREATE TABLE app_user (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL
);

CREATE TABLE user_permission (
    user_id    BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    permission VARCHAR(50) NOT NULL,
    PRIMARY KEY (user_id, permission)
);

CREATE TABLE secret (
    token      VARCHAR(64) PRIMARY KEY,
    content    TEXT        NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    created_at TIMESTAMP   NOT NULL
);
