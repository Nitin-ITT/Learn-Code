package com.knowledgehub.repository.jdbc;

import com.knowledgehub.domain.FeedbackReport;
import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.ReportStatus;
import com.knowledgehub.domain.ReportType;
import com.knowledgehub.repository.FeedbackReportRepository;
import com.knowledgehub.repository.TransactionManager;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC implementation of {@link FeedbackReportRepository}.
 */
public class JdbcFeedbackReportRepository implements FeedbackReportRepository {

    private final TransactionManager txManager;

    public JdbcFeedbackReportRepository(TransactionManager txManager) {
        this.txManager = txManager;
    }

    @Override
    public FeedbackReport save(FeedbackReport report) {
        String sql = "INSERT INTO feedback_reports "
                + "(id, project_id, resource_id, reported_by, type, message, status, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        return JdbcHelper.execute(txManager, "Failed to save feedback report", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(report.id()));
                ps.setString(2, JdbcHelper.toStr(report.projectId()));
                ps.setString(3, JdbcHelper.toStr(report.resourceId()));
                ps.setString(4, JdbcHelper.toStr(report.reportedBy()));
                ps.setString(5, report.type().name());
                ps.setString(6, report.message());
                ps.setString(7, report.status().name());
                ps.setTimestamp(8, Timestamp.from(report.createdAt()));
                ps.executeUpdate();
                return report;
            }
        });
    }

    @Override
    public Optional<FeedbackReport> findById(UUID projectId, UUID reportId) {
        String sql = "SELECT id, project_id, resource_id, reported_by, type, message, status, "
                + "created_at, resolved_at, resolved_by "
                + "FROM feedback_reports WHERE project_id = ? AND id = ?";
        return JdbcHelper.execute(txManager, "Failed to find feedback report", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(projectId));
                ps.setString(2, JdbcHelper.toStr(reportId));
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public PageResult<FeedbackReport> findByProjectAndStatus(
            UUID projectId,
            ReportStatus status,
            UUID resourceOwnerIdOrNull,
            PageRequest pageRequest) {
        StringBuilder fromWhere = new StringBuilder(" FROM feedback_reports fr ");
        List<String> params = new ArrayList<>();
        if (resourceOwnerIdOrNull != null) {
            fromWhere.append("INNER JOIN resources r ON r.id = fr.resource_id ");
        }
        fromWhere.append("WHERE fr.project_id = ? AND fr.status = ?");
        params.add(JdbcHelper.toStr(projectId));
        params.add(status.name());
        if (resourceOwnerIdOrNull != null) {
            fromWhere.append(" AND r.owner_id = ?");
            params.add(JdbcHelper.toStr(resourceOwnerIdOrNull));
        }

        String countSql = "SELECT COUNT(*)" + fromWhere;
        String dataSql = "SELECT fr.id, fr.project_id, fr.resource_id, fr.reported_by, fr.type, "
                + "fr.message, fr.status, fr.created_at, fr.resolved_at, fr.resolved_by"
                + fromWhere + " ORDER BY fr.created_at DESC LIMIT ? OFFSET ?";

        return JdbcHelper.execute(txManager, "Failed to list feedback reports", conn -> {
            long total;
            try (PreparedStatement countPs = conn.prepareStatement(countSql)) {
                for (int i = 0; i < params.size(); i++) {
                    countPs.setString(i + 1, params.get(i));
                }
                total = JdbcHelper.queryCount(countPs);
            }
            List<FeedbackReport> items = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(dataSql)) {
                int idx = 1;
                for (String param : params) {
                    ps.setString(idx++, param);
                }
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

    @Override
    public void resolve(UUID projectId, UUID reportId, UUID resolvedBy, Instant resolvedAt) {
        String sql = "UPDATE feedback_reports SET status = 'RESOLVED', resolved_by = ?, resolved_at = ? "
                + "WHERE project_id = ? AND id = ?";
        JdbcHelper.execute(txManager, "Failed to resolve feedback report", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, JdbcHelper.toStr(resolvedBy));
                ps.setTimestamp(2, Timestamp.from(resolvedAt));
                ps.setString(3, JdbcHelper.toStr(projectId));
                ps.setString(4, JdbcHelper.toStr(reportId));
                ps.executeUpdate();
                return null;
            }
        });
    }

    private FeedbackReport mapRow(ResultSet rs) throws SQLException {
        return new FeedbackReport(
                JdbcHelper.toUuid(rs.getString("id")),
                JdbcHelper.toUuid(rs.getString("project_id")),
                JdbcHelper.toUuid(rs.getString("resource_id")),
                JdbcHelper.toUuid(rs.getString("reported_by")),
                ReportType.valueOf(rs.getString("type")),
                rs.getString("message"),
                ReportStatus.valueOf(rs.getString("status")),
                JdbcHelper.toInstant(rs.getTimestamp("created_at")),
                JdbcHelper.toInstant(rs.getTimestamp("resolved_at")),
                JdbcHelper.toUuid(rs.getString("resolved_by"))
        );
    }
}
