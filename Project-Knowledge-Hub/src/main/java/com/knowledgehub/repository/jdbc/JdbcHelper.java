package com.knowledgehub.repository.jdbc;

import com.knowledgehub.exception.KnowledgeHubException;
import com.knowledgehub.repository.TransactionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

/**
 * Shared JDBC utilities for repository implementations.
 */
public final class JdbcHelper {

    private JdbcHelper() {
    }

    @FunctionalInterface
    public interface SqlFunction<T> {
        T apply(Connection conn) throws SQLException;
    }

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    public static <T> T execute(TransactionManager txManager, String errorContext, SqlFunction<T> action) {
        Connection conn = null;
        try {
            conn = txManager.getConnection();
            return action.apply(conn);
        } catch (SQLException ex) {
            throw new KnowledgeHubException(errorContext, ex);
        } finally {
            txManager.releaseConnection(conn);
        }
    }

    public static UUID toUuid(String raw) {
        return raw == null ? null : UUID.fromString(raw);
    }

    public static String toStr(UUID uuid) {
        return uuid == null ? null : uuid.toString();
    }

    public static Instant toInstant(Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }

    public static long queryCount(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }
}
