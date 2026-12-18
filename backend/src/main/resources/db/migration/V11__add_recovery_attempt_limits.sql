CREATE TABLE tb_recovery_attempts (
    attempt_key VARCHAR(64) PRIMARY KEY,
    attempt_count INTEGER NOT NULL CHECK (attempt_count > 0),
    window_started_at TIMESTAMPTZ NOT NULL
);
