package com.fazpramim.account.adapters.security;

import com.fazpramim.account.adapters.persistence.LocalCredentialRepository;
import com.fazpramim.account.adapters.web.CsrfTokenController;
import com.fazpramim.repertoire.adapters.web.GuestSuggestionController;
import com.fazpramim.repertoire.application.GuestSuggestionService;
import com.fazpramim.repertoire.domain.GuestRepertoireSuggestion;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {GuestSuggestionController.class, CsrfTokenController.class}, properties = {
        "security.jwt.secret=0123456789abcdef0123456789abcdef",
        "app.frontend-origin=http://localhost:8081",
        "app.cookies-secure=false"
})
@Import(SecurityConfiguration.class)
@EnableWebSecurity
class GuestSuggestionSecurityTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GuestSuggestionService service;

    @MockitoBean
    private LocalCredentialRepository credentials;

    @Test
    void allowsAnonymousSuggestionWithCsrfButRequiresCsrfForPublicMutation() throws Exception {
        UUID songId = UUID.randomUUID();
        MvcResult csrfResponse = mockMvc.perform(get("/api/csrf-tokens/current"))
                .andExpect(status().isOk()).andReturn();
        Cookie csrfCookie = csrfResponse.getResponse().getCookie("XSRF-TOKEN");
        String csrfToken = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(csrfResponse.getResponse().getContentAsString()).path("token").asText();
        String body = "{\"durationMinutes\":60,\"setCount\":1,\"songs\":["
                + "{\"songId\":\"" + songId + "\",\"title\":\"Title\",\"artist\":\"Artist\",\"durationSeconds\":3600}]}";
        whenSuggestionReturns(songId);

        mockMvc.perform(post("/api/repertoire-suggestions").cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/repertoire-suggestions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        verify(service).suggest(any());
    }

    private void whenSuggestionReturns(UUID songId) {
        org.mockito.Mockito.when(service.suggest(any())).thenReturn(new GuestRepertoireSuggestion(
                List.of(new GuestRepertoireSuggestion.SongSelection(songId, 1, 1))));
    }
}
