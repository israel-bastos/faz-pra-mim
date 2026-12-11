CREATE TABLE tb_account_profiles (
    account_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(320) NOT NULL UNIQUE,
    pending_email VARCHAR(320) UNIQUE,
    artistic_name VARCHAR(160) NOT NULL,
    locality VARCHAR(160) NOT NULL,
    phone VARCHAR(32) NOT NULL,
    email_confirmed BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE tb_local_credentials (
    credential_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id UUID NOT NULL UNIQUE REFERENCES tb_account_profiles(account_id),
    password_hash VARCHAR(100) NOT NULL,
    credential_version INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE tb_email_tokens (
    token_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id UUID NOT NULL REFERENCES tb_account_profiles(account_id),
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    token_type VARCHAR(24) NOT NULL,
    target_email VARCHAR(320),
    expires_at TIMESTAMPTZ NOT NULL,
    consumed BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE tb_refresh_sessions (
    session_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id UUID NOT NULL REFERENCES tb_account_profiles(account_id),
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE tb_songs (
    song_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id UUID NOT NULL REFERENCES tb_account_profiles(account_id),
    title VARCHAR(240) NOT NULL,
    artist VARCHAR(240) NOT NULL,
    author VARCHAR(500),
    genre VARCHAR(120),
    duration_seconds INTEGER CHECK (duration_seconds IS NULL OR duration_seconds > 0)
);

CREATE INDEX ix_songs_account_title_artist ON tb_songs(account_id, title, artist, song_id);
CREATE INDEX ix_email_tokens_account_type ON tb_email_tokens(account_id, token_type);
CREATE INDEX ix_refresh_sessions_account ON tb_refresh_sessions(account_id);
