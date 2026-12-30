package com.knowledgehub.repository.jdbc;

import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.Project;
import com.knowledgehub.repository.ProjectRepository;
import com.knowledgehub.repository.TransactionManager;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC implementation of {@link ProjectRepository}.
 */
public class JdbcProjectRepository implements ProjectRepository {

    private final TransactionManager txManager;

    public JdbcProjectRepository(TransactionManager txManager) {
        this.txManager = txManager;
    }

    @Override
    public Project save(Project project) {
        String sql = "INSERT INTO projects (id, name, description, review_interval_days, created_at) "
                + "VALUES (?, ?, ?, ?, ?)";
        return JdbcHelper.execute(txManager, "Failed to save project", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(project.id()));
                ps.setString(2, project.name());
                ps.setString(3, project.description());
                ps.setInt(4, project.reviewIntervalDays());
                ps.setTimestamp(5, Timestamp.from(project.createdAt()));
                ps.executeUpdate();
                return project;
            }
        });
    }

    @Override
    public Optional<Project> findById(UUID id) {
        String sql = "SELECT id, name, description, review_interval_days, created_at FROM projects WHERE id = ?";
        return JdbcHelper.execute(txManager, "Failed to find project", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(id));
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public PageResult<Project> findByMemberUserId(UUID userId, PageRequest pageRequest) {
        String countSql = "SELECT COUNT(*) FROM projects p "
                + "INNER JOIN project_members pm ON pm.project_id = p.id WHERE pm.user_id = ?";
        String dataSql = "SELECT p.id, p.name, p.description, p.review_interval_days, p.created_at "
                + "FROM projects p INNER JOIN project_members pm ON pm.project_id = p.id "
                + "WHERE pm.user_id = ? ORDER BY p.created_at DESC LIMIT ? OFFSET ?";

        return JdbcHelper.execute(txManager, "Failed to list user projects", conn -> {
            long total;
            try (PreparedStatement countPs = conn.prepareStatement(countSql)) {
                countPs.setString(1, JdbcHelper.toStr(userId));
                total = JdbcHelper.queryCount(countPs);
            }
            List<Project> items = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(dataSql)) {
                ps.setString(1, JdbcHelper.toStr(userId));
                ps.setInt(2, pageRequest.size());
                ps.setInt(3, pageRequest.offset());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(mapRow(rs));
                    }
                }
            }
            return new PageResult<>(items, pageRequest.page(), pageRequest.size(), total);
        });
    }

    @Override
    public void update(Project project) {
        String sql = "UPDATE projects SET name = ?, description = ?, review_interval_days = ? WHERE id = ?";
        JdbcHelper.execute(txManager, "Failed to update project", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, project.name());
                ps.setString(2, project.description());
                ps.setInt(3, project.reviewIntervalDays());
                ps.setString(4, JdbcHelper.toStr(project.id()));
                ps.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public void deleteById(UUID projectId) {
        String sql = "DELETE FROM projects WHERE id = ?";
        JdbcHelper.execute(txManager, "Failed to delete project", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                ps.executeUpdate();
                return null;
            }
        });
    }

    private Project mapRow(ResultSet rs) throws SQLException {
        return new Project(
                JdbcHelper.toUuid(rs.getString("id")),
                rs.getString("name"),
                rs.getString("description"),
                rs.getInt("review_interval_days"),
                JdbcHelper.toInstant(rs.getTimestamp("created_at"))
        );
    }
}
