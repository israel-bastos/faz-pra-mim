package com.fazpramim.repertoire.adapters.openai;

import com.fazpramim.repertoire.application.SuggestionProvider;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class OpenAiSuggestionConfigurationTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(OpenAiSuggestionConfiguration.class);

    @Test
    void leavesSuggestionsUnavailableWithoutAnApiKey() {
        contextRunner.withPropertyValues("OPENAI_API_KEY=", "AI_GUEST_ENABLED=false")
                .run(context -> {
                    assertThat(context).hasSingleBean(SuggestionProvider.class);
                    assertThat(context.getBean(SuggestionProvider.class).isAvailable()).isFalse();
                    assertThat(context.getEnvironment().getProperty("integrations.repertoire.guest.enabled")).isEqualTo("false");
                });
    }

    @Test
    void configuresOpenAiAndGuestQuotasWithoutAProviderSelector() {
        contextRunner.withPropertyValues("OPENAI_API_KEY=test-key", "AI_GUEST_ENABLED=true",
                        "AI_GUEST_DAILY_LIMIT=50", "AI_GUEST_VISITOR_DAILY_LIMIT=10",
                        "AI_GUEST_MAX_PROMPT_BYTES=32000", "AI_GUEST_MAX_OUTPUT_TOKENS=4096")
                .run(context -> {
                    assertThat(context).hasSingleBean(SuggestionProvider.class);
                    assertThat(context.getBean(SuggestionProvider.class)).isInstanceOf(OpenAiSuggestionProvider.class);
                    assertThat(context.getBean(SuggestionProvider.class).isAvailable()).isTrue();
                    assertThat(context.getEnvironment().getProperty("integrations.repertoire.guest.enabled")).isEqualTo("true");
                    assertThat(context.getEnvironment().getProperty("integrations.repertoire.guest.daily-limit")).isEqualTo("50");
                    assertThat(context.getEnvironment().getProperty("integrations.repertoire.guest.visitor-daily-limit")).isEqualTo("10");
                    assertThat(context.getEnvironment().getProperty("integrations.repertoire.guest.max-prompt-bytes")).isEqualTo("32000");
                    assertThat(context.getEnvironment().getProperty("integrations.repertoire.guest.max-output-tokens")).isEqualTo("4096");
                });
    }
}
