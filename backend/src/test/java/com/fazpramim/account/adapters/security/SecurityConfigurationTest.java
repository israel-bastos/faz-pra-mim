package com.fazpramim.account.adapters.security;

import com.fazpramim.account.adapters.persistence.LocalCredentialModel;
import com.fazpramim.account.adapters.persistence.LocalCredentialRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SecurityConfigurationTest {
    @Test
    void decoderAcceptsAccessTokenIssuedForCurrentCredentialVersion() {
        byte[] secretBytes = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        SecretKey secretKey = new SecretKeySpec(secretBytes, "HmacSHA256");
        UUID accountId = UUID.randomUUID();
        LocalCredentialRepository credentials = mock(LocalCredentialRepository.class);
        LocalCredentialModel credential = new LocalCredentialModel();
        credential.setAccountId(accountId);
        credential.setCredentialVersion(0);
        when(credentials.findByAccountId(accountId)).thenReturn(Optional.of(credential));

        SecurityConfiguration configuration = new SecurityConfiguration();
        var encoder = configuration.jwtEncoder(secretKey);
        var decoder = configuration.jwtDecoder(secretKey, credentials);
        Instant now = Instant.now();
        String token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().subject(accountId.toString()).issuedAt(now)
                        .expiresAt(now.plusSeconds(60)).claim("credentialVersion", 0).build())).getTokenValue();

        assertEquals(accountId.toString(), decoder.decode(token).getSubject());
    }

    @Test
    void decoderRejectsAccessTokenIssuedBeforePasswordReset() {
        byte[] secretBytes = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        SecretKey secretKey = new SecretKeySpec(secretBytes, "HmacSHA256");
        UUID accountId = UUID.randomUUID();
        LocalCredentialRepository credentials = mock(LocalCredentialRepository.class);
        LocalCredentialModel credential = new LocalCredentialModel();
        credential.setAccountId(accountId);
        credential.setCredentialVersion(1);
        when(credentials.findByAccountId(accountId)).thenReturn(Optional.of(credential));

        SecurityConfiguration configuration = new SecurityConfiguration();
        var encoder = configuration.jwtEncoder(secretKey);
        var decoder = configuration.jwtDecoder(secretKey, credentials);
        Instant now = Instant.now();
        String oldToken = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().subject(accountId.toString()).issuedAt(now)
                        .expiresAt(now.plusSeconds(60)).claim("credentialVersion", 0).build())).getTokenValue();

        assertThrows(Exception.class, () -> decoder.decode(oldToken));
    }
}
