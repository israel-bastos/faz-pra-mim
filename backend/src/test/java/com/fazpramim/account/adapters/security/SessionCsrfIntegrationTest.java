package com.fazpramim.account.adapters.security;

import com.fazpramim.account.adapters.persistence.LocalCredentialRepository;
import com.fazpramim.account.adapters.web.RefreshTokenController;
import com.fazpramim.account.application.AccountAuthenticationService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RefreshTokenController.class, properties = {
        "security.jwt.secret=0123456789abcdef0123456789abcdef",
        "app.frontend-origin=http://localhost:8081",
        "app.cookies-secure=false"
})
@Import(SecurityConfiguration.class)
@EnableWebSecurity
class SessionCsrfIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountAuthenticationService service;

    @MockitoBean
    private LocalCredentialRepository credentials;

    @Test
    void refreshMutationWithoutCsrfHeaderIsRejectedBeforeServiceCall() throws Exception {
        mockMvc.perform(post("/api/refresh-tokens").cookie(new Cookie("REFRESH-TOKEN", "refresh")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

}
