package com.fazpramim.account.application;

import com.fazpramim.account.adapters.persistence.AccountProfileModel;
import com.fazpramim.account.adapters.persistence.AccountProfileRepository;
import com.fazpramim.account.adapters.persistence.EmailTokenModel;
import com.fazpramim.account.adapters.persistence.EmailTokenRepository;
import com.fazpramim.account.adapters.persistence.LocalCredentialModel;
import com.fazpramim.account.adapters.persistence.LocalCredentialRepository;
import com.fazpramim.account.adapters.persistence.RefreshSessionModel;
import com.fazpramim.account.adapters.persistence.RefreshSessionRepository;
import com.fazpramim.account.adapters.persistence.RecoveryPhraseModel;
import com.fazpramim.account.adapters.persistence.RecoveryPhraseRepository;
import com.fazpramim.account.adapters.persistence.RecoveryAttemptRepository;
import com.fazpramim.account.domain.LocalPasswordPolicy;
import com.fazpramim.account.domain.AccountProfile;
import com.fazpramim.common.adapters.mail.PtBrMailMessages;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

@Service
public class AccountAuthenticationService {

    private static final String CONFIRMATION = "CONFIRMATION";
    private static final String EMAIL_CHANGE = "EMAIL_CHANGE";
    private static final String ACCESS_COOKIE = "ACCESS-TOKEN";
    private static final String REFRESH_COOKIE = "REFRESH-TOKEN";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccountProfileRepository profiles;
    private final LocalCredentialRepository credentials;
    private final EmailTokenRepository emailTokens;
    private final RefreshSessionRepository refreshSessions;
    private final RecoveryPhraseRepository recoveryPhrases;
    private final RecoveryAttemptRepository recoveryAttempts;
    private final PasswordEncoder passwordEncoder;
    private final LocalPasswordPolicy passwordPolicy;
    private final JwtEncoder jwtEncoder;
    private final JavaMailSender mailSender;
    private final String appBaseUrl;
    private final String mailFrom;
    private final boolean secureCookies;

    public AccountAuthenticationService(
            AccountProfileRepository profiles,
            LocalCredentialRepository credentials,
            EmailTokenRepository emailTokens,
            RefreshSessionRepository refreshSessions,
            PasswordEncoder passwordEncoder,
            RecoveryPhraseRepository recoveryPhrases,
            RecoveryAttemptRepository recoveryAttempts,
            JwtEncoder jwtEncoder,
            JavaMailSender mailSender,
            LocalPasswordPolicy passwordPolicy,
            @Value("${app.base-url}") String appBaseUrl,
            @Value("${spring.mail.username}") String mailFrom,
            @Value("${app.cookies-secure:true}") boolean secureCookies
    ) {
        this.profiles = profiles;
        this.credentials = credentials;
        this.emailTokens = emailTokens;
        this.refreshSessions = refreshSessions;
        this.recoveryPhrases = recoveryPhrases;
        this.recoveryAttempts = recoveryAttempts;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.mailSender = mailSender;
        this.passwordPolicy = passwordPolicy;
        this.appBaseUrl = appBaseUrl;
        this.mailFrom = mailFrom;
        this.secureCookies = secureCookies;
    }

    @Transactional
    public AccountProfileModel register(String email, String password, String artisticName, String locality, String phone,
                                        String recoveryPhrase, HttpServletResponse response) {
        String normalizedEmail = normalizeEmail(email);
        passwordPolicy.validate(password);
        String normalizedPhrase = validateRecoveryPhrase(recoveryPhrase);
        if (profiles.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS");
        }
        AccountProfile domainProfile = AccountProfile.create(UUID.randomUUID(), artisticName, normalizedEmail, locality, phone);
        AccountProfileModel profile = new AccountProfileModel();
        profile.setEmail(domainProfile.getEmail());
        profile.setArtisticName(domainProfile.getArtisticName());
        profile.setLocality(domainProfile.getLocality());
        profile.setPhone(domainProfile.getPhone());
        profile.setEmailConfirmed(false);
        profile = profiles.saveAndFlush(profile);

        LocalCredentialModel credential = new LocalCredentialModel();
        credential.setAccountId(profile.getAccountId());
        credential.setPasswordHash(passwordEncoder.encode(password));
        credential.setCredentialVersion(0);
        credentials.save(credential);
        RecoveryPhraseModel recoveryPhraseModel = new RecoveryPhraseModel();
        recoveryPhraseModel.setAccountId(profile.getAccountId());
        recoveryPhraseModel.setPhraseHash(passwordEncoder.encode(normalizedPhrase));
        recoveryPhrases.save(recoveryPhraseModel);
        issueSession(profile, response);
        return profile;
    }

    @Transactional
    public void resendConfirmation(String email) {
        profiles.findByEmail(normalizeEmail(email)).filter(profile -> !profile.isEmailConfirmed()).ifPresent(profile -> {
            emailTokens.deleteAllByAccountIdAndTokenType(profile.getAccountId(), CONFIRMATION);
            createAndSendEmailToken(profile, CONFIRMATION, profile.getEmail(), Duration.ofHours(24), "email-confirmation", true);
        });
    }

    @Transactional
    public AccountProfileModel confirmEmail(String token, HttpServletResponse response) {
        EmailTokenModel emailToken = consumeToken(token, null);
        AccountProfileModel profile = profiles.findById(emailToken.getAccountId()).orElseThrow(this::invalidToken);
        if (EMAIL_CHANGE.equals(emailToken.getTokenType())) {
            if (profile.getPendingEmail() == null || !profile.getPendingEmail().equals(emailToken.getTargetEmail())) {
                throw invalidToken();
            }
            profile.setEmail(profile.getPendingEmail());
            profile.setPendingEmail(null);
            profiles.save(profile);
            emailToken.setConsumed(true);
            emailTokens.save(emailToken);
            return profile;
        }
        if (!CONFIRMATION.equals(emailToken.getTokenType())) throw invalidToken();
        profile.setEmailConfirmed(true);
        profiles.save(profile);
        emailToken.setConsumed(true);
        emailTokens.save(emailToken);
        issueSession(profile, response);
        return profile;
    }

    @Transactional
    public void login(String email, String password, HttpServletResponse response) {
        AccountProfileModel profile = profiles.findByEmail(normalizeEmail(email)).orElseThrow(this::invalidLogin);
        LocalCredentialModel credential = credentials.findByAccountId(profile.getAccountId()).orElseThrow(this::invalidLogin);
        if ((!profile.isEmailConfirmed() && !recoveryPhrases.existsById(profile.getAccountId()))
                || !passwordEncoder.matches(password, credential.getPasswordHash())) {
            throw invalidLogin();
        }
        issueSession(profile, response);
    }

    @Transactional
    public void resetPassword(String email, String recoveryPhrase, String newPassword, String origin) {
        passwordPolicy.validate(newPassword);
        String normalizedEmail = normalizeEmail(email);
        String normalizedPhrase = validateRecoveryPhrase(recoveryPhrase);
        String identifierKey = rateLimitKey("identifier", normalizedEmail);
        String originKey = rateLimitKey("origin", origin == null || origin.isBlank() ? "unknown" : origin.trim());
        int identifierAttempts = recoveryAttempts.increment(identifierKey);
        int originAttempts = recoveryAttempts.increment(originKey);
        if (identifierAttempts > 3 || originAttempts > 20) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "RECOVERY_ATTEMPTS_LIMIT");
        }

        AccountProfileModel profile = profiles.findByEmail(normalizedEmail).orElseThrow(this::invalidRecoveryCredentials);
        RecoveryPhraseModel storedPhrase = recoveryPhrases.findById(profile.getAccountId()).orElseThrow(this::invalidRecoveryCredentials);
        if (!passwordEncoder.matches(normalizedPhrase, storedPhrase.getPhraseHash())) throw invalidRecoveryCredentials();
        LocalCredentialModel credential = credentials.findByAccountId(profile.getAccountId()).orElseThrow(this::invalidRecoveryCredentials);
        credential.setPasswordHash(passwordEncoder.encode(newPassword));
        credential.setCredentialVersion(credential.getCredentialVersion() + 1);
        credentials.save(credential);
        refreshSessions.deleteAllByAccountId(credential.getAccountId());
        recoveryAttempts.delete(identifierKey);
    }

    @Transactional
    public void requestEmailChange(UUID accountId, String newEmail) {
        rejectEmailChange();
        AccountProfileModel profile = profiles.findById(accountId).orElseThrow(this::invalidLogin);
        String normalized = normalizeEmail(newEmail);
        if (!normalized.equals(profile.getEmail()) && profiles.existsByEmail(normalized)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS");
        }
        if (normalized.equals(profile.getEmail())) {
            profile.setPendingEmail(null);
            profiles.save(profile);
            emailTokens.deleteAllByAccountIdAndTokenType(accountId, EMAIL_CHANGE);
            return;
        }
        profile.setPendingEmail(normalized);
        profiles.save(profile);
        emailTokens.deleteAllByAccountIdAndTokenType(accountId, EMAIL_CHANGE);
        createAndSendEmailToken(profile, EMAIL_CHANGE, normalized, Duration.ofHours(24), "email-confirmation", false);
    }

    @Transactional(readOnly = true)
    public AccountProfileModel getProfile(UUID accountId) {
        return profiles.findById(accountId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional
    public AccountProfileModel updateProfile(UUID accountId, String newEmail, String artisticName, String locality, String phone) {
        AccountProfileModel current = profiles.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!normalizeEmail(newEmail).equals(current.getEmail())) rejectEmailChange();
        AccountProfileModel profile = profiles.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        AccountProfile domainProfile = AccountProfile.create(accountId, artisticName, profile.getEmail(), locality, phone);
        profile.setArtisticName(domainProfile.getArtisticName());
        profile.setLocality(domainProfile.getLocality());
        profile.setPhone(domainProfile.getPhone());
        profiles.save(profile);
        if (!normalizeEmail(newEmail).equals(profile.getEmail())) requestEmailChange(accountId, newEmail);
        return profile;
    }

    @Transactional
    public void confirmEmailChange(String token) {
        EmailTokenModel emailToken = consumeToken(token, EMAIL_CHANGE);
        AccountProfileModel profile = profiles.findById(emailToken.getAccountId()).orElseThrow(this::invalidToken);
        if (profile.getPendingEmail() == null || !profile.getPendingEmail().equals(emailToken.getTargetEmail())) {
            throw invalidToken();
        }
        if (profiles.existsByEmail(profile.getPendingEmail())) throw new ResponseStatusException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS");
        profile.setEmail(profile.getPendingEmail());
        profile.setPendingEmail(null);
        profiles.save(profile);
        emailToken.setConsumed(true);
        emailTokens.save(emailToken);
    }

    @Transactional
    public void refresh(String rawToken, HttpServletResponse response) {
        if (rawToken == null || rawToken.isBlank()) throw invalidLogin();
        RefreshSessionModel oldSession = refreshSessions.findByTokenHashAndRevokedFalse(hash(rawToken))
                .filter(session -> session.getExpiresAt().isAfter(Instant.now())).orElseThrow(this::invalidLogin);
        AccountProfileModel profile = profiles.findById(oldSession.getAccountId()).orElseThrow(this::invalidLogin);
        oldSession.setRevoked(true);
        refreshSessions.save(oldSession);
        issueSession(profile, response);
    }

    @Transactional
    public void logout(String rawToken, HttpServletResponse response) {
        if (rawToken != null && !rawToken.isBlank()) {
            refreshSessions.findByTokenHashAndRevokedFalse(hash(rawToken)).ifPresent(session -> {
                session.setRevoked(true);
                refreshSessions.save(session);
            });
        }
        clearCookie(ACCESS_COOKIE, response);
        clearCookie(REFRESH_COOKIE, response);
    }

    private void issueSession(AccountProfileModel profile, HttpServletResponse response) {
        LocalCredentialModel credential = credentials.findByAccountId(profile.getAccountId()).orElseThrow(this::invalidLogin);
        Instant now = Instant.now();
        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().subject(profile.getAccountId().toString()).issuedAt(now)
                        .expiresAt(now.plus(Duration.ofMinutes(15))).claim("credentialVersion", credential.getCredentialVersion())
                        .build())).getTokenValue();
        String refreshToken = randomToken();
        RefreshSessionModel session = new RefreshSessionModel();
        session.setAccountId(profile.getAccountId());
        session.setTokenHash(hash(refreshToken));
        session.setExpiresAt(now.plus(Duration.ofDays(30)));
        session.setRevoked(false);
        refreshSessions.save(session);
        setCookie(ACCESS_COOKIE, accessToken, Duration.ofMinutes(15), response);
        setCookie(REFRESH_COOKIE, refreshToken, Duration.ofDays(30), response);
    }

    private EmailTokenModel consumeToken(String rawToken, String expectedType) {
        if (rawToken == null || rawToken.isBlank()) throw invalidToken();
        EmailTokenModel token = emailTokens.findByTokenHashAndConsumedFalse(hash(rawToken)).orElseThrow(this::invalidToken);
        if ((expectedType != null && !expectedType.equals(token.getTokenType())) || !token.getExpiresAt().isAfter(Instant.now())) throw invalidToken();
        return token;
    }

    private void createAndSendEmailToken(AccountProfileModel profile, String tokenType, String targetEmail,
                                         Duration validity, String path, boolean genericDeliveryFailure) {
        String rawToken = randomToken();
        EmailTokenModel token = new EmailTokenModel();
        token.setAccountId(profile.getAccountId());
        token.setTokenHash(hash(rawToken));
        token.setTokenType(tokenType);
        token.setTargetEmail(targetEmail);
        token.setExpiresAt(Instant.now().plus(validity));
        token.setConsumed(false);
        emailTokens.save(token);
        String url = appBaseUrl + "/" + path + "?token=" + rawToken;
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(targetEmail);
        if (CONFIRMATION.equals(tokenType)) {
            message.setSubject(PtBrMailMessages.confirmationSubject());
            message.setText(PtBrMailMessages.confirmationBody(url));
        } else {
            message.setSubject(PtBrMailMessages.emailChangeSubject());
            message.setText(PtBrMailMessages.emailChangeBody(url));
        }
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            if (!genericDeliveryFailure) throw exception;
        }
    }

    private void setCookie(String name, String value, Duration duration, HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(name, value).httpOnly(true).secure(secureCookies)
                .sameSite("Lax").path("/").maxAge(duration).build().toString());
    }

    private void clearCookie(String name, HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(name, "").httpOnly(true).secure(secureCookies)
                .sameSite("Lax").path("/").maxAge(Duration.ZERO).build().toString());
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private String rateLimitKey(String type, String value) {
        return hash(type + ":" + value);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String validateRecoveryPhrase(String phrase) {
        if (phrase == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_RECOVERY_PHRASE");
        String normalized = phrase.trim();
        if (normalized.length() < 30 || normalized.length() > 300) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_RECOVERY_PHRASE");
        }
        return normalized;
    }

    private void rejectEmailChange() {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "EMAIL_CHANGE_DISABLED");
    }

    private ResponseStatusException invalidLogin() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
    }

    private ResponseStatusException invalidRecoveryCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "INVALID_RECOVERY_CREDENTIALS");
    }

    private ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_TOKEN");
    }
}
