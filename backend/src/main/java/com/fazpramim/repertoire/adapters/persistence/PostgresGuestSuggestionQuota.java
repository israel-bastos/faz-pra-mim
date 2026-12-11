package com.fazpramim.repertoire.adapters.persistence;

import com.fazpramim.repertoire.application.GuestSuggestionQuota;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

@Repository
public class PostgresGuestSuggestionQuota implements GuestSuggestionQuota {
    private static final ZoneId QUOTA_ZONE = ZoneId.of("America/Los_Angeles");
    private final JdbcTemplate jdbc;
    private final int visitorDailyLimit;

    public PostgresGuestSuggestionQuota(JdbcTemplate jdbc,
            @Value("${integrations.repertoire.guest.visitor-daily-limit:3}") int visitorDailyLimit) {
        Assert.isTrue(visitorDailyLimit > 0, "Guest visitor daily limit must be positive");
        this.jdbc = jdbc;
        this.visitorDailyLimit = visitorDailyLimit;
    }

    @Override
    @Transactional
    public void reserve(UUID visitor, int globalLimit) {
        LocalDate day = LocalDate.now(QUOTA_ZONE);
        // Lock the shared row first so both counters are reserved in one transaction.
        if (!increment(day, "global", globalLimit) || !increment(day, visitor.toString(), visitorDailyLimit)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "AI_DAILY_LIMIT_REACHED");
        }
        jdbc.update("DELETE FROM tb_guest_suggestion_counts WHERE usage_day < ?", day.minusDays(1));
    }

    private boolean increment(LocalDate day, String scope, int limit) {
        return jdbc.update("""
                INSERT INTO tb_guest_suggestion_counts (usage_day, scope, attempts)
                VALUES (?, ?, 1)
                ON CONFLICT (usage_day, scope) DO UPDATE
                SET attempts = tb_guest_suggestion_counts.attempts + 1
                WHERE tb_guest_suggestion_counts.attempts < ?
                """, day, scope, limit) == 1;
    }
}
