package com.knowledgehub.repository.jdbc;

import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.Resource;
import com.knowledgehub.domain.ResourceType;
import com.knowledgehub.repository.ResourceRepository;
import com.knowledgehub.repository.TransactionManager;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC implementation of {@link ResourceRepository}.
 */
public class JdbcResourceRepository implements ResourceRepository {

    private static final String BASE_COLUMNS =
            "id, project_id, category_id, owner_id, title, description, type, link, "
            + "last_reviewed, created_at, updated_at";

    private final TransactionManager txManager;

    public JdbcResourceRepository(TransactionManager txManager) {
        this.txManager = txManager;
    }

    @Override
    public Resource save(Resource resource) {
        String sql = "INSERT INTO resources (" + BASE_COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        return JdbcHelper.execute(txManager, "Failed to save resource", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(resource.id()));
                ps.setString(2, JdbcHelper.toStr(resource.projectId()));
                ps.setString(3, JdbcHelper.toStr(resource.categoryId()));
                ps.setString(4, JdbcHelper.toStr(resource.ownerId()));
                ps.setString(5, resource.title());
                ps.setString(6, resource.description());
                ps.setString(7, resource.type().name());
                ps.setString(8, resource.link());
                ps.setDate(9, Date.valueOf(resource.lastReviewed()));
                ps.setTimestamp(10, Timestamp.from(resource.createdAt()));
                ps.setTimestamp(11, Timestamp.from(resource.updatedAt()));
                ps.executeUpdate();
                return resource;
            }
        });
    }

    @Override
    public Optional<Resource> findById(UUID projectId, UUID resourceId) {
        String sql = "SELECT " + BASE_COLUMNS + " FROM resources WHERE project_id = ? AND id = ?";
        return JdbcHelper.execute(txManager, "Failed to find resource", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                ps.setString(2, JdbcHelper.toStr(resourceId));
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public PageResult<Resource> search(
            UUID projectId,
            String keyword,
            UUID categoryId,
            ResourceType type,
            PageRequest pageRequest) {
        StringBuilder where = new StringBuilder(" WHERE project_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(JdbcHelper.toStr(projectId));

        if (categoryId != null) {
            where.append(" AND category_id = ?");
            params.add(JdbcHelper.toStr(categoryId));
        }
        if (type != null) {
            where.append(" AND type = ?");
            params.add(type.name());
        }

        String trimmedKeyword = keyword == null ? "" : keyword.trim();
        if (!trimmedKeyword.isEmpty()) {
            where.append(" AND (LOWER(title) LIKE LOWER(?) OR LOWER(description) LIKE LOWER(?))");
            String pattern = "%" + trimmedKeyword + "%";
            params.add(pattern);
            params.add(pattern);
        }

        String countSql = "SELECT COUNT(*) FROM resources" + where;
        String dataSql = "SELECT " + BASE_COLUMNS + " FROM resources" + where
                + " ORDER BY updated_at DESC LIMIT ? OFFSET ?";

        return executePagedQuery(countSql, dataSql, params, pageRequest, "Failed to search resources");
    }

    @Override
    public PageResult<Resource> findByOwner(UUID projectId, UUID ownerId, PageRequest pageRequest) {
        String countSql = "SELECT COUNT(*) FROM resources WHERE project_id = ? AND owner_id = ?";
        String dataSql = "SELECT " + BASE_COLUMNS + " FROM resources WHERE project_id = ? AND owner_id = ? "
                + "ORDER BY updated_at DESC LIMIT ? OFFSET ?";
        List<Object> params = List.of(JdbcHelper.toStr(projectId), JdbcHelper.toStr(ownerId));
        return executePagedQuery(countSql, dataSql, params, pageRequest, "Failed to find owner resources");
    }

    @Override
    public PageResult<Resource> findDueForReview(
            UUID projectId,
            LocalDate cutoffDate,
            UUID ownerIdOrNull,
            PageRequest pageRequest) {
        StringBuilder where = new StringBuilder(" WHERE project_id = ? AND last_reviewed < ?");
        List<Object> params = new ArrayList<>();
        params.add(JdbcHelper.toStr(projectId));
        params.add(Date.valueOf(cutoffDate));

        if (ownerIdOrNull != null) {
            where.append(" AND owner_id = ?");
            params.add(JdbcHelper.toStr(ownerIdOrNull));
        }

        String countSql = "SELECT COUNT(*) FROM resources" + where;
        String dataSql = "SELECT " + BASE_COLUMNS + " FROM resources" + where
                + " ORDER BY last_reviewed ASC LIMIT ? OFFSET ?";
        return executePagedQuery(countSql, dataSql, params, pageRequest, "Failed to find resources due for review");
    }

    @Override
    public PageResult<Resource> findWithoutOwner(UUID projectId, PageRequest pageRequest) {
        String countSql = "SELECT COUNT(*) FROM resources WHERE project_id = ? AND owner_id IS NULL";
        String dataSql = "SELECT " + BASE_COLUMNS + " FROM resources WHERE project_id = ? AND owner_id IS NULL "
                + "ORDER BY created_at DESC LIMIT ? OFFSET ?";
        List<Object> params = List.of(JdbcHelper.toStr(projectId));
        return executePagedQuery(countSql, dataSql, params, pageRequest, "Failed to find unowned resources");
    }

    @Override
    public void update(Resource resource) {
        String sql = "UPDATE resources SET category_id = ?, title = ?, description = ?, type = ?, "
                + "link = ?, last_reviewed = ?, updated_at = ? WHERE project_id = ? AND id = ?";
        JdbcHelper.execute(txManager, "Failed to update resource", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(resource.categoryId()));
                ps.setString(2, resource.title());
                ps.setString(3, resource.description());
                ps.setString(4, resource.type().name());
                ps.setString(5, resource.link());
                ps.setDate(6, Date.valueOf(resource.lastReviewed()));
                ps.setTimestamp(7, Timestamp.from(resource.updatedAt()));
                ps.setString(8, JdbcHelper.toStr(resource.projectId()));
                ps.setString(9, JdbcHelper.toStr(resource.id()));
                ps.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public void updateOwner(UUID projectId, UUID resourceId, UUID newOwnerId) {
        String sql = "UPDATE resources SET owner_id = ?, updated_at = CURRENT_TIMESTAMP "
                + "WHERE project_id = ? AND id = ?";
        JdbcHelper.execute(txManager, "Failed to update resource owner", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(newOwnerId));
                ps.setString(2, JdbcHelper.toStr(projectId));
                ps.setString(3, JdbcHelper.toStr(resourceId));
                ps.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public void updateLastReviewed(UUID projectId, UUID resourceId, LocalDate reviewedDate) {
        String sql = "UPDATE resources SET last_reviewed = ?, updated_at = CURRENT_TIMESTAMP "
                + "WHERE project_id = ? AND id = ?";
        JdbcHelper.execute(txManager, "Failed to update resource review date", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(reviewedDate));
                ps.setString(2, JdbcHelper.toStr(projectId));
                ps.setString(3, JdbcHelper.toStr(resourceId));
                ps.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public void reassignCategory(UUID projectId, UUID sourceCategoryId, UUID targetCategoryId) {
        String sql = "UPDATE resources SET category_id = ?, updated_at = CURRENT_TIMESTAMP "
                + "WHERE project_id = ? AND category_id = ?";
        JdbcHelper.execute(txManager, "Failed to reassign resource category", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(targetCategoryId));
                ps.setString(2, JdbcHelper.toStr(projectId));
                ps.setString(3, JdbcHelper.toStr(sourceCategoryId));
                ps.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public long countByCategory(UUID projectId, UUID categoryId) {
        String sql = "SELECT COUNT(*) FROM resources WHERE project_id = ? AND category_id = ?";
        return JdbcHelper.execute(txManager, "Failed to count category resources", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                ps.setString(2, JdbcHelper.toStr(categoryId));
                return JdbcHelper.queryCount(ps);
            }
        });
    }

    @Override
    public void deleteById(UUID projectId, UUID resourceId) {
        String sql = "DELETE FROM resources WHERE project_id = ? AND id = ?";
        JdbcHelper.execute(txManager, "Failed to delete resource", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                ps.setString(2, JdbcHelper.toStr(resourceId));
                ps.executeUpdate();
                return null;
            }
        });
    }

    private PageResult<Resource> executePagedQuery(
            String countSql,
            String dataSql,
            List<Object> params,
            PageRequest pageRequest,
            String errorContext) {
        return JdbcHelper.execute(txManager, errorContext, conn -> {
            long total;
            try (PreparedStatement countPs = conn.prepareStatement(countSql)) {
                bindParams(countPs, params);
                total = JdbcHelper.queryCount(countPs);
            }
            List<Resource> items = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(dataSql)) {
                int idx = bindParams(ps, params);
                ps.setInt(idx++, pageRequest.size());
                ps.setInt(idx, pageRequest.offset());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(mapRow(rs));
                    }
                }
            }
            return new PageResult<>(items, pageRequest.page(), pageRequest.size(), total);
        });
    }

    private int bindParams(PreparedStatement ps, List<Object> params) throws SQLException {
        int idx = 1;
        for (Object param : params) {
            if (param instanceof Date date) {
                ps.setDate(idx++, date);
            } else {
                ps.setString(idx++, String.valueOf(param));
            }
        }
        return idx;
    }

    private Resource mapRow(ResultSet rs) throws SQLException {
        return new Resource(
                JdbcHelper.toUuid(rs.getString("id")),
                JdbcHelper.toUuid(rs.getString("project_id")),
                JdbcHelper.toUuid(rs.getString("category_id")),
                JdbcHelper.toUuid(rs.getString("owner_id")),
                rs.getString("title"),
                rs.getString("description"),
                ResourceType.valueOf(rs.getString("type")),
                rs.getString("link"),
                rs.getDate("last_reviewed").toLocalDate(),
                JdbcHelper.toInstant(rs.getTimestamp("created_at")),
                JdbcHelper.toInstant(rs.getTimestamp("updated_at"))
        );
    }
}
