package com.fazpramim.repertoire.adapters.gemini;

import com.google.genai.Client;
import com.google.genai.errors.ApiException;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.HttpOptions;
import com.sun.net.httpserver.HttpServer;
import org.springframework.ai.chat.model.ChatModel;
import org.junit.jupiter.api.Test;
import org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiChatAutoConfiguration;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.retry.autoconfigure.SpringAiRetryAutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.retry.RetryTemplate;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class GeminiGuestClientConfigurationTest {
    @Test
    void guestClientDoesNotRetryProviderFailuresAtTheSdkLayer() throws Exception {
        var requests = new AtomicInteger();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            try (exchange) {
                int status = requests.incrementAndGet() == 1 ? 503 : 400;
                byte[] body = ("{\"error\":{\"code\":" + status + ",\"message\":\"Test failure\"}}")
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        try {
            new ApplicationContextRunner()
                    .withConfiguration(AutoConfigurations.of(GoogleGenAiChatAutoConfiguration.class,
                            SpringAiRetryAutoConfiguration.class))
                    .withUserConfiguration(GeminiGuestClientConfiguration.class)
                    .withBean(ToolCallingManager.class, () -> mock(ToolCallingManager.class))
                    .withPropertyValues("spring.ai.model.chat=google-genai",
                            "spring.ai.google.genai.api-key=test-key",
                            "spring.ai.google.genai.chat.options.model=gemini-3.5-flash-lite",
                            "integrations.gemini.guest.free-tier-verified=true")
                    .run(context -> {
                        Client client = context.getBean(Client.class);
                        assertEquals("test-key", client.apiKey());
                        assertEquals("gemini-3.5-flash-lite", context.getBean(ChatModel.class).getDefaultOptions().getModel());
                        var options = GenerateContentConfig.builder().httpOptions(HttpOptions.builder()
                                .baseUrl("http://127.0.0.1:" + server.getAddress().getPort()).build()).build();
                        assertThrows(ApiException.class,
                                () -> client.models.generateContent("test-model", "test prompt", options));
                        assertEquals(1, requests.get());
                        assertEquals(1, context.getBeansOfType(RetryTemplate.class).size());
                        var springAttempts = new AtomicInteger();
                        assertThrows(IllegalStateException.class, () -> context.getBean(RetryTemplate.class).invoke(() -> {
                            springAttempts.incrementAndGet();
                            throw new IllegalStateException("Test failure");
                        }));
                        assertEquals(1, springAttempts.get());
                    });
        } finally {
            server.stop(0);
        }
    }
}
