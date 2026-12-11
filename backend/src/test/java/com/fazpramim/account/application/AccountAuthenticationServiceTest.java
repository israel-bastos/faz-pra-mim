package com.fazpramim.account.application;

import com.fazpramim.account.adapters.persistence.AccountProfileRepository;
import com.fazpramim.account.adapters.persistence.EmailTokenModel;
import com.fazpramim.account.adapters.persistence.EmailTokenRepository;
import com.fazpramim.account.adapters.persistence.LocalCredentialModel;
import com.fazpramim.account.adapters.persistence.LocalCredentialRepository;
import com.fazpramim.account.adapters.persistence.RefreshSessionModel;
import com.fazpramim.account.adapters.persistence.RefreshSessionRepository;
import com.fazpramim.account.domain.LocalPasswordPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.http.HttpHeaders;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountAuthenticationServiceTest {
    private AccountProfileRepository profiles;
    private LocalCredentialRepository credentials;
    private EmailTokenRepository tokens;
    private RefreshSessionRepository sessions;
    private PasswordEncoder passwordEncoder;
    private AccountAuthenticationService service;

    @BeforeEach
    void setUp() {
        profiles = mock(AccountProfileRepository.class);
        credentials = mock(LocalCredentialRepository.class);
        tokens = mock(EmailTokenRepository.class);
        sessions = mock(RefreshSessionRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        service = new AccountAuthenticationService(profiles, credentials, tokens, sessions, passwordEncoder,
                mock(JwtEncoder.class), mock(JavaMailSender.class), new LocalPasswordPolicy(),
                "http://localhost:8081", "test@example.com", false);
    }

    @Test
    void passwordResetChangesHashAndRevokesEveryRefreshSession() throws Exception {
        UUID accountId = UUID.randomUUID();
        String rawToken = "single-use-token";
        EmailTokenModel token = new EmailTokenModel();
        token.setAccountId(accountId);
        token.setTokenType("PASSWORD_RESET");
        token.setTokenHash(hash(rawToken));
        token.setExpiresAt(Instant.now().plusSeconds(60));
        LocalCredentialModel credential = new LocalCredentialModel();
        credential.setAccountId(accountId);
        credential.setPasswordHash("old-hash");
        credential.setCredentialVersion(4);
        when(tokens.findByTokenHashAndConsumedFalse(hash(rawToken))).thenReturn(Optional.of(token));
        when(credentials.findByAccountId(accountId)).thenReturn(Optional.of(credential));
        when(passwordEncoder.encode("bB33dD")).thenReturn("new-hash");

        service.resetPassword(rawToken, "bB33dD");

        assertEquals("new-hash", credential.getPasswordHash());
        assertEquals(5, credential.getCredentialVersion());
        verify(credentials).save(credential);
        verify(sessions).deleteAllByAccountId(accountId);
        verify(tokens).save(token);
        org.junit.jupiter.api.Assertions.assertTrue(token.isConsumed());
    }

    @Test
    void unconfirmedAccountCannotStartASession() {
        UUID accountId = UUID.randomUUID();
        com.fazpramim.account.adapters.persistence.AccountProfileModel profile = new com.fazpramim.account.adapters.persistence.AccountProfileModel();
        profile.setAccountId(accountId);
        profile.setEmail("artist@example.com");
        profile.setEmailConfirmed(false);
        when(profiles.findByEmail("artist@example.com")).thenReturn(Optional.of(profile));

        assertThrows(ResponseStatusException.class,
                () -> service.login("artist@example.com", "aA12bc", mock(jakarta.servlet.http.HttpServletResponse.class)));
        verify(sessions, never()).save(any());
    }

    @Test
    void invalidPasswordCannotStartASession() {
        UUID accountId = UUID.randomUUID();
        var profile = new com.fazpramim.account.adapters.persistence.AccountProfileModel();
        profile.setAccountId(accountId);
        profile.setEmail("artist@example.com");
        profile.setEmailConfirmed(true);
        LocalCredentialModel credential = new LocalCredentialModel();
        credential.setAccountId(accountId);
        credential.setPasswordHash("password-hash");
        when(profiles.findByEmail("artist@example.com")).thenReturn(Optional.of(profile));
        when(credentials.findByAccountId(accountId)).thenReturn(Optional.of(credential));
        when(passwordEncoder.matches("wrong-pass", "password-hash")).thenReturn(false);

        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> service.login("artist@example.com", "wrong-pass", mock(jakarta.servlet.http.HttpServletResponse.class)));

        assertEquals(org.springframework.http.HttpStatus.UNAUTHORIZED, failure.getStatusCode());
        verify(sessions, never()).save(any());
    }

    @Test
    void loginIssuesFifteenMinuteAccessAndThirtyDayRefreshCookiesAndStoresOnlyRefreshHash() throws Exception {
        UUID accountId = UUID.randomUUID();
        var profile = new com.fazpramim.account.adapters.persistence.AccountProfileModel();
        profile.setAccountId(accountId);
        profile.setEmail("artist@example.com");
        profile.setEmailConfirmed(true);
        LocalCredentialModel credential = new LocalCredentialModel();
        credential.setAccountId(accountId);
        credential.setPasswordHash("password-hash");
        credential.setCredentialVersion(0);
        when(profiles.findByEmail("artist@example.com")).thenReturn(Optional.of(profile));
        when(credentials.findByAccountId(accountId)).thenReturn(Optional.of(credential));
        when(passwordEncoder.matches("aA12bc", "password-hash")).thenReturn(true);
        byte[] secretBytes = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        SecretKey secretKey = new SecretKeySpec(secretBytes, "HmacSHA256");
        JwtEncoder jwtEncoder = new com.fazpramim.account.adapters.security.SecurityConfiguration().jwtEncoder(secretKey);
        service = new AccountAuthenticationService(profiles, credentials, tokens, sessions, passwordEncoder,
                jwtEncoder, mock(JavaMailSender.class), new LocalPasswordPolicy(),
                "http://localhost:8081", "test@example.com", true);
        MockHttpServletResponse response = new MockHttpServletResponse();

        service.login("artist@example.com", "aA12bc", response);

        String accessCookie = response.getHeaders(HttpHeaders.SET_COOKIE).stream()
                .filter(value -> value.startsWith("ACCESS-TOKEN=")).findFirst().orElseThrow();
        String refreshCookie = response.getHeaders(HttpHeaders.SET_COOKIE).stream()
                .filter(value -> value.startsWith("REFRESH-TOKEN=")).findFirst().orElseThrow();
        assertTrue(accessCookie.contains("Max-Age=900"));
        assertTrue(accessCookie.contains("HttpOnly"));
        assertTrue(accessCookie.contains("Secure"));
        assertTrue(refreshCookie.contains("Max-Age=2592000"));
        assertTrue(refreshCookie.contains("HttpOnly"));
        assertTrue(refreshCookie.contains("Secure"));
        String rawRefreshToken = refreshCookie.substring("REFRESH-TOKEN=".length(), refreshCookie.indexOf(';'));
        org.mockito.ArgumentCaptor<RefreshSessionModel> session = org.mockito.ArgumentCaptor.forClass(RefreshSessionModel.class);
        verify(sessions).save(session.capture());
        assertEquals(hash(rawRefreshToken), session.getValue().getTokenHash());
        org.junit.jupiter.api.Assertions.assertNotEquals(rawRefreshToken, session.getValue().getTokenHash());
    }

    @Test
    void refreshRevokesOldTokenAndRejectsItsReuse() throws Exception {
        UUID accountId = UUID.randomUUID();
        String rawToken = "existing-refresh-token";
        RefreshSessionModel oldSession = new RefreshSessionModel();
        oldSession.setAccountId(accountId);
        oldSession.setTokenHash(hash(rawToken));
        oldSession.setExpiresAt(Instant.now().plusSeconds(60));
        when(sessions.findByTokenHashAndRevokedFalse(hash(rawToken))).thenReturn(Optional.of(oldSession));
        var profile = new com.fazpramim.account.adapters.persistence.AccountProfileModel();
        profile.setAccountId(accountId);
        profile.setEmailConfirmed(true);
        when(profiles.findById(accountId)).thenReturn(Optional.of(profile));
        LocalCredentialModel credential = new LocalCredentialModel();
        credential.setAccountId(accountId);
        credential.setCredentialVersion(0);
        when(credentials.findByAccountId(accountId)).thenReturn(Optional.of(credential));
        byte[] secretBytes = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        SecretKey secretKey = new SecretKeySpec(secretBytes, "HmacSHA256");
        service = new AccountAuthenticationService(profiles, credentials, tokens, sessions, passwordEncoder,
                new com.fazpramim.account.adapters.security.SecurityConfiguration().jwtEncoder(secretKey),
                mock(JavaMailSender.class), new LocalPasswordPolicy(), "http://localhost:8081", "test@example.com", false);

        service.refresh(rawToken, new MockHttpServletResponse());

        org.junit.jupiter.api.Assertions.assertTrue(oldSession.isRevoked());
        verify(sessions).save(oldSession);
        when(sessions.findByTokenHashAndRevokedFalse(hash(rawToken))).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.refresh(rawToken, new MockHttpServletResponse()));
    }

    @Test
    void logoutRevokesOnlyPresentedRefreshSessionAndClearsBothCookies() {
        String rawToken = "session-refresh-token";
        RefreshSessionModel session = new RefreshSessionModel();
        session.setTokenHash(hashUnchecked(rawToken));
        when(sessions.findByTokenHashAndRevokedFalse(hashUnchecked(rawToken))).thenReturn(Optional.of(session));
        MockHttpServletResponse response = new MockHttpServletResponse();

        service.logout(rawToken, response);

        org.junit.jupiter.api.Assertions.assertTrue(session.isRevoked());
        verify(sessions).save(session);
        assertEquals(2, response.getHeaders(HttpHeaders.SET_COOKIE).size());
        response.getHeaders(HttpHeaders.SET_COOKIE).forEach(cookie -> assertTrue(cookie.contains("Max-Age=0")));
    }

    private String hashUnchecked(String value) {
        try { return hash(value); } catch (Exception exception) { throw new IllegalStateException(exception); }
    }

    private String hash(String value) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    }
}
