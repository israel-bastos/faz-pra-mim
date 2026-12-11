package com.fazpramim.repertoire.adapters.gemini;

import com.fazpramim.repertoire.application.SuggestionProvider;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public final class GeminiSuggestionProvider implements SuggestionProvider {
    private final ObjectProvider<ChatModel> chatModels;

    public GeminiSuggestionProvider(ObjectProvider<ChatModel> chatModels) {
        this.chatModels = chatModels;
    }

    @Override
    public boolean isAvailable() {
        return chatModels.getIfAvailable() != null;
    }

    @Override
    public String suggest(String prompt) {
        ChatModel model = chatModels.getIfAvailable();
        if (model == null) throw new IllegalStateException("AI_NOT_CONFIGURED");
        return model.call(new Prompt(prompt)).getResult().getOutput().getText();
    }
}
