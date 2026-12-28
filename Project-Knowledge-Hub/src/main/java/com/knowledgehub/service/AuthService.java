package com.knowledgehub.service;

import com.knowledgehub.domain.User;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.exception.AccessDeniedException;
import com.knowledgehub.exception.ValidationException;
import com.knowledgehub.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * Handles user login and password changes.
 */
public class AuthService {

    private static final Logger LOG = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final int minPasswordLength;

    public AuthService(UserRepository userRepository, PasswordHasher passwordHasher, int minPasswordLength) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.minPasswordLength = minPasswordLength;
    }

    /**
     * Authenticates a user by email and password.
     *
     * @param email       user email
     * @param rawPassword plain-text password
     * @return authenticated caller context
     */
    public UserContext login(String email, String rawPassword) {
        if (email == null || email.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            throw new ValidationException("Email and password are required.");
        }
        User user = userRepository.findByEmail(email.trim())
                .orElseThrow(() -> {
                    LOG.warn("Failed login attempt for email={}", email.trim());
                    return new AccessDeniedException("Invalid email or password.");
                });

        if (!passwordHasher.matches(rawPassword, user.passwordHash())) {
            LOG.warn("Failed login attempt (bad password) for userId={}", user.id());
            throw new AccessDeniedException("Invalid email or password.");
        }

        LOG.info("User logged in: userId={}", user.id());
        return new UserContext(user.id(), user.name(), user.email(), user.mustChangePassword());
    }

    /**
     * Changes the logged-in user's password after verifying the current password and policy rules.
     *
     * @param caller          authenticated user
     * @param currentPassword current plain-text password
     * @param newPassword     new plain-text password
     * @return updated user context with {@code mustChangePassword = false}
     */
    public UserContext changePassword(UserContext caller, String currentPassword, String newPassword) {
        if (caller == null) {
            throw new AccessDeniedException("Authentication is required.");
        }
        User user = userRepository.findById(caller.userId())
                .orElseThrow(() -> new AccessDeniedException("User account not found."));

        if (!passwordHasher.matches(currentPassword, user.passwordHash())) {
            throw new ValidationException("Current password is incorrect.");
        }
        validateNewPassword(currentPassword, newPassword);

        String newHash = passwordHasher.hash(newPassword);
        userRepository.updatePassword(user.id(), newHash, false);
        LOG.info("Password changed for userId={}", user.id());
        return new UserContext(user.id(), user.name(), user.email(), false);
    }

    /**
     * Validates password length and character diversity (letters + digits) and ensures it differs from current.
     *
     * @param currentPassword optional current password to compare against (nullable for initial passwords)
     * @param newPassword     candidate password
     */
    public void validateNewPassword(String currentPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < minPasswordLength) {
            throw new ValidationException(
                    "Password must be at least " + minPasswordLength + " characters long.");
        }
        boolean hasLetter = newPassword.chars().anyMatch(Character::isLetter);
        boolean hasDigit = newPassword.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new ValidationException("Password must include both letters and numbers.");
        }
        if (currentPassword != null && Objects.equals(currentPassword, newPassword)) {
            throw new ValidationException("New password must be different from the current password.");
        }
    }
}
