CREATE TABLE login_attempt (
    email         VARCHAR(255) PRIMARY KEY,
    failures      INT       NOT NULL,
    blocked_until TIMESTAMP
);
