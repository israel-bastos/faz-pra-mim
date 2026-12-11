package com.fazpramim.repertoire.adapters.gemini;

import com.fazpramim.repertoire.application.SuggestionProvider;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "integrations.repertoire.provider", havingValue = "gemini", matchIfMissing = true)
public final class GeminiSuggestionProvider implements SuggestionProvider {
    private final ObjectProvider<ChatModel> chatModels;
    private final String modelName;

    public GeminiSuggestionProvider(ObjectProvider<ChatModel> chatModels,
            @Value("${spring.ai.google.genai.chat.options.model}") String modelName) {
        this.chatModels = chatModels;
        this.modelName = modelName;
    }

    @Override
    public boolean isAvailable() {
        return chatModels.getIfAvailable() != null;
    }

    @Override
    public String suggest(String prompt) {
        return call(new Prompt(prompt));
    }

    @Override
    public String suggestGuest(String prompt, int maxOutputTokens) {
        var options = GoogleGenAiChatOptions.builder()
                .model(modelName)
                .maxOutputTokens(maxOutputTokens)
                .candidateCount(1)
                .googleSearchRetrieval(false)
                .useCachedContent(false)
                .build();
        return call(new Prompt(prompt, options));
    }

    private String call(Prompt prompt) {
        ChatModel model = chatModels.getIfAvailable();
        if (model == null) throw new IllegalStateException("AI_NOT_CONFIGURED");
        return model.call(prompt).getResult().getOutput().getText();
    }
}
