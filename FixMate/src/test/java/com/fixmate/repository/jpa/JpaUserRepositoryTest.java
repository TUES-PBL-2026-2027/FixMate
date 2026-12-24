package com.fixmate.repository.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fixmate.domain.Role;
import com.fixmate.domain.User;
import com.fixmate.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class JpaUserRepositoryTest {

    private static final Instant FIXED_TIME = Instant.parse("2026-03-01T12:30:00Z");

    private final UserRepository userRepository;

    @Autowired
    JpaUserRepositoryTest(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Test
    void save_newUser_persistsRoleAndGeneratesId() {
        User saved = userRepository.save(new User(null, "ivan@example.com", "ivan", "hashed", Role.ADMIN, FIXED_TIME));

        assertNotNull(saved.getId());
        assertEquals("ivan@example.com", saved.getEmail());
        assertEquals("ivan", saved.getUsername());
        assertEquals("hashed", saved.getPasswordHash());
        assertEquals(Role.ADMIN, saved.getRole());
        assertEquals(FIXED_TIME, saved.getCreatedAt());
        assertEquals(saved, userRepository.findById(saved.getId()).orElseThrow());
    }

    @Test
    void findByEmail_matchesCaseInsensitively() {
        User saved = userRepository.save(new User(null, "maria@example.com", "maria", "hashed", Role.USER, FIXED_TIME));

        assertTrue(userRepository.existsByEmail("MARIA@EXAMPLE.COM"));
        assertEquals(saved, userRepository.findByEmail("Maria@Example.com").orElseThrow());
    }

    @Test
    void findAll_returnsUsersOrderedById() {
        User first = userRepository.save(new User(null, "one@example.com", "one", "hash1", Role.USER, FIXED_TIME));
        User second = userRepository.save(new User(null, "two@example.com", "two", "hash2", Role.ADMIN, FIXED_TIME));

        assertEquals(List.of(first, second), userRepository.findAll());
    }

    @Test
    void deleteById_existingAndMissingUser_returnsExpectedResult() {
        User saved = userRepository.save(new User(null, "georgi@example.com", "georgi", "hashed", Role.USER, FIXED_TIME));

        assertTrue(userRepository.deleteById(saved.getId()));
        assertTrue(userRepository.findById(saved.getId()).isEmpty());
        assertFalse(userRepository.deleteById(saved.getId()));
        assertFalse(userRepository.deleteById(99999L));
    }

    @Test
    void save_duplicateEmail_throwsDataIntegrityViolationException() {
        userRepository.save(new User(null, "dup@example.com", "user1", "hash1", Role.USER, FIXED_TIME));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> userRepository.save(new User(null, "dup@example.com", "user2", "hash2", Role.USER, FIXED_TIME))
        );
    }
}
