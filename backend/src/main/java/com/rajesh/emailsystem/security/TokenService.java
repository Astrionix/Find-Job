package com.rajesh.emailsystem.security;

import com.rajesh.emailsystem.model.AppUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Optional;

@Service
public class TokenService {

    private static final String HMAC_ALG = "HmacSHA256";
    private final byte[] secretBytes;
    private final long tokenTtlHours;

    public TokenService(
            @Value("${app.auth.token-secret:RecruiterEmailSystem-LocalHmacSecretKey-2026-ChangeInProd!}") String secret,
            @Value("${app.auth.token-ttl-hours:168}") long tokenTtlHours) {
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.tokenTtlHours = Math.max(1, tokenTtlHours);
    }

    public String issueToken(AppUser user) {
        long expEpochSec = Instant.now().plus(tokenTtlHours, ChronoUnit.HOURS).getEpochSecond();
        String payload = user.getId() + ":" + user.getUsername() + ":" + expEpochSec;
        String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        String sig = sign(encodedPayload);
        return encodedPayload + "." + sig;
    }

    public Optional<TokenClaims> verifyToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] parts = token.trim().split("\\.");
        if (parts.length != 2) {
            return Optional.empty();
        }
        String encodedPayload = parts[0];
        String expectedSig = sign(encodedPayload);
        if (!MessageDigest.isEqual(
                expectedSig.getBytes(StandardCharsets.UTF_8),
                parts[1].getBytes(StandardCharsets.UTF_8))) {
            return Optional.empty();
        }
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(encodedPayload), StandardCharsets.UTF_8);
            int firstColon = decoded.indexOf(':');
            int lastColon = decoded.lastIndexOf(':');
            if (firstColon <= 0 || lastColon <= firstColon) {
                return Optional.empty();
            }
            long userId = Long.parseLong(decoded.substring(0, firstColon));
            String username = decoded.substring(firstColon + 1, lastColon);
            long expEpochSec = Long.parseLong(decoded.substring(lastColon + 1));
            if (Instant.now().getEpochSecond() > expEpochSec) {
                return Optional.empty();
            }
            return Optional.of(new TokenClaims(userId, username, expEpochSec));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALG);
            mac.init(new SecretKeySpec(secretBytes, HMAC_ALG));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        } catch (Exception ex) {
            throw new IllegalStateException("Could not sign auth token", ex);
        }
    }

    public record TokenClaims(long userId, String username, long expiresAtEpochSec) {
    }
}
