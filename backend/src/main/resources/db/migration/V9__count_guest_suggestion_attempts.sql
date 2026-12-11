CREATE TABLE tb_guest_suggestion_counts (
    usage_day DATE NOT NULL,
    scope VARCHAR(36) NOT NULL,
    attempts INTEGER NOT NULL CHECK (attempts > 0),
    PRIMARY KEY (usage_day, scope)
);
