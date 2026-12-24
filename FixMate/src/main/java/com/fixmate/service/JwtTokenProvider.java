package com.fixmate.service;

import com.fixmate.domain.User;
import com.fixmate.service.exception.InvalidTokenException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class JwtTokenProvider implements TokenProvider {

    public static final int MIN_SECRET_BYTES = 32;

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String JWT_ALGORITHM = "HS256";
    private static final String JWT_TYPE = "JWT";
    private static final int EXPECTED_JWT_PARTS = 3;

    private static final Base64.Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder BASE64_URL_DECODER = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final byte[] secretBytes;
    private final long expirationSeconds;

    public JwtTokenProvider(
            ObjectMapper objectMapper,
            Clock clock,
            @Value("${fixmate.jwt.secret}") String secret,
            @Value("${fixmate.jwt.expiration-seconds:3600}") long expirationSeconds
    ) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");

        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("JWT secret must not be blank");
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException("JWT secret must be at least " + MIN_SECRET_BYTES + " bytes");
        }
        if (expirationSeconds <= 0) {
            throw new IllegalArgumentException("JWT expirationSeconds must be positive");
        }

        this.secretBytes = keyBytes;
        this.expirationSeconds = expirationSeconds;
    }

    @Override
    public IssuedToken generateToken(User user) {
        Objects.requireNonNull(user, "user must not be null");
        if (user.getId() == null) {
            throw new IllegalArgumentException("Cannot issue a token for a user without an id");
        }

        Instant issuedAt = Instant.now(clock);
        Instant expiresAt = issuedAt.plusSeconds(expirationSeconds);

        Map<String, Object> header = Map.of("alg", JWT_ALGORITHM, "typ", JWT_TYPE);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", String.valueOf(user.getId()));
        payload.put("email", user.getEmail());
        payload.put("role", user.getRole().name());
        payload.put("iat", issuedAt.getEpochSecond());
        payload.put("exp", expiresAt.getEpochSecond());

        String encodedHeader = encodeJson(header);
        String encodedPayload = encodeJson(payload);
        String signingInput = encodedHeader + "." + encodedPayload;
        String encodedSignature = BASE64_URL_ENCODER.encodeToString(sign(signingInput));

        return new IssuedToken(signingInput + "." + encodedSignature, expiresAt);
    }

    @Override
    public Long extractUserId(String token) {
        if (token == null || token.isBlank()) {
            throw new InvalidTokenException("Authentication token is missing");
        }

        String[] parts = token.split("\\.", -1);
        if (parts.length != EXPECTED_JWT_PARTS) {
            throw new InvalidTokenException("Authentication token is malformed");
        }

        JsonNode header = decodeJson(parts[0]);
        if (!JWT_ALGORITHM.equals(header.path("alg").asString())) {
            throw new InvalidTokenException("Unsupported token algorithm");
        }

        verifySignature(parts[0] + "." + parts[1], parts[2]);

        JsonNode payload = decodeJson(parts[1]);
        verifyNotExpired(payload);
        return parseSubjectUserId(payload);
    }

    private String encodeJson(Map<String, Object> value) {
        byte[] jsonBytes = objectMapper.writeValueAsBytes(value);
        return BASE64_URL_ENCODER.encodeToString(jsonBytes);
    }

    private JsonNode decodeJson(String base64UrlSegment) {
        try {
            byte[] decoded = BASE64_URL_DECODER.decode(base64UrlSegment);
            return objectMapper.readTree(decoded);
        } catch (IllegalArgumentException | JacksonException ex) {
            throw new InvalidTokenException("Authentication token is malformed");
        }
    }

    private void verifySignature(String signingInput, String encodedSignature) {
        byte[] providedSignature;
        try {
            providedSignature = BASE64_URL_DECODER.decode(encodedSignature);
        } catch (IllegalArgumentException ex) {
            throw new InvalidTokenException("Authentication token signature is invalid");
        }

        byte[] expectedSignature = sign(signingInput);
        // Constant-time comparison prevents timing attacks against HMAC signatures.
        if (!MessageDigest.isEqual(expectedSignature, providedSignature)) {
            throw new InvalidTokenException("Authentication token signature is invalid");
        }
    }

    private void verifyNotExpired(JsonNode payload) {
        JsonNode expNode = payload.get("exp");
        if (expNode == null || !expNode.isIntegralNumber()) {
            throw new InvalidTokenException("Authentication token is missing expiration");
        }
        long expirationEpochSecond = expNode.asLong();
        if (Instant.now(clock).getEpochSecond() >= expirationEpochSecond) {
            throw new InvalidTokenException("Authentication token has expired");
        }
    }

    private Long parseSubjectUserId(JsonNode payload) {
        JsonNode subNode = payload.get("sub");
        if (subNode == null || subNode.asString().isBlank()) {
            throw new InvalidTokenException("Authentication token is missing subject");
        }
        try {
            long userId = Long.parseLong(subNode.asString());
            if (userId <= 0) {
                throw new InvalidTokenException("Authentication token subject is invalid");
            }
            return userId;
        } catch (NumberFormatException ex) {
            throw new InvalidTokenException("Authentication token subject is invalid");
        }
    }

    private byte[] sign(String signingInput) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secretBytes, HMAC_ALGORITHM));
            return mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to sign JWT token", ex);
        }
    }
}
