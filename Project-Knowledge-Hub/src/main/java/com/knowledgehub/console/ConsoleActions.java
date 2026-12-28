package com.knowledgehub.console;

import com.knowledgehub.api.dto.AuthDtos.UserProfileResponse;
import com.knowledgehub.api.dto.AuthDtos.UserProjectSummary;
import com.knowledgehub.api.dto.AuthDtos.UserSummary;
import com.knowledgehub.api.dto.KnowledgeDtos.ChecklistItemResponse;
import com.knowledgehub.api.dto.KnowledgeDtos.FeedbackReportResponse;
import com.knowledgehub.api.dto.KnowledgeDtos.ResourceResponse;
import com.knowledgehub.api.dto.ProjectDtos.MemberResponse;
import com.knowledgehub.domain.Category;
import com.knowledgehub.domain.MemberProgress;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.ReportStatus;
import com.knowledgehub.domain.ReportType;
import com.knowledgehub.domain.ResourceType;
import com.knowledgehub.domain.Role;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Shared console menu flows reused across New Joiner, Knowledge Owner, and Administrator menus.
 */
public class ConsoleActions {

    private final ApiClient api;
    private final ConsoleInput input;

    public ConsoleActions(ApiClient api, ConsoleInput input) {
        this.api = api;
        this.input = input;
    }

    public void showDashboard(UserProjectSummary project) {
        input.printPageHeader(project.projectName() + "  [" + project.role() + "]");
        try {
            switch (project.role()) {
                case NEW_JOINER -> {
                    var checklist = api.getChecklist(project.projectId());
                    int done = (int) checklist.stream().filter(ChecklistItemResponse::completed).count();
                    var cats = api.listCategories(project.projectId(), 0, 100);
                    System.out.println("Onboarding: " + input.progressBar(done, checklist.size())
                            + " | Categories: " + cats.totalElements());
                    var recent = api.searchResources(project.projectId(), null, null, null, 0, 3).items();
                    if (!recent.isEmpty()) {
                        System.out.println("Recently Added Resources:");
                        recent.forEach(r -> System.out.printf("  - [%s] %s (Owner: %s)%n",
                                r.type(), r.title(), r.ownerName()));
                    }
                }
                case KNOWLEDGE_OWNER -> {
                    var mine = api.listMyResources(project.projectId(), 0, 1);
                    var due = api.listDueForReview(project.projectId(), 0, 1);
                    var reports = api.listReports(project.projectId(), ReportStatus.OPEN, 0, 1);
                    System.out.printf("My Resources: %d | Due for Review: %d | Open Reports: %d%n",
                            mine.totalElements(), due.totalElements(), reports.totalElements());
                }
                case ADMIN -> {
                    var members = api.listMembers(project.projectId(), 0, 1);
                    var cats = api.listCategories(project.projectId(), 0, 1);
                    var unowned = api.listUnownedResources(project.projectId(), 0, 1);
                    var reports = api.listReports(project.projectId(), ReportStatus.OPEN, 0, 1);
                    System.out.printf("Members: %d | Categories: %d | Unowned: %d | Open Reports: %d%n",
                            members.totalElements(), cats.totalElements(),
                            unowned.totalElements(), reports.totalElements());
                }
            }
        } catch (ApiClientException ex) {
            System.out.println("Dashboard info unavailable: " + ex.getMessage());
        }
    }

    public void browseCategories(UUID projectId) {
        input.printPageHeader("Browse Categories");
        List<Category> categories = api.listCategories(projectId, 0, 50).items();
        Optional<Category> picked = input.pickFromList("Select a category:", categories, Category::name);
        if (picked.isEmpty()) {
            return;
        }
        listAndInspectResources(projectId, null, picked.get().id(), null);
    }

    public void searchResources(UUID projectId) {
        input.printPageHeader("Search Resources");
        String keyword = input.readLine("Keyword (leave blank for all): ");
        UUID categoryId = pickOptionalCategory(projectId);
        ResourceType type = pickOptionalType();
        listAndInspectResources(projectId, keyword, categoryId, type);
    }

    public void listAndInspectResources(UUID projectId, String keyword, UUID categoryId, ResourceType type) {
        int page = 0;
        while (true) {
            PageResult<ResourceResponse> result = api.searchResources(
                    projectId, keyword, categoryId, type, page, 10);
            if (result.items().isEmpty()) {
                System.out.println("No matching resources found.");
                input.pause();
                return;
            }
            System.out.printf("%nResources (Page %d of %d, Total %d):%n",
                    result.page() + 1, Math.max(1, result.totalPages()), result.totalElements());
            for (int i = 0; i < result.items().size(); i++) {
                ResourceResponse r = result.items().get(i);
                String dueTag = r.dueForReview() ? " [DUE]" : "";
                System.out.printf("%d. [%s] %s | Owner: %s | Next Review: %s%s%n",
                        i + 1, r.type(), r.title(), r.ownerName(), r.nextReviewDate(), dueTag);
            }
            System.out.println("0. Back");
            if (result.hasNext()) {
                System.out.println("99. Next page");
            }
            int choice = input.readInt("Select resource number: ", 0, 99);
            if (choice == 0) {
                return;
            }
            if (choice == 99 && result.hasNext()) {
                page++;
                continue;
            }
            if (choice >= 1 && choice <= result.items().size()) {
                printResourceDetails(result.items().get(choice - 1));
                input.pause();
            } else {
                System.out.println("Invalid selection.");
            }
        }
    }

    public void printResourceDetails(ResourceResponse r) {
        input.printSection("Resource Details");
        System.out.println("Title:            " + r.title());
        System.out.println("Category:         " + r.categoryName());
        System.out.println("Type:             " + r.type());
        System.out.println("Link:             " + r.link());
        System.out.println("Description:      " + (r.description() == null ? "" : r.description()));
        String ownerContact = r.ownerEmail() == null || r.ownerEmail().isBlank()
                ? r.ownerName()
                : r.ownerName() + " <" + r.ownerEmail() + ">";
        System.out.println("Owner:            " + ownerContact);
        System.out.println("Last Reviewed:    " + r.lastReviewed());
        System.out.println("Next Review Due:  " + formatReviewDue(r));
    }

    public String formatReviewDue(ResourceResponse r) {
        if (r.nextReviewDate() == null) {
            return "N/A";
        }
        long days = ChronoUnit.DAYS.between(LocalDate.now(), r.nextReviewDate());
        if (days < 0) {
            return r.nextReviewDate() + " (OVERDUE by " + Math.abs(days) + " days)";
        }
        if (days == 0) {
            return r.nextReviewDate() + " (Due TODAY)";
        }
        return r.nextReviewDate() + " (in " + days + " days)";
    }

    public void submitFeedbackReport(UUID projectId) {
        input.printPageHeader("Report Outdated or Missing Information");
        System.out.println("Report Type: 1. OUTDATED  2. MISSING");
        int choice = input.readInt("Choice: ", 1, 2);
        ReportType type = choice == 1 ? ReportType.OUTDATED : ReportType.MISSING;

        UUID resourceId = null;
        if (type == ReportType.OUTDATED) {
            List<ResourceResponse> resources = api.searchResources(projectId, null, null, null, 0, 50).items();
            Optional<ResourceResponse> picked = input.pickFromList("Select outdated resource:", resources,
                    r -> "[" + r.type() + "] " + r.title() + " (Owner: " + r.ownerName() + ")");
            if (picked.isEmpty()) {
                return;
            }
            resourceId = picked.get().id();
        } else if (input.confirm("Link to an existing resource?")) {
            List<ResourceResponse> resources = api.searchResources(projectId, null, null, null, 0, 50).items();
            resourceId = input.pickFromList("Select resource:", resources, ResourceResponse::title)
                    .map(ResourceResponse::id)
                    .orElse(null);
        }

        String message = input.readRequired("Describe the issue or missing topic: ");
        api.submitReport(projectId, resourceId, type, message);
        System.out.println("\n[OK] Feedback report submitted.");
        input.pause();
    }

    /**
     * Updates a resource while keeping existing field values whenever the user enters an empty value.
     */
    public void updateResourceFlow(UUID projectId, ResourceResponse r) {
        input.printPageHeader("Update Resource (Press Enter to keep current value)");
        String titleInput = input.readLine("Title [" + r.title() + "]: ");
        String title = titleInput.isBlank() ? r.title() : titleInput;

        String currentDesc = r.description() == null ? "" : r.description();
        String descInput = input.readLine("Description [" + currentDesc + "]: ");
        String desc = descInput.isBlank() ? currentDesc : descInput;

        System.out.println("Type [" + r.type() + "]: 0. Keep current  1. DOCUMENT  2. KT_VIDEO");
        int typeChoice = input.readInt("Choice: ", 0, 2);
        ResourceType type = switch (typeChoice) {
            case 1 -> ResourceType.DOCUMENT;
            case 2 -> ResourceType.KT_VIDEO;
            default -> r.type();
        };

        String linkInput = input.readLine("Link [" + r.link() + "]: ");
        String link = linkInput.isBlank() ? r.link() : linkInput;

        UUID categoryId = r.categoryId();
        if (input.confirm("Change category (currently '" + r.categoryName() + "')?")) {
            categoryId = pickRequiredCategory(projectId, "Select new category:")
                    .map(Category::id)
                    .orElse(r.categoryId());
        }

        ResourceResponse updated = api.updateResource(projectId, r.id(), categoryId, title, desc, type, link);
        System.out.println("\n[OK] Resource updated: " + updated.title());
    }

    public void reportsMenuFlow(UUID projectId) {
        while (true) {
            input.printPageHeader("Feedback Reports");
            System.out.println("1. Open Reports");
            System.out.println("2. Past (Resolved) Reports");
            System.out.println("0. Back");
            int choice = input.readInt("Choice: ", 0, 2);
            if (choice == 0) {
                return;
            }
            if (choice == 1) {
                listReportsByStatus(projectId, ReportStatus.OPEN);
            } else {
                listReportsByStatus(projectId, ReportStatus.RESOLVED);
            }
        }
    }

    private void listReportsByStatus(UUID projectId, ReportStatus status) {
        input.printPageHeader(status == ReportStatus.OPEN ? "Open Reports" : "Past (Resolved) Reports");
        List<FeedbackReportResponse> reports = api.listReports(projectId, status, 0, 50).items();
        if (reports.isEmpty()) {
            System.out.println("No " + status.name().toLowerCase() + " reports found.");
            input.pause();
            return;
        }
        Optional<FeedbackReportResponse> picked = input.pickFromList(
                "Select a report to view:",
                reports,
                r -> String.format("[%s] %s | By: %s (%s) | %s",
                        r.type(),
                        r.resourceTitle() != null ? r.resourceTitle() : "(Missing topic)",
                        r.reportedByName(),
                        r.reportedByEmail(),
                        r.message())
        );
        picked.ifPresent(report -> inspectReport(projectId, report));
    }

    private void inspectReport(UUID projectId, FeedbackReportResponse report) {
        while (true) {
            input.printPageHeader("Report Details");
            System.out.println("Type:        " + report.type());
            System.out.println("Status:      " + report.status());
            System.out.println("Reported By: " + report.reportedByName() + " <" + report.reportedByEmail() + ">");
            System.out.println("Resource:    " + (report.resourceTitle() != null ? report.resourceTitle() : "(None)"));
            System.out.println("Message:     " + report.message());
            System.out.println("Reported At: " + report.createdAt());
            if (report.status() == ReportStatus.RESOLVED) {
                System.out.println("Resolved By: " + (report.resolvedByName() != null
                        ? report.resolvedByName() : report.resolvedBy()));
                System.out.println("Resolved At: " + report.resolvedAt());
                input.pause();
                return;
            }

            if (report.resourceId() != null) {
                System.out.println("\n1. View and update resource");
                System.out.println("2. Resolve report");
                System.out.println("0. Back");
                int choice = input.readInt("Choice: ", 0, 2);
                if (choice == 0) {
                    return;
                }
                if (choice == 1) {
                    ResourceResponse resource = api.getResource(projectId, report.resourceId());
                    printResourceDetails(resource);
                    if (input.confirm("Do you want to update this resource now?")) {
                        updateResourceFlow(projectId, resource);
                        input.pause();
                    }
                    continue;
                }
                if (confirmAndResolve(projectId, report.id())) {
                    return;
                }
            } else {
                System.out.println("\n1. Resolve report");
                System.out.println("0. Back");
                int choice = input.readInt("Choice: ", 0, 1);
                if (choice == 0) {
                    return;
                }
                if (confirmAndResolve(projectId, report.id())) {
                    return;
                }
            }
        }
    }

    private boolean confirmAndResolve(UUID projectId, UUID reportId) {
        if (!input.confirm("Are you sure you want to resolve this report?")) {
            System.out.println("Resolve cancelled.");
            input.pause();
            return false;
        }
        api.resolveReport(projectId, reportId);
        System.out.println("\n[OK] Report resolved and resource review date updated.");
        input.pause();
        return true;
    }

    public void viewChecklistReadOnly(UUID projectId) {
        input.printPageHeader("Project Onboarding Checklist");
        List<ChecklistItemResponse> items = api.getChecklist(projectId);
        if (items.isEmpty()) {
            System.out.println("No onboarding checklist items yet.");
            input.pause();
            return;
        }
        input.pickFromList("Select a task to view its linked resource:", items,
                item -> String.format("#%d %s", item.position(), item.title()))
                .ifPresent(selected -> {
                    if (selected.resourceId() == null) {
                        System.out.println("\nNo resource linked to this task.");
                    } else {
                        printResourceDetails(api.getResource(projectId, selected.resourceId()));
                    }
                    input.pause();
                });
    }

    public void teamProgressFlow(UUID projectId) {
        input.printPageHeader("Team Onboarding Progress");
        List<MemberProgress> progressList = api.getTeamProgress(projectId);
        if (progressList.isEmpty()) {
            System.out.println("No members found.");
            input.pause();
            return;
        }
        for (MemberProgress mp : progressList) {
            System.out.printf("%-20s [%-15s] %s%n",
                    mp.name(), mp.role(), input.progressBar(mp.completedCount(), mp.totalCount()));
        }
        input.pause();
    }

    public void addMemberFlow(UUID projectId, boolean allowKnowledgeOwner) {
        input.printPageHeader(allowKnowledgeOwner ? "Add Member to Project" : "Add New Joiner to Project");
        System.out.println("1. Assign an existing user");
        System.out.println("2. Create and add a new user");
        System.out.println("0. Back");
        int choice = input.readInt("Choice: ", 0, 2);
        if (choice == 0) {
            return;
        }
        if (choice == 1) {
            Set<UUID> existingIds = api.listMembers(projectId, 0, 100).items().stream()
                    .map(MemberResponse::userId)
                    .collect(Collectors.toSet());
            List<UserSummary> available = api.listAllUsers().stream()
                    .filter(u -> !existingIds.contains(u.userId()))
                    .toList();
            if (available.isEmpty()) {
                System.out.println("All registered users are already members of this project.");
                input.pause();
                return;
            }
            input.pickFromList("Select user to assign:", available, u -> u.name() + " <" + u.email() + ">")
                    .ifPresent(user -> {
                        Role role = allowKnowledgeOwner ? input.readRole(false) : Role.NEW_JOINER;
                        api.addMember(projectId, user.name(), user.email(), role, null);
                        System.out.println("\n[OK] Assigned " + user.name() + " as " + role + ".");
                        input.pause();
                    });
        } else {
            String name = input.readRequired("Full name: ");
            String email = input.readRequired("Email: ");
            Role role = allowKnowledgeOwner ? input.readRole(false) : Role.NEW_JOINER;
            String password = input.readPassword("Initial password (min 8 chars, letters + digits): ");
            api.addMember(projectId, name, email, role, password);
            System.out.println("\n[OK] Created and added " + name + " as " + role + ".");
            input.pause();
        }
    }

    public void accountMenuFlow() {
        while (true) {
            input.printPageHeader("Profile & Account");
            System.out.println("1. View profile");
            System.out.println("2. Update display name");
            System.out.println("3. Change password");
            System.out.println("0. Back");
            int choice = input.readInt("Choice: ", 0, 3);
            switch (choice) {
                case 0 -> {
                    return;
                }
                case 1 -> {
                    UserProfileResponse profile = api.getProfile();
                    input.printSection("My Profile");
                    System.out.println("Name:  " + profile.name());
                    System.out.println("Email: " + profile.email());
                    input.pause();
                }
                case 2 -> {
                    UserProfileResponse profile = api.getProfile();
                    System.out.println("Current name: " + profile.name());
                    String newName = input.readLine("New name (Press Enter to keep current): ");
                    if (newName.isBlank()) {
                        System.out.println("No changes made.");
                    } else {
                        UserProfileResponse updated = api.updateProfile(newName);
                        System.out.println("\n[OK] Profile updated. Name is now: " + updated.name());
                    }
                    input.pause();
                }
                case 3 -> {
                    changePasswordFlow();
                    input.pause();
                }
                default -> {
                }
            }
        }
    }

    public boolean changePasswordFlow() {
        input.printPageHeader("Change Password");
        String current = input.readPassword("Current password: ");
        String next = input.readPassword("New password (min 8 chars, letters + digits): ");
        api.changePassword(current, next);
        System.out.println("\n[OK] Password changed successfully.");
        return true;
    }

    public Optional<Category> pickRequiredCategory(UUID projectId, String title) {
        List<Category> categories = api.listCategories(projectId, 0, 50).items();
        return input.pickFromList(title, categories, Category::name);
    }

    public ResourceType pickRequiredType() {
        System.out.println("Resource Type: 1. DOCUMENT  2. KT_VIDEO");
        return input.readInt("Choice: ", 1, 2) == 1 ? ResourceType.DOCUMENT : ResourceType.KT_VIDEO;
    }

    private UUID pickOptionalCategory(UUID projectId) {
        if (!input.confirm("Filter by category?")) {
            return null;
        }
        return pickRequiredCategory(projectId, "Select category:")
                .map(Category::id)
                .orElse(null);
    }

    private ResourceType pickOptionalType() {
        System.out.println("Filter by type? 0. Any  1. DOCUMENT  2. KT_VIDEO");
        int choice = input.readInt("Choice: ", 0, 2);
        return switch (choice) {
            case 1 -> ResourceType.DOCUMENT;
            case 2 -> ResourceType.KT_VIDEO;
            default -> null;
        };
    }
}
