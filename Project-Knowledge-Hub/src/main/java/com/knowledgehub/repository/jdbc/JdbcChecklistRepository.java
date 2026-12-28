package com.knowledgehub.repository.jdbc;

import com.knowledgehub.domain.ChecklistItem;
import com.knowledgehub.domain.UserProgress;
import com.knowledgehub.repository.ChecklistRepository;
import com.knowledgehub.repository.TransactionManager;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * JDBC implementation of {@link ChecklistRepository}.
 */
public class JdbcChecklistRepository implements ChecklistRepository {

    private final TransactionManager txManager;

    public JdbcChecklistRepository(TransactionManager txManager) {
        this.txManager = txManager;
    }

    @Override
    public ChecklistItem saveItem(ChecklistItem item) {
        String sql = "INSERT INTO checklist_items (id, project_id, position, title, resource_id) "
                + "VALUES (?, ?, ?, ?, ?)";
        return JdbcHelper.execute(txManager, "Failed to save checklist item", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(item.id()));
                ps.setString(2, JdbcHelper.toStr(item.projectId()));
                ps.setInt(3, item.position());
                ps.setString(4, item.title());
                ps.setString(5, JdbcHelper.toStr(item.resourceId()));
                ps.executeUpdate();
                return item;
            }
        });
    }

    @Override
    public Optional<ChecklistItem> findItemById(UUID projectId, UUID itemId) {
        String sql = "SELECT id, project_id, position, title, resource_id FROM checklist_items "
                + "WHERE project_id = ? AND id = ?";
        return JdbcHelper.execute(txManager, "Failed to find checklist item", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                ps.setString(2, JdbcHelper.toStr(itemId));
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public List<ChecklistItem> findItemsByProjectId(UUID projectId) {
        String sql = "SELECT id, project_id, position, title, resource_id FROM checklist_items "
                + "WHERE project_id = ? ORDER BY position ASC";
        return JdbcHelper.execute(txManager, "Failed to list checklist items", conn -> {
            List<ChecklistItem> items = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(mapRow(rs));
                    }
                }
            }
            return items;
        });
    }

    @Override
    public void updateItem(ChecklistItem item) {
        String sql = "UPDATE checklist_items SET position = ?, title = ?, resource_id = ? "
                + "WHERE project_id = ? AND id = ?";
        JdbcHelper.execute(txManager, "Failed to update checklist item", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, item.position());
                ps.setString(2, item.title());
                ps.setString(3, JdbcHelper.toStr(item.resourceId()));
                ps.setString(4, JdbcHelper.toStr(item.projectId()));
                ps.setString(5, JdbcHelper.toStr(item.id()));
                ps.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public void deleteItem(UUID projectId, UUID itemId) {
        String sql = "DELETE FROM checklist_items WHERE project_id = ? AND id = ?";
        JdbcHelper.execute(txManager, "Failed to delete checklist item", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                ps.setString(2, JdbcHelper.toStr(itemId));
                ps.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public void markComplete(UserProgress progress) {
        String sql = "INSERT IGNORE INTO user_progress (user_id, item_id, completed_at) VALUES (?, ?, ?)";
        JdbcHelper.execute(txManager, "Failed to mark checklist item complete", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(progress.userId()));
                ps.setString(2, JdbcHelper.toStr(progress.itemId()));
                ps.setTimestamp(3, Timestamp.from(progress.completedAt()));
                ps.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public void unmarkComplete(UUID itemId, UUID userId) {
        String sql = "DELETE FROM user_progress WHERE user_id = ? AND item_id = ?";
        JdbcHelper.execute(txManager, "Failed to unmark checklist item", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(userId));
                ps.setString(2, JdbcHelper.toStr(itemId));
                ps.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public Set<UUID> findCompletedItemIds(UUID projectId, UUID userId) {
        String sql = "SELECT up.item_id FROM user_progress up "
                + "INNER JOIN checklist_items ci ON ci.id = up.item_id "
                + "WHERE ci.project_id = ? AND up.user_id = ?";
        return JdbcHelper.execute(txManager, "Failed to load user checklist progress", conn -> {
            Set<UUID> completed = new HashSet<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                ps.setString(2, JdbcHelper.toStr(userId));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        completed.add(JdbcHelper.toUuid(rs.getString("item_id")));
                    }
                }
            }
            return completed;
        });
    }

    private ChecklistItem mapRow(ResultSet rs) throws SQLException {
        return new ChecklistItem(
                JdbcHelper.toUuid(rs.getString("id")),
                JdbcHelper.toUuid(rs.getString("project_id")),
                rs.getInt("position"),
                rs.getString("title"),
                JdbcHelper.toUuid(rs.getString("resource_id"))
        );
    }
}
