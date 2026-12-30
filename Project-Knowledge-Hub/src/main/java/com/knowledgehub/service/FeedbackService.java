package com.knowledgehub.service;

import com.knowledgehub.domain.FeedbackReport;
import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.ReportStatus;
import com.knowledgehub.domain.ReportType;
import com.knowledgehub.domain.Role;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.exception.AccessDeniedException;
import com.knowledgehub.exception.ConflictException;
import com.knowledgehub.exception.NotFoundException;
import com.knowledgehub.exception.ValidationException;
import com.knowledgehub.repository.FeedbackReportRepository;
import com.knowledgehub.repository.ResourceRepository;
import com.knowledgehub.repository.TransactionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Manages feedback reports for outdated or missing knowledge resources.
 */
public class FeedbackService {

    private static final Logger LOG = LoggerFactory.getLogger(FeedbackService.class);

    private final FeedbackReportRepository reportRepository;
    private final ResourceRepository resourceRepository;
    private final TransactionManager txManager;
    private final AccessControl accessControl;

    public FeedbackService(
            FeedbackReportRepository reportRepository,
            ResourceRepository resourceRepository,
            TransactionManager txManager,
            AccessControl accessControl) {
        this.reportRepository = reportRepository;
        this.resourceRepository = resourceRepository;
        this.txManager = txManager;
        this.accessControl = accessControl;
    }

    public FeedbackReport submitReport(
            UserContext caller,
            UUID projectId,
            UUID resourceId,
            ReportType type,
            String message) {
        accessControl.requireMember(caller, projectId);
        if (type == null) {
            throw new ValidationException("Report type is required.");
        }
        if (message == null || message.isBlank()) {
            throw new ValidationException("Report message is required.");
        }
        if (type == ReportType.OUTDATED && resourceId == null) {
            throw new ValidationException("An OUTDATED report must reference a resource.");
        }
        if (resourceId != null && resourceRepository.findById(projectId, resourceId).isEmpty()) {
            throw new ValidationException("Referenced resource must belong to this project.");
        }

        FeedbackReport report = reportRepository.save(new FeedbackReport(
                UUID.randomUUID(),
                projectId,
                resourceId,
                caller.userId(),
                type,
                message.trim(),
                ReportStatus.OPEN,
                Instant.now(),
                null,
                null
        ));
        LOG.info("Submitted {} reportId={} in projectId={} by userId={}",
                type, report.id(), projectId, caller.userId());
        return report;
    }

    public PageResult<FeedbackReport> listReports(
            UserContext caller,
            UUID projectId,
            ReportStatus status,
            PageRequest pageRequest) {
        accessControl.requireRole(caller, projectId, Role.KNOWLEDGE_OWNER, Role.ADMIN);
        ReportStatus targetStatus = status != null ? status : ReportStatus.OPEN;
        return reportRepository.findByProjectAndStatus(projectId, targetStatus, null, pageRequest);
    }

    /**
     * Resolves an open report and updates the linked resource's {@code last_reviewed} date in one transaction.
     */
    public void resolveReport(UserContext caller, UUID projectId, UUID reportId) {
        ProjectMember member = accessControl.requireRole(caller, projectId, Role.KNOWLEDGE_OWNER, Role.ADMIN);
        FeedbackReport report = reportRepository.findById(projectId, reportId)
                .orElseThrow(() -> new NotFoundException("Feedback report not found in this project."));

        if (report.status() == ReportStatus.RESOLVED) {
            throw new ConflictException("This report is already resolved.");
        }

        if (member.role() != Role.ADMIN && report.resourceId() == null) {
            throw new AccessDeniedException("Only an Administrator can resolve missing-topic reports.");
        }

        txManager.inTransactionVoid(() -> {
            reportRepository.resolve(projectId, reportId, caller.userId(), Instant.now());
            if (report.resourceId() != null) {
                resourceRepository.updateLastReviewed(projectId, report.resourceId(), LocalDate.now());
            }
        });
        LOG.info("Resolved reportId={} in projectId={} by userId={}", reportId, projectId, caller.userId());
    }
}
