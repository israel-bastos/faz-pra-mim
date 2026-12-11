package com.fazpramim.repertoire.adapters.openai;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenAiSuggestionProviderTest {
    private RestClient.Builder builder;
    private MockRestServiceServer server;
    private OpenAiSuggestionProvider provider;

    @BeforeEach
    void setUp() {
        builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        provider = new OpenAiSuggestionProvider(builder, "test-key", "gpt-6-luna", 4096);
    }

    @Test
    void requestsStructuredOutputAndExtractsTheAssistantText() {
        server.expect(request -> assertEquals("https://api.openai.com/v1/responses", request.getURI().toString()))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(jsonPath("$.model").value("gpt-6-luna"))
                .andExpect(jsonPath("$.input").value("Arrange the songs"))
                .andExpect(jsonPath("$.max_output_tokens").value(512))
                .andExpect(jsonPath("$.store").value(false))
                .andExpect(jsonPath("$.text.format.type").value("json_schema"))
                .andExpect(jsonPath("$.text.format.strict").value(true))
                .andExpect(jsonPath("$.text.format.schema.properties.songs.items.properties.songId.type").value("string"))
                .andRespond(withSuccess("""
                        {"status":"completed","output":[{"type":"reasoning"},{"type":"message","role":"assistant",
                         "content":[{"type":"output_text","text":"{\\"songs\\":[]}"}]}]}
                        """, MediaType.APPLICATION_JSON));

        assertEquals("{\"songs\":[]}", provider.suggestGuest("Arrange the songs", 512));
        server.verify();
    }

    @Test
    void usesConfiguredOutputLimitAndRejectsIncompleteResponses() {
        server.expect(jsonPath("$.max_output_tokens").value(4096))
                .andRespond(withSuccess("""
                        {"status":"incomplete","output":[]}
                        """, MediaType.APPLICATION_JSON));

        assertThrows(IllegalStateException.class, () -> provider.suggest("Arrange the songs"));
        server.verify();
    }

    @Test
    void rejectsRefusals() {
        server.expect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {"status":"completed","output":[{"type":"message","role":"assistant",
                         "content":[{"type":"refusal","refusal":"Refused"}]}]}
                        """, MediaType.APPLICATION_JSON));

        assertThrows(IllegalStateException.class, () -> provider.suggest("Arrange the songs"));
        server.verify();
    }

    @Test
    void isUnavailableWithoutAKey() {
        var unconfigured = new OpenAiSuggestionProvider(builder, "", "gpt-6-luna", 4096);

        assertFalse(unconfigured.isAvailable());
        assertThrows(IllegalStateException.class, () -> unconfigured.suggest("Arrange the songs"));
        server.verify();
    }
}
