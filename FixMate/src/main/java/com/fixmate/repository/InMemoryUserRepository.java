package com.fixmate.repository;

import com.fixmate.domain.User;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryUserRepository implements UserRepository {

    private final Map<Long, User> usersById = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(0L);

    @Override
    public User save(User user) {
        Objects.requireNonNull(user, "user must not be null");
        Long id = user.getId() != null ? user.getId() : idSequence.incrementAndGet();
        User persisted = user.getId() != null ? user : user.withId(id);
        usersById.put(id, persisted);
        return persisted;
    }

    @Override
    public Optional<User> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(usersById.get(id));
    }

    @Override
    public Optional<User> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return usersById.values().stream()
                .filter(user -> user.getEmail().equalsIgnoreCase(email))
                .findFirst();
    }

    @Override
    public List<User> findAll() {
        return usersById.values().stream()
                .sorted(Comparator.comparing(User::getId))
                .toList();
    }

    @Override
    public boolean existsByEmail(String email) {
        return findByEmail(email).isPresent();
    }

    @Override
    public boolean deleteById(Long id) {
        if (id == null) {
            return false;
        }
        return usersById.remove(id) != null;
    }
}
