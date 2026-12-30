package com.knowledgehub.repository;

import com.knowledgehub.domain.User;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence operations for {@link User} accounts.
 */
public interface UserRepository {

    User save(User user);

    Optional<User> findById(UUID id);

    Optional<User> findByEmail(String email);

    List<User> findAll();

    boolean existsAny();

    void updatePassword(UUID userId, String newPasswordHash, boolean mustChangePassword);

    void updateName(UUID userId, String name);
}
