package com.fazpramim.account.adapters.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class RecoveryAttemptRepository {
    private final JdbcTemplate jdbcTemplate;

    public RecoveryAttemptRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int increment(String key) {
        String sql = """
                INSERT INTO tb_recovery_attempts (attempt_key, attempt_count, window_started_at)
                VALUES (?, 1, now())
                ON CONFLICT (attempt_key) DO UPDATE SET
                    attempt_count = CASE
                        WHEN tb_recovery_attempts.window_started_at <= now() - interval '15 minutes' THEN 1
                        ELSE tb_recovery_attempts.attempt_count + 1
                    END,
                    window_started_at = CASE
                        WHEN tb_recovery_attempts.window_started_at <= now() - interval '15 minutes' THEN now()
                        ELSE tb_recovery_attempts.window_started_at
                    END
                RETURNING attempt_count
                """;
        return jdbcTemplate.queryForObject(sql, Integer.class, key);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void delete(String key) {
        jdbcTemplate.update("DELETE FROM tb_recovery_attempts WHERE attempt_key = ?", key);
    }
}
