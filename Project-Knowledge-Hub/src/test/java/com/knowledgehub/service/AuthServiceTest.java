package com.knowledgehub.service;

import com.knowledgehub.domain.User;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.exception.AccessDeniedException;
import com.knowledgehub.exception.ValidationException;
import com.knowledgehub.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    private PasswordHasher passwordHasher;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordHasher = new PasswordHasher();
        authService = new AuthService(userRepository, passwordHasher, 8);
    }

    @Test
    void loginSucceedsWithValidCredentials() {
        UUID userId = UUID.randomUUID();
        User user = new User(userId, "Alice", "alice@test.com",
                passwordHasher.hash("Secret123"), true, null, Instant.now());
        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(user));

        UserContext ctx = authService.login("alice@test.com", "Secret123");

        assertEquals(userId, ctx.userId());
        assertEquals("Alice", ctx.name());
        assertTrue(ctx.mustChangePassword());
    }

    @Test
    void loginFailsWithWrongPassword() {
        User user = new User(UUID.randomUUID(), "Alice", "alice@test.com",
                passwordHasher.hash("Secret123"), false, null, Instant.now());
        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(user));

        assertThrows(AccessDeniedException.class, () -> authService.login("alice@test.com", "WrongPass1"));
    }

    @Test
    void loginFailsWhenFieldsBlank() {
        assertThrows(ValidationException.class, () -> authService.login(" ", "Secret123"));
        assertThrows(ValidationException.class, () -> authService.login("alice@test.com", ""));
    }

    @Test
    void changePasswordUpdatesHashAndClearsFlag() {
        UUID userId = UUID.randomUUID();
        User user = new User(userId, "Alice", "alice@test.com",
                passwordHasher.hash("Temp1234"), true, null, Instant.now());
        UserContext caller = new UserContext(userId, "Alice", "alice@test.com", true);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        UserContext updated = authService.changePassword(caller, "Temp1234", "NewPass99");

        assertFalse(updated.mustChangePassword());
        verify(userRepository).updatePassword(eq(userId), anyString(), eq(false));
    }

    @Test
    void changePasswordRejectsWeakOrSamePassword() {
        UUID userId = UUID.randomUUID();
        User user = new User(userId, "Alice", "alice@test.com",
                passwordHasher.hash("Temp1234"), true, null, Instant.now());
        UserContext caller = new UserContext(userId, "Alice", "alice@test.com", true);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        assertThrows(ValidationException.class, () -> authService.changePassword(caller, "Temp1234", "short1"));
        assertThrows(ValidationException.class, () -> authService.changePassword(caller, "Temp1234", "onlyletters"));
        assertThrows(ValidationException.class, () -> authService.changePassword(caller, "Temp1234", "Temp1234"));
    }
}
