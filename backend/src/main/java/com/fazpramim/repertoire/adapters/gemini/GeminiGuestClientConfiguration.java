package com.fazpramim.repertoire.adapters.gemini;

import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiConnectionProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.util.Assert;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "integrations.repertoire.provider", havingValue = "gemini", matchIfMissing = true)
@ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "google-genai")
@ConditionalOnProperty(name = "integrations.gemini.guest.free-tier-verified", havingValue = "true")
class GeminiGuestClientConfiguration {
    @Bean
    Client guestGeminiClient(GoogleGenAiConnectionProperties connection) {
        String apiKey = connection.getApiKey();
        Assert.hasText(apiKey, "A Gemini API key is required for guest suggestions");
        return Client.builder()
                .apiKey(apiKey)
                .vertexAI(false)
                .httpOptions(HttpOptions.builder().retryOptions(HttpRetryOptions.builder().attempts(1)).build())
                .build();
    }

    @Bean
    RetryTemplate guestGeminiRetryTemplate() {
        return new RetryTemplate(RetryPolicy.withMaxRetries(0));
    }
}
