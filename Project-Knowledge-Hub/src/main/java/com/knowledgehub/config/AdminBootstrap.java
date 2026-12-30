package com.knowledgehub.config;

import com.knowledgehub.domain.User;
import com.knowledgehub.repository.UserRepository;
import com.knowledgehub.service.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.UUID;

/**
 * Seeds the initial Administrator account on first startup when no users exist yet.
 */
public class AdminBootstrap {

    private static final Logger LOG = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final AppConfig config;

    public AdminBootstrap(UserRepository userRepository, PasswordHasher passwordHasher, AppConfig config) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.config = config;
    }

    /**
     * Creates the initial Administrator account if the {@code users} table is empty.
     */
    public void ensureInitialAdminExists() {
        if (userRepository.existsAny()) {
            return;
        }
        User admin = new User(
                UUID.randomUUID(),
                config.getBootstrapAdminName(),
                config.getBootstrapAdminEmail().toLowerCase(),
                passwordHasher.hash(config.getBootstrapAdminPassword()),
                true,
                null,
                Instant.now()
        );
        userRepository.save(admin);
        LOG.info("Bootstrapped initial Administrator account with email={}", admin.email());
    }
}
