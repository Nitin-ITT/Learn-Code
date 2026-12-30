package com.knowledgehub.repository.jdbc;

import com.knowledgehub.domain.Category;
import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.repository.CategoryRepository;
import com.knowledgehub.repository.TransactionManager;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC implementation of {@link CategoryRepository}.
 */
public class JdbcCategoryRepository implements CategoryRepository {

    private final TransactionManager txManager;

    public JdbcCategoryRepository(TransactionManager txManager) {
        this.txManager = txManager;
    }

    @Override
    public Category save(Category category) {
        String sql = "INSERT INTO categories (id, project_id, name) VALUES (?, ?, ?)";
        return JdbcHelper.execute(txManager, "Failed to save category", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(category.id()));
                ps.setString(2, JdbcHelper.toStr(category.projectId()));
                ps.setString(3, category.name());
                ps.executeUpdate();
                return category;
            }
        });
    }

    @Override
    public Optional<Category> findById(UUID projectId, UUID categoryId) {
        String sql = "SELECT id, project_id, name FROM categories WHERE project_id = ? AND id = ?";
        return JdbcHelper.execute(txManager, "Failed to find category", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                ps.setString(2, JdbcHelper.toStr(categoryId));
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public Optional<Category> findByName(UUID projectId, String name) {
        String sql = "SELECT id, project_id, name FROM categories WHERE project_id = ? AND LOWER(name) = LOWER(?)";
        return JdbcHelper.execute(txManager, "Failed to find category by name", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                ps.setString(2, name);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public PageResult<Category> findByProjectId(UUID projectId, PageRequest pageRequest) {
        String countSql = "SELECT COUNT(*) FROM categories WHERE project_id = ?";
        String dataSql = "SELECT id, project_id, name FROM categories WHERE project_id = ? "
                + "ORDER BY name ASC LIMIT ? OFFSET ?";
        return JdbcHelper.execute(txManager, "Failed to list categories", conn -> {
            long total;
            try (PreparedStatement countPs = conn.prepareStatement(countSql)) {
                countPs.setString(1, JdbcHelper.toStr(projectId));
                total = JdbcHelper.queryCount(countPs);
            }
            List<Category> items = new ArrayList<>();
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
    public void rename(UUID projectId, UUID categoryId, String newName) {
        String sql = "UPDATE categories SET name = ? WHERE project_id = ? AND id = ?";
        JdbcHelper.execute(txManager, "Failed to rename category", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, newName);
                ps.setString(2, JdbcHelper.toStr(projectId));
                ps.setString(3, JdbcHelper.toStr(categoryId));
                ps.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public void deleteById(UUID projectId, UUID categoryId) {
        String sql = "DELETE FROM categories WHERE project_id = ? AND id = ?";
        JdbcHelper.execute(txManager, "Failed to delete category", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                ps.setString(2, JdbcHelper.toStr(categoryId));
                ps.executeUpdate();
                return null;
            }
        });
    }

    private Category mapRow(ResultSet rs) throws SQLException {
        return new Category(
                JdbcHelper.toUuid(rs.getString("id")),
                JdbcHelper.toUuid(rs.getString("project_id")),
                rs.getString("name")
        );
    }
}
