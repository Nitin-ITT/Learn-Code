package com.knowledgehub.service;

import com.knowledgehub.domain.FeedbackReport;
import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.ReportStatus;
import com.knowledgehub.domain.ReportType;
import com.knowledgehub.domain.Resource;
import com.knowledgehub.domain.ResourceType;
import com.knowledgehub.domain.Role;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.exception.AccessDeniedException;
import com.knowledgehub.exception.ConflictException;
import com.knowledgehub.exception.ValidationException;
import com.knowledgehub.repository.FeedbackReportRepository;
import com.knowledgehub.repository.ProjectMemberRepository;
import com.knowledgehub.repository.ResourceRepository;
import com.knowledgehub.repository.TransactionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceTest {

    @Mock
    private FeedbackReportRepository reportRepository;
    @Mock
    private ResourceRepository resourceRepository;
    @Mock
    private ProjectMemberRepository memberRepository;

    private FeedbackService feedbackService;
    private UUID projectId;
    private UUID resourceId;
    private UUID adminId;
    private UUID koId;
    private UUID njId;
    private UserContext koCaller;
    private UserContext njCaller;

    @BeforeEach
    void setUp() {
        TransactionManager txManager = new TransactionManager(null) {
            @Override
            public void inTransactionVoid(Runnable work) {
                work.run();
            }
        };
        feedbackService = new FeedbackService(
                reportRepository, resourceRepository, txManager, new AccessControl(memberRepository));
        projectId = UUID.randomUUID();
        resourceId = UUID.randomUUID();
        adminId = UUID.randomUUID();
        koId = UUID.randomUUID();
        njId = UUID.randomUUID();
        koCaller = new UserContext(koId, "Owner", "ko@test.com", false);
        njCaller = new UserContext(njId, "Joiner", "nj@test.com", false);
    }

    @Test
    void outdatedReportRequiresResourceReference() {
        when(memberRepository.findByProjectAndUser(projectId, njId))
                .thenReturn(Optional.of(new ProjectMember(projectId, njId, Role.NEW_JOINER, adminId, Instant.now())));

        assertThrows(ValidationException.class, () -> feedbackService.submitReport(
                njCaller, projectId, null, ReportType.OUTDATED, "Broken steps"));
    }

    @Test
    void submitOutdatedReportSavesWithOpenStatus() {
        when(memberRepository.findByProjectAndUser(projectId, njId))
                .thenReturn(Optional.of(new ProjectMember(projectId, njId, Role.NEW_JOINER, adminId, Instant.now())));
        when(resourceRepository.findById(projectId, resourceId))
                .thenReturn(Optional.of(new Resource(
                        resourceId, projectId, UUID.randomUUID(), koId,
                        "Setup", "", ResourceType.DOCUMENT, "https://a",
                        LocalDate.now().minusDays(10), Instant.now(), Instant.now())));
        when(reportRepository.save(any(FeedbackReport.class))).thenAnswer(inv -> inv.getArgument(0));

        FeedbackReport report = feedbackService.submitReport(
                njCaller, projectId, resourceId, ReportType.OUTDATED, "Broken link");

        assertEquals(ReportStatus.OPEN, report.status());
        assertEquals(njId, report.reportedBy());
    }

    @Test
    void anyKnowledgeOwnerCanListAllProjectReportsAndResolveResourceReport() {
        UUID reportId = UUID.randomUUID();
        FeedbackReport openReport = new FeedbackReport(
                reportId, projectId, resourceId, njId, ReportType.OUTDATED, "Old link",
                ReportStatus.OPEN, Instant.now(), null, null);
        PageRequest page = new PageRequest(0, 10);

        when(memberRepository.findByProjectAndUser(projectId, koId))
                .thenReturn(Optional.of(
                        new ProjectMember(projectId, koId, Role.KNOWLEDGE_OWNER, adminId, Instant.now())));
        when(reportRepository.findByProjectAndStatus(projectId, ReportStatus.OPEN, null, page))
                .thenReturn(new PageResult<>(List.of(openReport), 0, 10, 1));
        when(reportRepository.findById(projectId, reportId)).thenReturn(Optional.of(openReport));

        PageResult<FeedbackReport> listed = feedbackService.listReports(koCaller, projectId, ReportStatus.OPEN, page);
        assertEquals(1, listed.totalElements());

        feedbackService.resolveReport(koCaller, projectId, reportId);
        verify(reportRepository).resolve(eq(projectId), eq(reportId), eq(koId), any(Instant.class));
        verify(resourceRepository).updateLastReviewed(projectId, resourceId, LocalDate.now());
    }

    @Test
    void knowledgeOwnerCannotResolveUnlinkedMissingReport() {
        UUID reportId = UUID.randomUUID();
        FeedbackReport missingReport = new FeedbackReport(
                reportId, projectId, null, njId, ReportType.MISSING, "Need VPN guide",
                ReportStatus.OPEN, Instant.now(), null, null);

        when(memberRepository.findByProjectAndUser(projectId, koId))
                .thenReturn(Optional.of(
                        new ProjectMember(projectId, koId, Role.KNOWLEDGE_OWNER, adminId, Instant.now())));
        when(reportRepository.findById(projectId, reportId)).thenReturn(Optional.of(missingReport));

        assertThrows(AccessDeniedException.class, () -> feedbackService.resolveReport(koCaller, projectId, reportId));
    }

    @Test
    void resolvingAlreadyResolvedReportThrowsConflict() {
        UUID reportId = UUID.randomUUID();
        FeedbackReport resolved = new FeedbackReport(
                reportId, projectId, resourceId, njId, ReportType.OUTDATED, "Old",
                ReportStatus.RESOLVED, Instant.now(), Instant.now(), koId);

        when(memberRepository.findByProjectAndUser(projectId, koId))
                .thenReturn(Optional.of(
                        new ProjectMember(projectId, koId, Role.KNOWLEDGE_OWNER, adminId, Instant.now())));
        when(reportRepository.findById(projectId, reportId)).thenReturn(Optional.of(resolved));

        assertThrows(ConflictException.class, () -> feedbackService.resolveReport(koCaller, projectId, reportId));
    }
}
