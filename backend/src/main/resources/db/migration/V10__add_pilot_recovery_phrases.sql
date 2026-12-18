CREATE TABLE tb_recovery_phrases (
    account_id UUID PRIMARY KEY REFERENCES tb_account_profiles(account_id),
    phrase_hash VARCHAR(100) NOT NULL
);
