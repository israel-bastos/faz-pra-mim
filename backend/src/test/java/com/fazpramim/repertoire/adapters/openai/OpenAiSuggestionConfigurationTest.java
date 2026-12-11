package com.fazpramim.repertoire.adapters.openai;

import com.fazpramim.repertoire.adapters.gemini.GeminiSuggestionProvider;
import com.fazpramim.repertoire.application.SuggestionProvider;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class OpenAiSuggestionConfigurationTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(OpenAiSuggestionConfiguration.class, GeminiSuggestionProvider.class);

    @Test
    void defaultsToGeminiAndRetainsItsGuestSettings() {
        contextRunner.withPropertyValues("AI_SUGGESTION_PROVIDER=gemini",
                        "GEMINI_GUEST_FREE_TIER_VERIFIED=true", "GEMINI_GUEST_DAILY_LIMIT=10")
                .run(context -> {
                    assertThat(context).hasSingleBean(SuggestionProvider.class);
                    assertThat(context.getBean(SuggestionProvider.class)).isInstanceOf(GeminiSuggestionProvider.class);
                    assertThat(context.getEnvironment().getProperty("integrations.repertoire.guest.enabled")).isEqualTo("true");
                    assertThat(context.getEnvironment().getProperty("integrations.repertoire.guest.daily-limit")).isEqualTo("10");
                });
    }

    @Test
    void selectsOpenAiAndRequiresSeparateGuestAuthorization() {
        contextRunner.withPropertyValues("AI_SUGGESTION_PROVIDER=openai", "OPENAI_API_KEY=test-key",
                        "AI_GUEST_ENABLED=false", "GEMINI_GUEST_FREE_TIER_VERIFIED=true",
                        "GEMINI_GUEST_DAILY_LIMIT=10", "AI_GUEST_DAILY_LIMIT=5")
                .run(context -> {
                    assertThat(context).hasSingleBean(SuggestionProvider.class);
                    assertThat(context.getBean(SuggestionProvider.class)).isInstanceOf(OpenAiSuggestionProvider.class);
                    assertThat(context.getEnvironment().getProperty("integrations.repertoire.guest.enabled")).isEqualTo("false");
                    assertThat(context.getEnvironment().getProperty("integrations.repertoire.guest.daily-limit")).isEqualTo("5");
                });
    }
}
