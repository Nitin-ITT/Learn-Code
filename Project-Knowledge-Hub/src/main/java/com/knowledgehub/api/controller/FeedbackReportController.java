package com.knowledgehub.api.controller;

import com.knowledgehub.api.dto.AuthDtos.MessageResponse;
import com.knowledgehub.api.dto.KnowledgeDtos.FeedbackReportResponse;
import com.knowledgehub.api.dto.KnowledgeDtos.SubmitReportRequest;
import com.knowledgehub.api.security.CurrentUser;
import com.knowledgehub.domain.FeedbackReport;
import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.ReportStatus;
import com.knowledgehub.domain.Resource;
import com.knowledgehub.domain.User;
import com.knowledgehub.repository.ResourceRepository;
import com.knowledgehub.repository.UserRepository;
import com.knowledgehub.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for submitting and resolving feedback reports.
 */
@RestController
@RequestMapping("/api/v1/projects/{projectId}/reports")
public class FeedbackReportController {

    private final FeedbackService feedbackService;
    private final UserRepository userRepository;
    private final ResourceRepository resourceRepository;

    public FeedbackReportController(
            FeedbackService feedbackService,
            UserRepository userRepository,
            ResourceRepository resourceRepository) {
        this.feedbackService = feedbackService;
        this.userRepository = userRepository;
        this.resourceRepository = resourceRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FeedbackReport submitReport(
            @PathVariable UUID projectId,
            @Valid @RequestBody SubmitReportRequest request) {
        return feedbackService.submitReport(
                CurrentUser.get(),
                projectId,
                request.resourceId(),
                request.type(),
                request.message()
        );
    }

    @GetMapping
    public PageResult<FeedbackReportResponse> listReports(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "OPEN") ReportStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageResult<FeedbackReport> reports = feedbackService.listReports(
                CurrentUser.get(), projectId, status, new PageRequest(page, size));

        List<FeedbackReportResponse> enriched = reports.items().stream()
                .map(r -> toResponse(projectId, r))
                .toList();
        return new PageResult<>(enriched, reports.page(), reports.size(), reports.totalElements());
    }

    @PutMapping("/{reportId}/resolve")
    public MessageResponse resolveReport(
            @PathVariable UUID projectId,
            @PathVariable UUID reportId) {
        feedbackService.resolveReport(CurrentUser.get(), projectId, reportId);
        return new MessageResponse("Feedback report resolved");
    }

    private FeedbackReportResponse toResponse(UUID projectId, FeedbackReport report) {
        User reporter = userRepository.findById(report.reportedBy()).orElse(null);
        User resolver = report.resolvedBy() == null ? null : userRepository.findById(report.resolvedBy()).orElse(null);
        String resourceTitle = report.resourceId() == null ? null
                : resourceRepository.findById(projectId, report.resourceId())
                        .map(Resource::title)
                        .orElse("(deleted resource)");
        return new FeedbackReportResponse(
                report.id(),
                report.projectId(),
                report.resourceId(),
                resourceTitle,
                report.reportedBy(),
                reporter != null ? reporter.name() : "(unknown)",
                reporter != null ? reporter.email() : "",
                report.type(),
                report.message(),
                report.status(),
                report.createdAt(),
                report.resolvedAt(),
                report.resolvedBy(),
                resolver != null ? resolver.name() : null
        );
    }
}
