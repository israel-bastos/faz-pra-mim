package com.fazpramim.repertoire.adapters.openai;

import com.fazpramim.repertoire.application.SuggestionProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "integrations.repertoire.provider", havingValue = "openai")
class OpenAiSuggestionConfiguration {
    @Bean
    SuggestionProvider openAiSuggestionProvider(
            @Value("${integrations.openai.api-key}") String apiKey,
            @Value("${integrations.openai.model}") String model,
            @Value("${integrations.openai.max-output-tokens}") int maxOutputTokens) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(45));
        var builder = RestClient.builder().requestFactory(requestFactory);
        return new OpenAiSuggestionProvider(builder, apiKey, model, maxOutputTokens);
    }
}
