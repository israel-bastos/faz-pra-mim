package com.fazpramim.repertoire.adapters.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import static java.nio.charset.StandardCharsets.UTF_8;

@Component
public class GuestSuggestionVisitor {
    private static final Pattern COOKIE = Pattern.compile("([0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12})\\.([0-9a-f]{64})");
    private final SecretKeySpec key;

    public GuestSuggestionVisitor(@Value("${security.jwt.secret}") String secret) {
        this.key = new SecretKeySpec(secret.getBytes(UTF_8), "HmacSHA256");
    }

    Optional<UUID> readCookie(String cookie) {
        if (cookie == null) return Optional.empty();
        var match = COOKIE.matcher(cookie);
        if (!match.matches()) return Optional.empty();
        byte[] expected = authenticate("guest-suggestion-cookie:", match.group(1));
        byte[] received = HexFormat.of().parseHex(match.group(2));
        return MessageDigest.isEqual(expected, received) ? Optional.of(UUID.fromString(match.group(1))) : Optional.empty();
    }

    UUID fromCsrfCookie(String csrfCookie) {
        // Initial requests using the same CSRF cookie must reserve the same quota.
        var identifier = ByteBuffer.wrap(authenticate("guest-suggestion-visitor:", csrfCookie));
        return new UUID(identifier.getLong(), identifier.getLong());
    }

    String writeCookie(UUID visitor) {
        String id = visitor.toString();
        return id + "." + HexFormat.of().formatHex(authenticate("guest-suggestion-cookie:", id));
    }

    private byte[] authenticate(String purpose, String value) {
        try {
            Mac mac = Mac.getInstance(key.getAlgorithm());
            mac.init(key);
            mac.update(purpose.getBytes(UTF_8));
            return mac.doFinal(value.getBytes(UTF_8));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
