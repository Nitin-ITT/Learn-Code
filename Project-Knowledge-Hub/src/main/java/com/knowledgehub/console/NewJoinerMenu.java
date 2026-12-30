package com.knowledgehub.console;

import com.knowledgehub.api.dto.AuthDtos.UserProjectSummary;
import com.knowledgehub.api.dto.KnowledgeDtos.ChecklistItemResponse;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Console menu for the {@code NEW_JOINER} role.
 */
public class NewJoinerMenu {

    private final ApiClient api;
    private final ConsoleInput input;
    private final ConsoleActions actions;

    public NewJoinerMenu(ApiClient api, ConsoleInput input, ConsoleActions actions) {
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
            System.out.println("1. My onboarding checklist");
            System.out.println("2. Browse categories");
            System.out.println("3. Search resources");
            System.out.println("4. Report outdated or missing information");
            System.out.println("5. Profile & Account");
            System.out.println("6. Switch project");
            System.out.println("7. Logout");

            int choice = input.readInt("\nChoose option: ", 1, 7);
            try {
                switch (choice) {
                    case 1 -> handleChecklist(project.projectId());
                    case 2 -> actions.browseCategories(project.projectId());
                    case 3 -> actions.searchResources(project.projectId());
                    case 4 -> actions.submitFeedbackReport(project.projectId());
                    case 5 -> actions.accountMenuFlow();
                    case 6 -> {
                        return true;
                    }
                    case 7 -> {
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

    private void handleChecklist(UUID projectId) {
        while (true) {
            input.printPageHeader("My Onboarding Checklist");
            List<ChecklistItemResponse> items = api.getChecklist(projectId);
            if (items.isEmpty()) {
                System.out.println("No onboarding checklist items yet.");
                input.pause();
                return;
            }
            int done = (int) items.stream().filter(ChecklistItemResponse::completed).count();
            System.out.println("Progress: " + input.progressBar(done, items.size()));

            Optional<ChecklistItemResponse> picked = input.pickFromList(
                    "Select a task:",
                    items,
                    item -> String.format("[%s] #%d %s",
                            item.completed() ? "DONE" : "TODO", item.position(), item.title())
            );
            if (picked.isEmpty()) {
                return;
            }
            handleTaskActions(projectId, picked.get());
        }
    }

    private void handleTaskActions(UUID projectId, ChecklistItemResponse task) {
        while (true) {
            input.printPageHeader("Task #" + task.position() + ": " + task.title());
            System.out.println("Status: " + (task.completed() ? "COMPLETED" : "PENDING"));
            if (task.resourceId() != null) {
                System.out.println("Linked Resource: " + task.resourceTitle());
                System.out.println("\n1. View linked resource");
                System.out.println(task.completed() ? "2. Uncheck (mark incomplete)" : "2. Mark as completed");
                System.out.println("0. Back");
                int choice = input.readInt("Choice: ", 0, 2);
                if (choice == 0) {
                    return;
                }
                if (choice == 1) {
                    actions.printResourceDetails(api.getResource(projectId, task.resourceId()));
                    input.pause();
                    continue;
                }
                toggleTaskCompletion(projectId, task);
                return;
            } else {
                System.out.println("\n" + (task.completed() ? "1. Uncheck (mark incomplete)" : "1. Mark as completed"));
                System.out.println("0. Back");
                int choice = input.readInt("Choice: ", 0, 1);
                if (choice == 0) {
                    return;
                }
                toggleTaskCompletion(projectId, task);
                return;
            }
        }
    }

    private void toggleTaskCompletion(UUID projectId, ChecklistItemResponse task) {
        if (task.completed()) {
            api.unmarkChecklistComplete(projectId, task.id());
            System.out.println("\n[OK] Task marked as incomplete.");
        } else {
            api.markChecklistComplete(projectId, task.id());
            System.out.println("\n[OK] Task marked as completed!");
        }
        input.pause();
    }
}
