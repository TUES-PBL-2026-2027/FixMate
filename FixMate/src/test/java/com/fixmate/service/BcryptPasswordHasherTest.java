package com.fixmate.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BcryptPasswordHasherTest {

    private BcryptPasswordHasher hasher;

    @BeforeEach
    void setUp() {
        hasher = new BcryptPasswordHasher();
    }

    @Test
    void hash_validPassword_producesVerifiableBcryptHashDifferentFromRawPassword() {
        String raw = "SecurePass123!";
        String hash = hasher.hash(raw);

        assertNotEquals(raw, hash);
        assertTrue(hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$"));
        assertTrue(hasher.matches(raw, hash));
    }

    @Test
    void hash_samePasswordTwice_producesDifferentSaltedHashes() {
        String firstHash = hasher.hash("SamePassword123");
        String secondHash = hasher.hash("SamePassword123");

        assertNotEquals(firstHash, secondHash);
        assertTrue(hasher.matches("SamePassword123", firstHash));
        assertTrue(hasher.matches("SamePassword123", secondHash));
    }

    @Test
    void hash_blankOrNullPassword_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> hasher.hash(null));
        assertThrows(IllegalArgumentException.class, () -> hasher.hash("   "));
    }

    @Test
    void matches_wrongBlankOrNullPassword_returnsFalse() {
        String hash = hasher.hash("CorrectPass123");

        assertFalse(hasher.matches("WrongPass123", hash));
        assertFalse(hasher.matches("   ", hash));
        assertFalse(hasher.matches(null, hash));
        assertFalse(hasher.matches("CorrectPass123", null));
    }
}
