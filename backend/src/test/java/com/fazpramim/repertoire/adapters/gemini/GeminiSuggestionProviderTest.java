package com.fazpramim.repertoire.adapters.gemini;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GeminiSuggestionProviderTest {
    @Test
    void guestPromptUsesTheConfiguredModelAlongsideItsTokenLimit() {
        var model = mock(ChatModel.class);
        new ApplicationContextRunner()
                .withBean(ChatModel.class, () -> model)
                .withUserConfiguration(GeminiSuggestionProvider.class)
                .withPropertyValues("spring.ai.google.genai.chat.options.model=gemini-3.5-flash-lite")
                .run(context -> {
                    var provider = context.getBean(GeminiSuggestionProvider.class);
                    var stop = new IllegalStateException("Captured prompt");
                    when(model.call(any(Prompt.class))).thenAnswer(call -> {
                        Prompt prompt = call.getArgument(0);
                        var options = (GoogleGenAiChatOptions) prompt.getOptions();
                        assertEquals("gemini-3.5-flash-lite", options.getModel());
                        assertEquals(4096, options.getMaxOutputTokens());
                        throw stop;
                    });
                    assertEquals(stop, assertThrows(IllegalStateException.class,
                            () -> provider.suggestGuest("Test prompt", 4096)));
                });
    }
}
