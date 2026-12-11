package com.fazpramim.repertoire.adapters.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PostgresGuestSuggestionQuotaTest {
    @Test
    void usesTheConfiguredVisitorLimitWhenReservingBothCounters() {
        UUID visitor = UUID.randomUUID();
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.update(anyString(), any(LocalDate.class), eq("global"), eq(50))).thenReturn(1);
        when(jdbc.update(anyString(), any(LocalDate.class), eq(visitor.toString()), eq(10))).thenReturn(1, 0);

        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withUserConfiguration(PostgresGuestSuggestionQuota.class)
                .withBean(JdbcTemplate.class, () -> jdbc)
                .withPropertyValues("AI_GUEST_VISITOR_DAILY_LIMIT=10")
                .run(context -> {
                    var quota = context.getBean(PostgresGuestSuggestionQuota.class);
                    quota.reserve(visitor, 50);
                    verify(jdbc).update(anyString(), any(LocalDate.class), eq("global"), eq(50));
                    verify(jdbc).update(anyString(), any(LocalDate.class), eq(visitor.toString()), eq(10));
                    assertThatThrownBy(() -> quota.reserve(visitor, 50))
                            .isInstanceOfSatisfying(ResponseStatusException.class, error ->
                                    assertThat(error.getStatusCode().value()).isEqualTo(429));
                });
    }
}
