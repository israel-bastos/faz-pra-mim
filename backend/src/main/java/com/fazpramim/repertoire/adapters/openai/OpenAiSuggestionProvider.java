package com.fazpramim.repertoire.adapters.openai;

import com.fazpramim.repertoire.application.SuggestionProvider;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

final class OpenAiSuggestionProvider implements SuggestionProvider {
    private static final JsonNode FORMAT = new JsonMapper().readTree("""
            {
              "type": "json_schema",
              "name": "repertoire_suggestion",
              "strict": true,
              "schema": {
                "type": "object",
                "additionalProperties": false,
                "required": ["songs"],
                "properties": {
                  "songs": {
                    "type": "array",
                    "items": {
                      "type": "object",
                      "additionalProperties": false,
                      "required": ["songId", "stage", "setNumber"],
                      "properties": {
                        "songId": {"type": "string"},
                        "stage": {"type": "integer"},
                        "setNumber": {"type": "integer"}
                      }
                    }
                  }
                }
              }
            }
            """);

    private final RestClient client;
    private final String apiKey;
    private final String model;
    private final int maxOutputTokens;

    OpenAiSuggestionProvider(RestClient.Builder builder, String apiKey, String model, int maxOutputTokens) {
        this.client = builder.baseUrl("https://api.openai.com/v1").build();
        this.apiKey = apiKey;
        this.model = model;
        this.maxOutputTokens = maxOutputTokens;
    }

    @Override
    public boolean isAvailable() {
        return !apiKey.isBlank() && !model.isBlank() && maxOutputTokens >= 16;
    }

    @Override
    public String suggest(String prompt) {
        return suggestGuest(prompt, maxOutputTokens);
    }

    @Override
    public String suggestGuest(String prompt, int maxOutputTokens) {
        if (!isAvailable() || maxOutputTokens < 16) {
            throw new IllegalStateException("AI_NOT_CONFIGURED");
        }
        JsonNode response = client.post()
                .uri("/responses")
                .headers(headers -> headers.setBearerAuth(apiKey))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "model", model,
                        "input", prompt,
                        "max_output_tokens", maxOutputTokens,
                        "store", false,
                        "text", Map.of("format", FORMAT)))
                .retrieve()
                .body(JsonNode.class);

        if (response == null || !"completed".equals(response.path("status").asText())) {
            throw new IllegalStateException("AI_RESPONSE_INCOMPLETE");
        }

        StringBuilder text = new StringBuilder();
        for (JsonNode item : response.path("output")) {
            if (!"message".equals(item.path("type").asText()) || !"assistant".equals(item.path("role").asText())) {
                continue;
            }
            for (JsonNode content : item.path("content")) {
                String type = content.path("type").asText();
                if ("refusal".equals(type)) {
                    throw new IllegalStateException("AI_RESPONSE_REFUSED");
                }
                if ("output_text".equals(type)) {
                    text.append(content.path("text").asText());
                }
            }
        }
        if (text.toString().isBlank()) {
            throw new IllegalStateException("AI_RESPONSE_EMPTY");
        }
        return text.toString();
    }
}
