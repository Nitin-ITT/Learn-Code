package com.knowledgehub.console;

import com.knowledgehub.api.dto.AuthDtos.UserProjectSummary;
import com.knowledgehub.api.dto.KnowledgeDtos.ResourceResponse;
import com.knowledgehub.domain.Category;
import com.knowledgehub.domain.ResourceType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Console menu for the {@code KNOWLEDGE_OWNER} role.
 */
public class KnowledgeOwnerMenu {

    private final ApiClient api;
    private final ConsoleInput input;
    private final ConsoleActions actions;

    public KnowledgeOwnerMenu(ApiClient api, ConsoleInput input, ConsoleActions actions) {
        this.api = api;
        this.input = input;
        this.actions = actions;
    }

    /**
     * Runs the menu loop and returns {@code true} to switch project or {@code false} to logout.
     */
    public boolean run(UserProjectSummary project) {
        while (true) {
            actions.showDashboard(project);
            System.out.println("1.  Add resource");
            System.out.println("2.  My resources (with review due dates)");
            System.out.println("3.  Resources due for review");
            System.out.println("4.  Reports (Open & Past)");
            System.out.println("5.  Add category");
            System.out.println("6.  Browse categories & all resources");
            System.out.println("7.  Search all resources");
            System.out.println("8.  View onboarding checklist");
            System.out.println("9.  Team onboarding progress");
            System.out.println("10. Add new joiner");
            System.out.println("11. Profile & Account");
            System.out.println("12. Switch project");
            System.out.println("13. Logout");

            int choice = input.readInt("\nChoose option: ", 1, 13);
            try {
                switch (choice) {
                    case 1 -> addResource(project.projectId());
                    case 2 -> myResources(project.projectId());
                    case 3 -> dueForReview(project.projectId());
                    case 4 -> actions.reportsMenuFlow(project.projectId());
                    case 5 -> addCategory(project.projectId());
                    case 6 -> actions.browseCategories(project.projectId());
                    case 7 -> actions.searchResources(project.projectId());
                    case 8 -> actions.viewChecklistReadOnly(project.projectId());
                    case 9 -> actions.teamProgressFlow(project.projectId());
                    case 10 -> actions.addMemberFlow(project.projectId(), false);
                    case 11 -> actions.accountMenuFlow();
                    case 12 -> {
                        return true;
                    }
                    case 13 -> {
                        return false;
                    }
                    default -> {
                    }
                }
            } catch (ApiClientException ex) {
                System.out.println("\n[Error] " + ex.getMessage());
                input.pause();
            }
        }
    }

    private void addResource(UUID projectId) {
        input.printPageHeader("Add Resource");
        List<Category> categories = api.listCategories(projectId, 0, 50).items();
        Category selectedCategory;
        if (categories.isEmpty()) {
            System.out.println("No categories exist in this project yet. A resource must belong to a category.");
            if (!input.confirm("Create a category now?")) {
                return;
            }
            String catName = input.readRequired("New category name: ");
            selectedCategory = api.addCategory(projectId, catName);
            System.out.println("[OK] Category created: " + selectedCategory.name());
        } else {
            Optional<Category> picked = input.pickFromList("Choose category:", categories, Category::name);
            if (picked.isEmpty()) {
                return;
            }
            selectedCategory = picked.get();
        }

        String title = input.readRequired("Title: ");
        String desc = input.readLine("Description: ");
        ResourceType type = actions.pickRequiredType();
        String link = input.readRequired("Link (URL): ");
        ResourceResponse created = api.addResource(projectId, selectedCategory.id(), title, desc, type, link);
        System.out.println("\n[OK] Resource added: " + created.title());
        input.pause();
    }

    private void myResources(UUID projectId) {
        input.printPageHeader("My Resources");
        List<ResourceResponse> resources = api.listMyResources(projectId, 0, 50).items();
        if (resources.isEmpty()) {
            System.out.println("You do not own any resources in this project yet.");
            input.pause();
            return;
        }
        input.pickFromList("Select a resource to view/update:", resources,
                r -> String.format("[%s] %s | Next Review: %s",
                        r.type(), r.title(), actions.formatReviewDue(r)))
                .ifPresent(r -> {
                    actions.printResourceDetails(r);
                    System.out.println("\n1. Update details  2. Mark as reviewed  0. Back");
                    int act = input.readInt("Choice: ", 0, 2);
                    if (act == 1) {
                        actions.updateResourceFlow(projectId, r);
                        input.pause();
                    } else if (act == 2) {
                        api.markReviewed(projectId, r.id());
                        System.out.println("\n[OK] Marked as reviewed.");
                        input.pause();
                    }
                });
    }

    private void dueForReview(UUID projectId) {
        input.printPageHeader("Resources Due for Review");
        List<ResourceResponse> due = api.listDueForReview(projectId, 0, 50).items();
        if (due.isEmpty()) {
            System.out.println("All resources are up to date!");
            input.pause();
            return;
        }
        input.pickFromList("Select a resource to mark reviewed:", due,
                r -> r.title() + " | Due: " + actions.formatReviewDue(r))
                .ifPresent(r -> {
                    api.markReviewed(projectId, r.id());
                    System.out.println("\n[OK] Marked '" + r.title() + "' as reviewed.");
                    input.pause();
                });
    }

    private void addCategory(UUID projectId) {
        input.printPageHeader("Add Category");
        String name = input.readRequired("Category name: ");
        Category created = api.addCategory(projectId, name);
        System.out.println("\n[OK] Category created: " + created.name());
        input.pause();
    }
}
