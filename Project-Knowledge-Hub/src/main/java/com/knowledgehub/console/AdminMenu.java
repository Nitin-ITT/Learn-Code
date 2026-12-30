package com.knowledgehub.console;

import com.knowledgehub.api.dto.AuthDtos.UserProjectSummary;
import com.knowledgehub.api.dto.KnowledgeDtos.ChecklistItemResponse;
import com.knowledgehub.api.dto.KnowledgeDtos.ResourceResponse;
import com.knowledgehub.api.dto.ProjectDtos.MemberResponse;
import com.knowledgehub.domain.Category;
import com.knowledgehub.domain.Project;
import com.knowledgehub.domain.Role;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Console menu for the {@code ADMIN} role.
 */
public class AdminMenu {

    private final ApiClient api;
    private final ConsoleInput input;
    private final ConsoleActions actions;

    public AdminMenu(ApiClient api, ConsoleInput input, ConsoleActions actions) {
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
            System.out.println("1.  Manage members (add, remove, change role)");
            System.out.println("2.  Manage categories (add, rename, merge, delete)");
            System.out.println("3.  Manage resources and ownership");
            System.out.println("4.  Manage onboarding checklist");
            System.out.println("5.  Team onboarding progress");
            System.out.println("6.  Reports (Open & Past)");
            System.out.println("7.  Manage projects (create, update, delete)");
            System.out.println("8.  Browse and search all resources");
            System.out.println("9.  Profile & Account");
            System.out.println("10. Switch project");
            System.out.println("11. Logout");

            int choice = input.readInt("\nChoose option: ", 1, 11);
            try {
                switch (choice) {
                    case 1 -> manageMembers(project.projectId());
                    case 2 -> manageCategories(project.projectId());
                    case 3 -> manageResources(project.projectId());
                    case 4 -> manageChecklist(project.projectId());
                    case 5 -> actions.teamProgressFlow(project.projectId());
                    case 6 -> actions.reportsMenuFlow(project.projectId());
                    case 7 -> {
                        if (manageProjects(project.projectId())) {
                            return true;
                        }
                    }
                    case 8 -> actions.searchResources(project.projectId());
                    case 9 -> actions.accountMenuFlow();
                    case 10 -> {
                        return true;
                    }
                    case 11 -> {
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

    private void manageMembers(UUID projectId) {
        input.printPageHeader("Manage Members");
        System.out.println("1. List members\n2. Add member\n3. Change role\n4. Remove member\n0. Back");
        int choice = input.readInt("Choice: ", 0, 4);
        switch (choice) {
            case 1 -> {
                input.printSection("Project Members");
                List<MemberResponse> members = api.listMembers(projectId, 0, 50).items();
                members.forEach(m -> System.out.printf("- %s (%s) [%s]%n", m.name(), m.email(), m.role()));
                input.pause();
            }
            case 2 -> actions.addMemberFlow(projectId, true);
            case 3 -> {
                List<MemberResponse> members = api.listMembers(projectId, 0, 50).items();
                input.pickFromList("Select member:", members, m -> m.name() + " [" + m.role() + "]")
                        .ifPresent(m -> {
                            Role newRole = input.readRole(true);
                            api.changeMemberRole(projectId, m.userId(), newRole);
                            System.out.println("\n[OK] Role updated.");
                            input.pause();
                        });
            }
            case 4 -> {
                List<MemberResponse> members = api.listMembers(projectId, 0, 50).items();
                input.pickFromList("Select member to remove:", members, m -> m.name() + " [" + m.role() + "]")
                        .ifPresent(m -> {
                            if (input.confirm("Remove " + m.name() + " from this project?")) {
                                api.removeMember(projectId, m.userId());
                                System.out.println("\n[OK] Member removed.");
                                input.pause();
                            }
                        });
            }
            default -> {
            }
        }
    }

    private void manageCategories(UUID projectId) {
        input.printPageHeader("Manage Categories");
        System.out.println("1. Add\n2. Rename\n3. Merge (move all resources into target & delete source)"
                + "\n4. Delete\n0. Back");
        int choice = input.readInt("Choice: ", 0, 4);
        switch (choice) {
            case 1 -> {
                String name = input.readRequired("Category name: ");
                api.addCategory(projectId, name);
                System.out.println("\n[OK] Category created.");
                input.pause();
            }
            case 2 -> actions.pickRequiredCategory(projectId, "Select category to rename:")
                    .ifPresent(cat -> {
                        String newName = input.readRequired("New name: ");
                        api.renameCategory(projectId, cat.id(), newName);
                        System.out.println("\n[OK] Category renamed.");
                        input.pause();
                    });
            case 3 -> {
                Optional<Category> src = actions.pickRequiredCategory(projectId, "Source category (will be deleted):");
                if (src.isEmpty()) {
                    return;
                }
                Optional<Category> tgt = actions.pickRequiredCategory(projectId, "Target category (will keep items):");
                if (tgt.isEmpty()) {
                    return;
                }
                if (input.confirm("Merge '" + src.get().name() + "' into '" + tgt.get().name() + "'?")) {
                    api.mergeCategories(projectId, src.get().id(), tgt.get().id());
                    System.out.println("\n[OK] Categories merged.");
                    input.pause();
                }
            }
            case 4 -> actions.pickRequiredCategory(projectId, "Select category to delete:")
                    .ifPresent(cat -> {
                        if (input.confirm("Delete category '" + cat.name() + "'?")) {
                            api.deleteCategory(projectId, cat.id());
                            System.out.println("\n[OK] Category deleted.");
                            input.pause();
                        }
                    });
            default -> {
            }
        }
    }

    private void manageResources(UUID projectId) {
        input.printPageHeader("Manage Resources & Ownership");
        System.out.println("1. Assign/reassign owner\n2. Update resource\n3. Delete resource\n0. Back");
        int choice = input.readInt("Choice: ", 0, 3);
        if (choice == 0) {
            return;
        }
        List<ResourceResponse> resources = api.searchResources(projectId, null, null, null, 0, 50).items();
        Optional<ResourceResponse> picked = input.pickFromList("Select resource:", resources,
                r -> r.title() + " (Owner: " + r.ownerName() + ")");
        if (picked.isEmpty()) {
            return;
        }
        if (choice == 1) {
            List<MemberResponse> owners = api.listMembers(projectId, 0, 50).items().stream()
                    .filter(m -> m.role() != Role.NEW_JOINER)
                    .toList();
            input.pickFromList("Select new owner:", owners, m -> m.name() + " [" + m.role() + "]")
                    .ifPresent(owner -> {
                        api.assignOwner(projectId, picked.get().id(), owner.userId());
                        System.out.println("\n[OK] Owner assigned.");
                        input.pause();
                    });
        } else if (choice == 2) {
            actions.updateResourceFlow(projectId, picked.get());
            input.pause();
        } else if (input.confirm("Delete resource '" + picked.get().title() + "'?")) {
            api.deleteResource(projectId, picked.get().id());
            System.out.println("\n[OK] Resource deleted.");
            input.pause();
        }
    }

    private void manageChecklist(UUID projectId) {
        input.printPageHeader("Manage Onboarding Checklist");
        System.out.println("1. View checklist\n2. Add task\n3. Edit / reorder task\n4. Delete task\n0. Back");
        int choice = input.readInt("Choice: ", 0, 4);
        switch (choice) {
            case 1 -> {
                List<ChecklistItemResponse> items = api.getChecklist(projectId);
                if (items.isEmpty()) {
                    System.out.println("No checklist tasks yet.");
                } else {
                    items.forEach(i -> {
                        String linked = i.resourceTitle() != null ? " -> " + i.resourceTitle() : "";
                        System.out.printf("#%d %s%s%n", i.position(), i.title(), linked);
                    });
                }
                input.pause();
            }
            case 2 -> {
                int pos = input.readInt("Position (1+): ", 1, 1000);
                String title = input.readRequired("Task title: ");
                UUID resourceId = pickOptionalResource(projectId);
                api.addChecklistItem(projectId, pos, title, resourceId);
                System.out.println("\n[OK] Checklist task added.");
                input.pause();
            }
            case 3 -> {
                List<ChecklistItemResponse> items = api.getChecklist(projectId);
                input.pickFromList("Select task to edit:", items, i -> "#" + i.position() + " " + i.title())
                        .ifPresent(item -> {
                            Integer newPos = input.readOptionalInt(
                                    "Position [" + item.position() + "] (Enter to keep): ");
                            int pos = newPos != null ? newPos : item.position();
                            String titleInput = input.readLine("Title [" + item.title() + "] (Enter to keep): ");
                            String title = titleInput.isBlank() ? item.title() : titleInput;
                            UUID resourceId = item.resourceId();
                            if (input.confirm("Change linked resource?")) {
                                resourceId = pickOptionalResource(projectId);
                            }
                            api.updateChecklistItem(projectId, item.id(), pos, title, resourceId);
                            System.out.println("\n[OK] Checklist task updated.");
                            input.pause();
                        });
            }
            case 4 -> {
                List<ChecklistItemResponse> items = api.getChecklist(projectId);
                input.pickFromList("Select task to delete:", items, i -> "#" + i.position() + " " + i.title())
                        .ifPresent(item -> {
                            if (input.confirm("Delete task '" + item.title() + "'?")) {
                                api.deleteChecklistItem(projectId, item.id());
                                System.out.println("\n[OK] Checklist task deleted.");
                                input.pause();
                            }
                        });
            }
            default -> {
            }
        }
    }

    private boolean manageProjects(UUID projectId) {
        input.printPageHeader("Manage Projects");
        System.out.println("1. Create new project\n2. Update current project\n3. Delete current project\n0. Back");
        int choice = input.readInt("Choice: ", 0, 3);
        switch (choice) {
            case 1 -> {
                createProject();
                input.pause();
            }
            case 2 -> {
                Project current = api.getProject(projectId);
                String nameInput = input.readLine("Name [" + current.name() + "] (Enter to keep): ");
                String name = nameInput.isBlank() ? current.name() : nameInput;
                String currentDesc = current.description() == null ? "" : current.description();
                String descInput = input.readLine("Description [" + currentDesc + "] (Enter to keep): ");
                String desc = descInput.isBlank() ? currentDesc : descInput;
                Integer intervalInput = input.readOptionalInt(
                        "Review interval days [" + current.reviewIntervalDays() + "] (Enter to keep): ");
                int interval = intervalInput != null ? intervalInput : current.reviewIntervalDays();
                Project updated = api.updateProject(projectId, name, desc, interval);
                System.out.println("\n[OK] Project updated: " + updated.name());
                input.pause();
            }
            case 3 -> {
                if (input.confirm("Are you sure you want to PERMANENTLY delete this project?")) {
                    api.deleteProject(projectId);
                    System.out.println("\n[OK] Project deleted.");
                    input.pause();
                    return true;
                }
            }
            default -> {
            }
        }
        return false;
    }

    private UUID pickOptionalResource(UUID projectId) {
        if (!input.confirm("Link a resource?")) {
            return null;
        }
        List<ResourceResponse> resources = api.searchResources(projectId, null, null, null, 0, 50).items();
        return input.pickFromList("Select resource:", resources, ResourceResponse::title)
                .map(ResourceResponse::id)
                .orElse(null);
    }

    public Project createProject() {
        input.printPageHeader("Create New Project");
        String name = input.readRequired("Project name: ");
        String desc = input.readLine("Description: ");
        Integer interval = input.readOptionalInt("Review interval days (Enter for default 90): ");
        Project created = api.createProject(name, desc, interval);
        System.out.println("\n[OK] Project created: " + created.name());
        return created;
    }
}
