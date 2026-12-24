package com.fixmate.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fixmate.domain.Role;
import com.fixmate.domain.User;
import com.fixmate.service.exception.InvalidTokenException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.ObjectMapper;

class JwtTokenProviderTest {

    private static final String TEST_SECRET = "super-secret-jwt-key-for-unit-tests-at-least-32-bytes";
    private static final String OTHER_SECRET = "another-secret-jwt-key-for-unit-tests-at-least-32-bytes";
    private static final long ONE_HOUR_SECONDS = 3600L;
    private static final Instant ISSUED_TIME = Instant.parse("2026-03-01T12:00:00Z");

    private ObjectMapper objectMapper;
    private JwtTokenProvider tokenProvider;
    private User sampleUser;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        Clock fixedClock = Clock.fixed(ISSUED_TIME, ZoneOffset.UTC);
        tokenProvider = new JwtTokenProvider(objectMapper, fixedClock, TEST_SECRET, ONE_HOUR_SECONDS);
        sampleUser = new User(7L, "ivan@example.com", "ivan", "hashed", Role.USER, ISSUED_TIME);
    }

    @Test
    void generateToken_validUser_producesThreePartJwtAndExtractsUserId() {
        IssuedToken issued = tokenProvider.generateToken(sampleUser);

        assertEquals(3, issued.token().split("\\.").length);
        assertEquals(ISSUED_TIME.plusSeconds(ONE_HOUR_SECONDS), issued.expiresAt());
        assertEquals(7L, tokenProvider.extractUserId(issued.token()));
    }

    @Test
    void extractUserId_expiredToken_throwsInvalidTokenException() {
        IssuedToken issued = tokenProvider.generateToken(sampleUser);

        Clock afterExpirationClock = Clock.fixed(ISSUED_TIME.plusSeconds(ONE_HOUR_SECONDS), ZoneOffset.UTC);
        JwtTokenProvider expiredVerifier = new JwtTokenProvider(
                objectMapper,
                afterExpirationClock,
                TEST_SECRET,
                ONE_HOUR_SECONDS
        );

        assertThrows(InvalidTokenException.class, () -> expiredVerifier.extractUserId(issued.token()));
    }

    @Test
    void extractUserId_tamperedPayload_throwsInvalidTokenException() {
        IssuedToken issued = tokenProvider.generateToken(sampleUser);
        String[] parts = issued.token().split("\\.");
        String forgedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"999\",\"exp\":9999999999}".getBytes(StandardCharsets.UTF_8));
        String forgedToken = parts[0] + "." + forgedPayload + "." + parts[2];

        assertThrows(InvalidTokenException.class, () -> tokenProvider.extractUserId(forgedToken));
    }

    @Test
    void extractUserId_signedWithDifferentSecret_throwsInvalidTokenException() {
        Clock fixedClock = Clock.fixed(ISSUED_TIME, ZoneOffset.UTC);
        JwtTokenProvider otherProvider = new JwtTokenProvider(objectMapper, fixedClock, OTHER_SECRET, ONE_HOUR_SECONDS);
        IssuedToken foreignToken = otherProvider.generateToken(sampleUser);

        assertThrows(InvalidTokenException.class, () -> tokenProvider.extractUserId(foreignToken.token()));
    }

    @Test
    void extractUserId_algNoneToken_throwsInvalidTokenException() {
        String algNoneHeader = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"none\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"7\",\"exp\":9999999999}".getBytes(StandardCharsets.UTF_8));
        String forgedToken = algNoneHeader + "." + payload + ".";

        assertThrows(InvalidTokenException.class, () -> tokenProvider.extractUserId(forgedToken));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "not-a-jwt", "only.two", "a.b.c.d", "!!!.@@@.###"})
    void extractUserId_blankOrMalformedToken_throwsInvalidTokenException(String badToken) {
        assertThrows(InvalidTokenException.class, () -> tokenProvider.extractUserId(badToken));
    }

    @Test
    void constructor_weakOrBlankSecret_throwsIllegalArgumentException() {
        Clock fixedClock = Clock.fixed(ISSUED_TIME, ZoneOffset.UTC);

        assertThrows(IllegalArgumentException.class,
                () -> new JwtTokenProvider(objectMapper, fixedClock, "too-short", ONE_HOUR_SECONDS));
        assertThrows(IllegalArgumentException.class,
                () -> new JwtTokenProvider(objectMapper, fixedClock, "   ", ONE_HOUR_SECONDS));
        assertThrows(IllegalArgumentException.class,
                () -> new JwtTokenProvider(objectMapper, fixedClock, TEST_SECRET, 0L));
    }
}
