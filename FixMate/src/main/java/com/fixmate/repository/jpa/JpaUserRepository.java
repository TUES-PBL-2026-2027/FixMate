package com.fixmate.repository.jpa;

import com.fixmate.domain.User;
import com.fixmate.repository.UserRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaUserRepository implements UserRepository {

    private final SpringDataUserRepository springDataUserRepository;

    public JpaUserRepository(SpringDataUserRepository springDataUserRepository) {
        this.springDataUserRepository = Objects.requireNonNull(
                springDataUserRepository,
                "springDataUserRepository must not be null"
        );
    }

    @Override
    @Transactional
    public User save(User user) {
        Objects.requireNonNull(user, "user must not be null");
        UserEntity saved = springDataUserRepository.saveAndFlush(UserEntity.fromDomain(user));
        return saved.toDomain();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return springDataUserRepository.findById(id).map(UserEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return springDataUserRepository.findByEmailIgnoreCase(email).map(UserEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> findAll() {
        return springDataUserRepository.findAllByOrderByIdAsc().stream()
                .map(UserEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        if (email == null) {
            return false;
        }
        return springDataUserRepository.existsByEmailIgnoreCase(email);
    }

    @Override
    @Transactional
    public boolean deleteById(Long id) {
        if (id == null || !springDataUserRepository.existsById(id)) {
            return false;
        }
        springDataUserRepository.deleteById(id);
        return true;
    }
}
