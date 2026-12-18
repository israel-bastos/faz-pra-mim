package com.fazpramim.account.application;

import com.fazpramim.account.adapters.persistence.AccountProfileRepository;
import com.fazpramim.account.adapters.persistence.EmailTokenModel;
import com.fazpramim.account.adapters.persistence.EmailTokenRepository;
import com.fazpramim.account.adapters.persistence.LocalCredentialModel;
import com.fazpramim.account.adapters.persistence.LocalCredentialRepository;
import com.fazpramim.account.adapters.persistence.RefreshSessionModel;
import com.fazpramim.account.adapters.persistence.RefreshSessionRepository;
import com.fazpramim.account.adapters.persistence.RecoveryPhraseRepository;
import com.fazpramim.account.adapters.persistence.RecoveryAttemptRepository;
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
    private RecoveryPhraseRepository recoveryPhrases;
    private RecoveryAttemptRepository recoveryAttempts;
    private JavaMailSender mailSender;
    private PasswordEncoder passwordEncoder;
    private AccountAuthenticationService service;

    @BeforeEach
    void setUp() {
        profiles = mock(AccountProfileRepository.class);
        credentials = mock(LocalCredentialRepository.class);
        tokens = mock(EmailTokenRepository.class);
        sessions = mock(RefreshSessionRepository.class);
        recoveryPhrases = mock(RecoveryPhraseRepository.class);
        recoveryAttempts = mock(RecoveryAttemptRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        mailSender = mock(JavaMailSender.class);
        service = new AccountAuthenticationService(profiles, credentials, tokens, sessions, passwordEncoder,
                recoveryPhrases, recoveryAttempts, mock(JwtEncoder.class), mailSender, new LocalPasswordPolicy(),
                "http://localhost:8081", "test@example.com", false);
    }

    @Test
    void registrationCreatesUnconfirmedAccountAndStartsSessionWithoutSendingEmail() {
        when(profiles.saveAndFlush(any())).thenAnswer(invocation -> {
            var profile = (com.fazpramim.account.adapters.persistence.AccountProfileModel) invocation.getArgument(0);
            profile.setAccountId(UUID.randomUUID());
            return profile;
        });
        when(passwordEncoder.encode("aA12bc")).thenReturn("password-hash");
        when(passwordEncoder.encode("Minha frase longa de recuperação 123")).thenReturn("phrase-hash");
        LocalCredentialModel savedCredential = new LocalCredentialModel();
        savedCredential.setCredentialVersion(0);
        when(credentials.findByAccountId(any())).thenReturn(Optional.of(savedCredential));
        byte[] secretBytes = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        SecretKey secretKey = new SecretKeySpec(secretBytes, "HmacSHA256");
        service = new AccountAuthenticationService(profiles, credentials, tokens, sessions, passwordEncoder,
                recoveryPhrases, recoveryAttempts, new com.fazpramim.account.adapters.security.SecurityConfiguration().jwtEncoder(secretKey),
                mailSender, new LocalPasswordPolicy(), "http://localhost:8081", "test@example.com", false);
        MockHttpServletResponse response = new MockHttpServletResponse();

        var profile = service.register("band@example.com", "aA12bc", "Banda", "São Paulo", "11999999999",
                "Minha frase longa de recuperação 123", response);

        assertEquals(false, profile.isEmailConfirmed());
        assertEquals(2, response.getHeaders(HttpHeaders.SET_COOKIE).size());
        verify(sessions).save(any(RefreshSessionModel.class));
        verify(recoveryPhrases).save(org.mockito.ArgumentMatchers.argThat(phrase ->
                "phrase-hash".equals(phrase.getPhraseHash()) && profile.getAccountId().equals(phrase.getAccountId())));
        verify(tokens, never()).save(any());
        verify(mailSender, never()).send(any(org.springframework.mail.SimpleMailMessage.class));
    }

    @Test
    void registrationValidatesRecoveryPhraseBounds() {
        service = new AccountAuthenticationService(profiles, credentials, tokens, sessions, passwordEncoder,
                recoveryPhrases, recoveryAttempts, mock(JwtEncoder.class), mailSender, new LocalPasswordPolicy(),
                "http://localhost:8081", "test@example.com", false);
        assertThrows(ResponseStatusException.class, () -> service.register("band@example.com", "aA12bc", "Banda",
                "São Paulo", "11999999999", "x".repeat(29), new MockHttpServletResponse()));
        assertThrows(ResponseStatusException.class, () -> service.register("band@example.com", "aA12bc", "Banda",
                "São Paulo", "11999999999", "x".repeat(301), new MockHttpServletResponse()));
    }

    @Test
    void registrationAcceptsTrimmedRecoveryPhrasesAtBothLimits() {
        when(profiles.saveAndFlush(any())).thenAnswer(invocation -> {
            var profile = (com.fazpramim.account.adapters.persistence.AccountProfileModel) invocation.getArgument(0);
            profile.setAccountId(UUID.randomUUID());
            return profile;
        });
        when(passwordEncoder.encode(any())).thenReturn("hashed-value");
        LocalCredentialModel savedCredential = new LocalCredentialModel();
        savedCredential.setCredentialVersion(0);
        when(credentials.findByAccountId(any())).thenReturn(Optional.of(savedCredential));
        byte[] secretBytes = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        SecretKey secretKey = new SecretKeySpec(secretBytes, "HmacSHA256");
        service = new AccountAuthenticationService(profiles, credentials, tokens, sessions, passwordEncoder,
                recoveryPhrases, recoveryAttempts, new com.fazpramim.account.adapters.security.SecurityConfiguration().jwtEncoder(secretKey),
                mailSender, new LocalPasswordPolicy(), "http://localhost:8081", "test@example.com", false);

        service.register("first@example.com", "aA12bc", "Banda", "São Paulo", "11999999999",
                "  " + "x".repeat(30) + "  ", new MockHttpServletResponse());
        service.register("second@example.com", "aA12bc", "Banda", "São Paulo", "11999999999",
                "x".repeat(300), new MockHttpServletResponse());

        verify(recoveryPhrases, org.mockito.Mockito.times(2)).save(any());
    }

    @Test
    void registrationDoesNotSendConfirmationEmail() {
        when(profiles.saveAndFlush(any())).thenAnswer(invocation -> {
            var profile = (com.fazpramim.account.adapters.persistence.AccountProfileModel) invocation.getArgument(0);
            profile.setAccountId(UUID.randomUUID());
            return profile;
        });
        when(passwordEncoder.encode("aA12bc")).thenReturn("password-hash");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(passwordEncoder.encode("phrase 123456789012345678901234567890")).thenReturn("phrase-hash");
        LocalCredentialModel savedCredential = new LocalCredentialModel();
        savedCredential.setCredentialVersion(0);
        when(credentials.findByAccountId(any())).thenReturn(Optional.of(savedCredential));
        byte[] secretBytes = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        SecretKey secretKey = new SecretKeySpec(secretBytes, "HmacSHA256");
        service = new AccountAuthenticationService(profiles, credentials, tokens, sessions, passwordEncoder,
                recoveryPhrases, recoveryAttempts, new com.fazpramim.account.adapters.security.SecurityConfiguration().jwtEncoder(secretKey),
                mailSender, new LocalPasswordPolicy(), "http://localhost:8081", "test@example.com", false);
        service.register("band@example.com", "aA12bc", "Banda", "São Paulo", "11999999999",
                "phrase 123456789012345678901234567890", response);

        verify(recoveryPhrases).save(any());
        verify(tokens, never()).save(any());
        verify(mailSender, never()).send(any(org.springframework.mail.SimpleMailMessage.class));
        verify(sessions).save(any());
        assertEquals(2, response.getHeaders(HttpHeaders.SET_COOKIE).size());
    }

    @Test
    void rejectsEmailChange() {
        UUID accountId = UUID.randomUUID();
        var profile = new com.fazpramim.account.adapters.persistence.AccountProfileModel();
        profile.setAccountId(accountId);
        profile.setEmail("band@example.com");
        when(profiles.findById(accountId)).thenReturn(Optional.of(profile));
        service = new AccountAuthenticationService(profiles, credentials, tokens, sessions, passwordEncoder,
                recoveryPhrases, recoveryAttempts, mock(JwtEncoder.class), mailSender, new LocalPasswordPolicy(),
                "http://localhost:8081", "test@example.com", false);

        assertThrows(ResponseStatusException.class, () -> service.updateProfile(accountId, "new@example.com",
                "Banda", "São Paulo", "11999999999"));

        assertEquals("band@example.com", profile.getEmail());
        verify(profiles, never()).save(any());
        verify(mailSender, never()).send(any(org.springframework.mail.SimpleMailMessage.class));
    }

    @Test
    void passwordResetByRecoveryPhraseChangesHashAndRevokesEverySession() throws Exception {
        UUID accountId = UUID.randomUUID();
        var profile = new com.fazpramim.account.adapters.persistence.AccountProfileModel();
        profile.setAccountId(accountId);
        profile.setEmail("artist@example.com");
        LocalCredentialModel credential = new LocalCredentialModel();
        credential.setAccountId(accountId);
        credential.setPasswordHash("old-hash");
        credential.setCredentialVersion(4);
        var recoveryPhrase = new com.fazpramim.account.adapters.persistence.RecoveryPhraseModel();
        recoveryPhrase.setAccountId(accountId);
        recoveryPhrase.setPhraseHash("phrase-hash");
        when(profiles.findByEmail("artist@example.com")).thenReturn(Optional.of(profile));
        when(credentials.findByAccountId(accountId)).thenReturn(Optional.of(credential));
        when(recoveryPhrases.findById(accountId)).thenReturn(Optional.of(recoveryPhrase));
        when(passwordEncoder.matches("Minha frase de recuperação guardada pela banda", "phrase-hash")).thenReturn(true);
        when(passwordEncoder.encode("bB33dD")).thenReturn("new-hash");
        when(recoveryAttempts.increment(any())).thenReturn(1);

        service.resetPassword("artist@example.com", "Minha frase de recuperação guardada pela banda", "bB33dD", "192.0.2.4");

        assertEquals("new-hash", credential.getPasswordHash());
        assertEquals(5, credential.getCredentialVersion());
        verify(credentials).save(credential);
        verify(sessions).deleteAllByAccountId(accountId);
        verify(recoveryAttempts).delete(any());
        verify(tokens, never()).save(any());
        verify(mailSender, never()).send(any(org.springframework.mail.SimpleMailMessage.class));
    }

    @Test
    void nonexistentAccountAndWrongRecoveryPhraseReturnTheSameUnauthorizedError() {
        when(recoveryAttempts.increment(any())).thenReturn(1);
        when(profiles.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        ResponseStatusException missing = assertThrows(ResponseStatusException.class,
                () -> service.resetPassword("missing@example.com", "wrong phrase that is long enough", "bB33dD", "192.0.2.4"));

        UUID accountId = UUID.randomUUID();
        var profile = new com.fazpramim.account.adapters.persistence.AccountProfileModel();
        profile.setAccountId(accountId);
        profile.setEmail("artist@example.com");
        var phrase = new com.fazpramim.account.adapters.persistence.RecoveryPhraseModel();
        phrase.setPhraseHash("phrase-hash");
        when(profiles.findByEmail("artist@example.com")).thenReturn(Optional.of(profile));
        when(recoveryPhrases.findById(accountId)).thenReturn(Optional.of(phrase));
        when(passwordEncoder.matches("wrong phrase that is long enough", "phrase-hash")).thenReturn(false);
        ResponseStatusException incorrect = assertThrows(ResponseStatusException.class,
                () -> service.resetPassword("artist@example.com", "wrong phrase that is long enough", "bB33dD", "192.0.2.4"));

        assertEquals(missing.getStatusCode(), incorrect.getStatusCode());
        assertEquals(missing.getReason(), incorrect.getReason());
    }

    @Test
    void recoveryBlocksFourthAttemptForIdentifierAndTwentyFirstForOriginBeforeLookingUpAccount() {
        when(recoveryAttempts.increment(any())).thenReturn(4, 1);

        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> service.resetPassword("artist@example.com", "wrong phrase that is long enough", "bB33dD", "192.0.2.4"));

        assertEquals(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, failure.getStatusCode());
        verify(profiles, never()).findByEmail(any());
    }

    @Test
    void threeFailedPhraseAttemptsAreAllowedAndTheNextOneIsBlocked() {
        when(recoveryAttempts.increment(any())).thenReturn(1, 1, 2, 2, 3, 3, 4, 4);
        when(profiles.findByEmail("artist@example.com")).thenReturn(Optional.empty());

        for (int attempt = 0; attempt < 3; attempt++) {
            assertThrows(ResponseStatusException.class,
                    () -> service.resetPassword("artist@example.com", "wrong phrase that is long enough", "bB33dD", "192.0.2.4"));
        }
        ResponseStatusException blocked = assertThrows(ResponseStatusException.class,
                () -> service.resetPassword("artist@example.com", "wrong phrase that is long enough", "bB33dD", "192.0.2.4"));

        assertEquals(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, blocked.getStatusCode());
        verify(profiles, org.mockito.Mockito.times(3)).findByEmail("artist@example.com");
    }

    @Test
    void twentyFirstAttemptFromTheSameOriginIsBlockedAcrossIdentifiers() {
        when(recoveryAttempts.increment(any())).thenReturn(1, 21);

        ResponseStatusException blocked = assertThrows(ResponseStatusException.class,
                () -> service.resetPassword("another@example.com", "wrong phrase that is long enough", "bB33dD", "192.0.2.4"));

        assertEquals(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, blocked.getStatusCode());
        verify(profiles, never()).findByEmail(any());
    }

    @Test
    void recoveryAcceptsTrimmedPhrasesAtBothLimitsAndRejectsValuesOutsideThem() {
        UUID accountId = UUID.randomUUID();
        var profile = new com.fazpramim.account.adapters.persistence.AccountProfileModel();
        profile.setAccountId(accountId);
        var phrase = new com.fazpramim.account.adapters.persistence.RecoveryPhraseModel();
        phrase.setPhraseHash("phrase-hash");
        var credential = new LocalCredentialModel();
        credential.setAccountId(accountId);
        when(profiles.findByEmail("artist@example.com")).thenReturn(Optional.of(profile));
        when(recoveryPhrases.findById(accountId)).thenReturn(Optional.of(phrase));
        when(credentials.findByAccountId(accountId)).thenReturn(Optional.of(credential));
        when(passwordEncoder.matches(any(), org.mockito.ArgumentMatchers.eq("phrase-hash"))).thenReturn(true);
        when(passwordEncoder.encode("bB33dD")).thenReturn("new-hash");
        when(recoveryAttempts.increment(any())).thenReturn(1);

        service.resetPassword("artist@example.com", "  " + "x".repeat(30) + "  ", "bB33dD", "192.0.2.4");
        service.resetPassword("artist@example.com", "x".repeat(300), "bB33dD", "192.0.2.4");

        assertEquals(org.springframework.http.HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.resetPassword("artist@example.com", "x".repeat(29), "bB33dD", "192.0.2.4")).getStatusCode());
        assertEquals(org.springframework.http.HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.resetPassword("artist@example.com", "x".repeat(301), "bB33dD", "192.0.2.4")).getStatusCode());
    }

    @Test
    void unconfirmedAccountCannotStartASession() {
        UUID accountId = UUID.randomUUID();
        com.fazpramim.account.adapters.persistence.AccountProfileModel profile = new com.fazpramim.account.adapters.persistence.AccountProfileModel();
        profile.setAccountId(accountId);
        profile.setEmail("artist@example.com");
        profile.setEmailConfirmed(false);
        when(profiles.findByEmail("artist@example.com")).thenReturn(Optional.of(profile));
        LocalCredentialModel credential = new LocalCredentialModel();
        credential.setPasswordHash("password-hash");
        when(credentials.findByAccountId(accountId)).thenReturn(Optional.of(credential));
        when(passwordEncoder.matches("aA12bc", "password-hash")).thenReturn(true);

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
                recoveryPhrases, recoveryAttempts, jwtEncoder, mailSender, new LocalPasswordPolicy(),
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
                recoveryPhrases, recoveryAttempts,
                new com.fazpramim.account.adapters.security.SecurityConfiguration().jwtEncoder(secretKey),
                mailSender, new LocalPasswordPolicy(), "http://localhost:8081", "test@example.com", false);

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
