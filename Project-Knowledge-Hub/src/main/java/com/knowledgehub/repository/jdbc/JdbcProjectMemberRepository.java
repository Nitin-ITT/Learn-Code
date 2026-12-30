package com.knowledgehub.repository.jdbc;

import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.Role;
import com.knowledgehub.repository.ProjectMemberRepository;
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
 * JDBC implementation of {@link ProjectMemberRepository}.
 */
public class JdbcProjectMemberRepository implements ProjectMemberRepository {

    private final TransactionManager txManager;

    public JdbcProjectMemberRepository(TransactionManager txManager) {
        this.txManager = txManager;
    }

    @Override
    public ProjectMember save(ProjectMember member) {
        String sql = "INSERT INTO project_members (project_id, user_id, role, added_by, created_at) "
                + "VALUES (?, ?, ?, ?, ?)";
        return JdbcHelper.execute(txManager, "Failed to add project member", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(member.projectId()));
                ps.setString(2, JdbcHelper.toStr(member.userId()));
                ps.setString(3, member.role().name());
                ps.setString(4, JdbcHelper.toStr(member.addedBy()));
                ps.setTimestamp(5, Timestamp.from(member.createdAt()));
                ps.executeUpdate();
                return member;
            }
        });
    }

    @Override
    public Optional<ProjectMember> findByProjectAndUser(UUID projectId, UUID userId) {
        String sql = "SELECT project_id, user_id, role, added_by, created_at "
                + "FROM project_members WHERE project_id = ? AND user_id = ?";
        return JdbcHelper.execute(txManager, "Failed to find project member", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                ps.setString(2, JdbcHelper.toStr(userId));
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public PageResult<ProjectMember> findByProjectId(UUID projectId, PageRequest pageRequest) {
        String countSql = "SELECT COUNT(*) FROM project_members WHERE project_id = ?";
        String dataSql = "SELECT project_id, user_id, role, added_by, created_at "
                + "FROM project_members WHERE project_id = ? ORDER BY created_at ASC LIMIT ? OFFSET ?";
        return JdbcHelper.execute(txManager, "Failed to list project members", conn -> {
            long total;
            try (PreparedStatement countPs = conn.prepareStatement(countSql)) {
                countPs.setString(1, JdbcHelper.toStr(projectId));
                total = JdbcHelper.queryCount(countPs);
            }
            List<ProjectMember> items = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(dataSql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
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
    public void updateRole(UUID projectId, UUID userId, Role role) {
        String sql = "UPDATE project_members SET role = ? WHERE project_id = ? AND user_id = ?";
        JdbcHelper.execute(txManager, "Failed to update member role", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, role.name());
                ps.setString(2, JdbcHelper.toStr(projectId));
                ps.setString(3, JdbcHelper.toStr(userId));
                ps.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public void delete(UUID projectId, UUID userId) {
        String sql = "DELETE FROM project_members WHERE project_id = ? AND user_id = ?";
        JdbcHelper.execute(txManager, "Failed to remove project member", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                ps.setString(2, JdbcHelper.toStr(userId));
                ps.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public long countAdmins(UUID projectId) {
        String sql = "SELECT COUNT(*) FROM project_members WHERE project_id = ? AND role = 'ADMIN'";
        return JdbcHelper.execute(txManager, "Failed to count project admins", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                return JdbcHelper.queryCount(ps);
            }
        });
    }

    private ProjectMember mapRow(ResultSet rs) throws SQLException {
        return new ProjectMember(
                JdbcHelper.toUuid(rs.getString("project_id")),
                JdbcHelper.toUuid(rs.getString("user_id")),
                Role.valueOf(rs.getString("role")),
                JdbcHelper.toUuid(rs.getString("added_by")),
                JdbcHelper.toInstant(rs.getTimestamp("created_at"))
        );
    }
}
