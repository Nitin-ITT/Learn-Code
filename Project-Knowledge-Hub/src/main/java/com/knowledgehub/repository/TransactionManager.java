package com.knowledgehub.repository;

import com.knowledgehub.exception.KnowledgeHubException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;

/**
 * Manages JDBC connections and multi-step database transactions.
 * Repositories obtain connections via {@link #getConnection()} and release them via {@link #releaseConnection}.
 */
public class TransactionManager {

    private final DataSource dataSource;
    private final ThreadLocal<Connection> txConnection = new ThreadLocal<>();

    public TransactionManager(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Executes work inside a single database transaction, committing on success or rolling back on failure.
     *
     * @param work action to execute
     * @param <T>  return type
     * @return result of work
     */
    public <T> T inTransaction(Supplier<T> work) {
        if (txConnection.get() != null) {
            return work.get();
        }
        try (Connection conn = dataSource.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            txConnection.set(conn);
            try {
                T result = work.get();
                conn.commit();
                return result;
            } catch (RuntimeException ex) {
                rollbackQuietly(conn, ex);
                throw ex;
            } finally {
                txConnection.remove();
                restoreAutoCommitQuietly(conn, previousAutoCommit);
            }
        } catch (SQLException ex) {
            throw new KnowledgeHubException("Database transaction error", ex);
        }
    }

    /**
     * Executes a void action inside a single database transaction.
     *
     * @param work action to execute
     */
    public void inTransactionVoid(Runnable work) {
        inTransaction(() -> {
            work.run();
            return null;
        });
    }

    /**
     * Returns the active transaction connection if one exists, otherwise opens a new connection.
     *
     * @return JDBC connection
     * @throws SQLException if a connection cannot be obtained
     */
    public Connection getConnection() throws SQLException {
        Connection active = txConnection.get();
        return active != null ? active : dataSource.getConnection();
    }

    /**
     * Closes the connection only if it is not bound to an active transaction.
     *
     * @param conn connection to release
     */
    public void releaseConnection(Connection conn) {
        if (conn != null && conn != txConnection.get()) {
            try {
                conn.close();
            } catch (SQLException ex) {
                throw new KnowledgeHubException("Failed to close JDBC connection", ex);
            }
        }
    }

    private void rollbackQuietly(Connection conn, RuntimeException original) {
        try {
            conn.rollback();
        } catch (SQLException rollbackEx) {
            original.addSuppressed(rollbackEx);
        }
    }

    private void restoreAutoCommitQuietly(Connection conn, boolean autoCommit) {
        try {
            conn.setAutoCommit(autoCommit);
        } catch (SQLException ignored) {
            // Connection is being closed immediately after try-with-resources
        }
    }
}
