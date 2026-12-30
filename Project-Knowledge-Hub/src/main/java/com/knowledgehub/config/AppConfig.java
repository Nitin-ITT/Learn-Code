package com.knowledgehub.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Loads application configuration from {@code application.properties} with environment variable overrides.
 */
public final class AppConfig {

    private static final String DEFAULT_PROPERTIES_FILE = "application.properties";

    private final Properties properties;

    private AppConfig(Properties properties) {
        this.properties = properties;
    }

    /**
     * Loads configuration from the classpath {@code application.properties}.
     *
     * @return loaded configuration instance
     */
    public static AppConfig load() {
        Properties props = new Properties();
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(DEFAULT_PROPERTIES_FILE)) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load " + DEFAULT_PROPERTIES_FILE, ex);
        }
        return new AppConfig(props);
    }

    public String getDbUrl() {
        return getString("DB_URL", "db.url");
    }

    public String getDbUser() {
        return getString("DB_USER", "db.user");
    }

    public String getDbPassword() {
        return getString("DB_PASSWORD", "db.password");
    }

    public int getDbPoolMaxSize() {
        return getInt("DB_POOL_MAX_SIZE", "db.pool.maxSize", 10);
    }

    public int getDbPoolMinIdle() {
        return getInt("DB_POOL_MIN_IDLE", "db.pool.minIdle", 2);
    }

    public int getDefaultReviewIntervalDays() {
        return getInt("APP_REVIEW_INTERVAL_DAYS", "app.reviewIntervalDays", 90);
    }

    public int getMinPasswordLength() {
        return getInt("APP_MIN_PASSWORD_LENGTH", "app.minPasswordLength", 8);
    }

    public int getDefaultPageSize() {
        return getInt("APP_DEFAULT_PAGE_SIZE", "app.defaultPageSize", 10);
    }

    public String getBootstrapAdminName() {
        return getString("ADMIN_NAME", "admin.bootstrap.name");
    }

    public String getBootstrapAdminEmail() {
        return getString("ADMIN_EMAIL", "admin.bootstrap.email");
    }

    public String getBootstrapAdminPassword() {
        return getString("ADMIN_INITIAL_PASSWORD", "admin.bootstrap.password");
    }

    public String getJwtSecret() {
        return getString("JWT_SECRET", "jwt.secret");
    }

    public long getJwtExpirationMinutes() {
        return getInt("JWT_EXPIRATION_MINUTES", "jwt.expirationMinutes", 120);
    }

    public String getApiBaseUrl() {
        return getString("API_BASE_URL", "api.baseUrl");
    }

    private String getString(String envKey, String propKey) {
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        String propVal = properties.getProperty(propKey);
        if (propVal == null || propVal.isBlank()) {
            throw new IllegalStateException("Missing required configuration: " + propKey + " / " + envKey);
        }
        return propVal.trim();
    }

    private int getInt(String envKey, String propKey, int defaultValue) {
        String envVal = System.getenv(envKey);
        String raw = (envVal != null && !envVal.isBlank()) ? envVal : properties.getProperty(propKey);
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        return Integer.parseInt(raw.trim());
    }
}
