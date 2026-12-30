package com.knowledgehub.repository.jdbc;

import com.knowledgehub.domain.User;
import com.knowledgehub.repository.TransactionManager;
import com.knowledgehub.repository.UserRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC implementation of {@link UserRepository}.
 */
public class JdbcUserRepository implements UserRepository {

    private final TransactionManager txManager;

    public JdbcUserRepository(TransactionManager txManager) {
        this.txManager = txManager;
    }

    @Override
    public User save(User user) {
        String sql = "INSERT INTO users (id, name, email, password_hash, must_change_password, created_by, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        return JdbcHelper.execute(txManager, "Failed to save user", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(user.id()));
                ps.setString(2, user.name());
                ps.setString(3, user.email());
                ps.setString(4, user.passwordHash());
                ps.setBoolean(5, user.mustChangePassword());
                ps.setString(6, JdbcHelper.toStr(user.createdBy()));
                ps.setTimestamp(7, Timestamp.from(user.createdAt()));
                ps.executeUpdate();
                return user;
            }
        });
    }

    @Override
    public Optional<User> findById(UUID id) {
        String sql = "SELECT id, name, email, password_hash, must_change_password, created_by, created_at "
                + "FROM users WHERE id = ?";
        return JdbcHelper.execute(txManager, "Failed to find user by id", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(id));
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public Optional<User> findByEmail(String email) {
        String sql = "SELECT id, name, email, password_hash, must_change_password, created_by, created_at "
                + "FROM users WHERE LOWER(email) = LOWER(?)";
        return JdbcHelper.execute(txManager, "Failed to find user by email", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, email);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public List<User> findAll() {
        String sql = "SELECT id, name, email, password_hash, must_change_password, created_by, created_at "
                + "FROM users ORDER BY name ASC";
        return JdbcHelper.execute(txManager, "Failed to list users", conn -> {
            List<User> users = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(mapRow(rs));
                }
            }
            return users;
        });
    }

    @Override
    public boolean existsAny() {
        String sql = "SELECT 1 FROM users LIMIT 1";
        return JdbcHelper.execute(txManager, "Failed to check users existence", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        });
    }

    @Override
    public void updatePassword(UUID userId, String newPasswordHash, boolean mustChangePassword) {
        String sql = "UPDATE users SET password_hash = ?, must_change_password = ? WHERE id = ?";
        JdbcHelper.execute(txManager, "Failed to update user password", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, newPasswordHash);
                ps.setBoolean(2, mustChangePassword);
                ps.setString(3, JdbcHelper.toStr(userId));
                ps.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public void updateName(UUID userId, String name) {
        String sql = "UPDATE users SET name = ? WHERE id = ?";
        JdbcHelper.execute(txManager, "Failed to update user name", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, name);
                ps.setString(2, JdbcHelper.toStr(userId));
                ps.executeUpdate();
                return null;
            }
        });
    }

    private User mapRow(ResultSet rs) throws SQLException {
        return new User(
                JdbcHelper.toUuid(rs.getString("id")),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getBoolean("must_change_password"),
                JdbcHelper.toUuid(rs.getString("created_by")),
                JdbcHelper.toInstant(rs.getTimestamp("created_at"))
        );
    }
}
