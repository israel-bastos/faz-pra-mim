package com.fazpramim.account.adapters.security;

import com.fazpramim.account.adapters.persistence.LocalCredentialRepository;
import com.fazpramim.account.adapters.web.CsrfTokenController;
import com.fazpramim.repertoire.adapters.web.GuestSuggestionController;
import com.fazpramim.repertoire.adapters.web.GuestSuggestionVisitor;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;

@WebMvcTest(controllers = {GuestSuggestionController.class, CsrfTokenController.class}, properties = {
        "security.jwt.secret=0123456789abcdef0123456789abcdef",
        "app.frontend-origin=http://localhost:8081",
        "app.cookies-secure=false"
})
@Import({SecurityConfiguration.class, GuestSuggestionVisitor.class})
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
        String csrfToken = new tools.jackson.databind.json.JsonMapper()
                .readTree(csrfResponse.getResponse().getContentAsString()).path("token").asText();
        String body = "{\"sets\":[{\"setNumber\":1,\"durationMinutes\":60,\"targetSongCount\":15}],\"songs\":["
                + "{\"songId\":\"" + songId + "\",\"title\":\"Title\",\"artist\":\"Artist\",\"durationSeconds\":3601}]}";
        whenSuggestionReturns(songId);

        MvcResult initial = mockMvc.perform(post("/api/repertoire-suggestions").cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(cookie().httpOnly("guest-suggestion-id", true)).andReturn();
        Cookie visitor = initial.getResponse().getCookie("guest-suggestion-id");
        mockMvc.perform(post("/api/repertoire-suggestions")
                        .cookie(csrfCookie, new Cookie("guest-suggestion-id", UUID.randomUUID().toString()))
                        .header("X-XSRF-TOKEN", csrfToken).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(cookie().value("guest-suggestion-id", visitor.getValue()));
        mockMvc.perform(post("/api/repertoire-suggestions").cookie(csrfCookie, visitor)
                        .header("X-XSRF-TOKEN", csrfToken).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(cookie().doesNotExist("guest-suggestion-id"));
        mockMvc.perform(post("/api/repertoire-suggestions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        var visitors = org.mockito.ArgumentCaptor.forClass(UUID.class);
        verify(service, times(3)).suggest(any(), visitors.capture());
        assertEquals(1, visitors.getAllValues().stream().distinct().count());
    }

    private void whenSuggestionReturns(UUID songId) {
        org.mockito.Mockito.when(service.suggest(any(), any())).thenReturn(new GuestRepertoireSuggestion(
                List.of(new GuestRepertoireSuggestion.SongSelection(songId, 1, 1))));
    }
}
