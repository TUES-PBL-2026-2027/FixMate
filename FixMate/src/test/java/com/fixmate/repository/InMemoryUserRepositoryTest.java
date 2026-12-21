package com.fixmate.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fixmate.domain.User;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InMemoryUserRepositoryTest {

    private static final Instant FIXED_TIME = Instant.parse("2026-01-15T10:00:00Z");

    private InMemoryUserRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryUserRepository();
    }

    @Test
    void save_usersWithoutIds_assignsSequentialIds() {
        User first = repository.save(new User(null, "first@example.com", "first", "hash1", FIXED_TIME));
        User second = repository.save(new User(null, "second@example.com", "second", "hash2", FIXED_TIME));

        assertEquals(1L, first.getId());
        assertEquals(2L, second.getId());
        assertEquals(List.of(first, second), repository.findAll());
    }

    @Test
    void findByEmail_matchesCaseInsensitively() {
        User saved = repository.save(new User(null, "ivan@example.com", "ivan", "hash", FIXED_TIME));

        assertTrue(repository.findByEmail("IVAN@EXAMPLE.COM").isPresent());
        assertEquals(saved.getId(), repository.findByEmail("IVAN@EXAMPLE.COM").orElseThrow().getId());
        assertTrue(repository.existsByEmail("Ivan@Example.com"));
    }

    @Test
    void deleteById_existingUser_returnsTrueAndRemovesUser() {
        User saved = repository.save(new User(null, "ivan@example.com", "ivan", "hash", FIXED_TIME));

        assertTrue(repository.deleteById(saved.getId()));
        assertTrue(repository.findById(saved.getId()).isEmpty());
        assertFalse(repository.existsByEmail("ivan@example.com"));
    }

    @Test
    void deleteById_missingUser_returnsFalse() {
        assertFalse(repository.deleteById(999L));
        assertFalse(repository.deleteById(null));
    }
}
