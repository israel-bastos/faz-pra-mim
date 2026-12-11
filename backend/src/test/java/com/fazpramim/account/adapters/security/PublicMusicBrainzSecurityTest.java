package com.fazpramim.account.adapters.security;

import com.fazpramim.account.adapters.persistence.LocalCredentialRepository;
import com.fazpramim.library.adapters.web.PublicMusicBrainzController;
import com.fazpramim.library.application.PublicMusicBrainzService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PublicMusicBrainzController.class, properties = {
        "security.jwt.secret=0123456789abcdef0123456789abcdef",
        "app.frontend-origin=http://localhost:8081",
        "app.cookies-secure=false"
})
@Import(SecurityConfiguration.class)
@EnableWebSecurity
class PublicMusicBrainzSecurityTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PublicMusicBrainzService service;

    @MockitoBean
    private LocalCredentialRepository credentials;

    @Test
    void metadataSearchIsPublicButAccountLibraryRemainsProtected() throws Exception {
        when(service.search("Title", "Artist")).thenReturn(java.util.List.of());

        mockMvc.perform(get("/api/musicbrainz-recordings").queryParam("title", "Title").queryParam("artist", "Artist"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/songs"))
                .andExpect(status().isUnauthorized());
    }
}
