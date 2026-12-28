package com.knowledgehub.console;

import com.knowledgehub.api.dto.AuthDtos.LoginResponse;
import com.knowledgehub.api.dto.AuthDtos.UserProfileResponse;
import com.knowledgehub.api.dto.AuthDtos.UserProjectSummary;
import com.knowledgehub.config.AppConfig;
import com.knowledgehub.domain.Project;
import com.knowledgehub.domain.Role;

import java.util.Optional;
import java.util.Scanner;

/**
 * Interactive console client that communicates with the Spring Boot REST API.
 */
public final class ConsoleApp {

    private ConsoleApp() {
    }

    public static void main(String[] args) {
        AppConfig config = AppConfig.load();
        ApiClient api = new ApiClient(config.getApiBaseUrl());
        ConsoleInput input = new ConsoleInput(new Scanner(System.in));
        ConsoleActions actions = new ConsoleActions(api, input);
        NewJoinerMenu joinerMenu = new NewJoinerMenu(api, input, actions);
        KnowledgeOwnerMenu ownerMenu = new KnowledgeOwnerMenu(api, input, actions);
        AdminMenu adminMenu = new AdminMenu(api, input, actions);

        System.out.println("========================================");
        System.out.println("   Project Knowledge Hub (REST Client)  ");
        System.out.println("========================================");

        while (true) {
            input.printPageHeader("Start Menu");
            System.out.println("1. Login\n2. Exit");
            int startChoice = input.readInt("Choose option: ", 1, 2);
            if (startChoice == 2) {
                System.out.println("Goodbye!");
                return;
            }
            if (!handleLogin(api, input, actions)) {
                input.pause();
                continue;
            }
            runSessionLoop(api, input, joinerMenu, ownerMenu, adminMenu);
            api.logout();
            System.out.println("\n[OK] Logged out.");
        }
    }

    private static boolean handleLogin(ApiClient api, ConsoleInput input, ConsoleActions actions) {
        String email = input.readRequired("Email: ");
        String password = input.readPassword("Password: ");
        try {
            LoginResponse login = api.login(email, password);
            System.out.printf("Welcome, %s!%n", login.name());
            if (login.mustChangePassword()) {
                System.out.println("You must change your initial password before continuing.");
                while (true) {
                    try {
                        actions.changePasswordFlow();
                        break;
                    } catch (ApiClientException ex) {
                        System.out.println("Error: " + ex.getMessage());
                    }
                }
            }
            return true;
        } catch (ApiClientException ex) {
            System.out.println("Login failed: " + ex.getMessage());
            return false;
        }
    }

    private static void runSessionLoop(
            ApiClient api,
            ConsoleInput input,
            NewJoinerMenu joinerMenu,
            KnowledgeOwnerMenu ownerMenu,
            AdminMenu adminMenu) {
        while (true) {
            UserProfileResponse profile = api.getProfile();
            input.printPageHeader("Project Selection (" + profile.name() + ")");
            if (profile.projects().isEmpty()) {
                System.out.println("\nYou do not belong to any projects yet.");
                if ("y".equalsIgnoreCase(input.readLine("Create a new project now? (Y/n): "))) {
                    try {
                        Project created = adminMenu.createProject();
                        UserProjectSummary summary = new UserProjectSummary(
                                created.id(), created.name(), Role.ADMIN);
                        if (!adminMenu.run(summary)) {
                            return;
                        }
                        continue;
                    } catch (ApiClientException ex) {
                        System.out.println("Error: " + ex.getMessage());
                        return;
                    }
                }
                return;
            }

            Optional<UserProjectSummary> picked = input.pickFromList(
                    "Select a project:",
                    profile.projects(),
                    p -> p.projectName() + " [" + p.role() + "]"
            );
            if (picked.isEmpty()) {
                return;
            }

            UserProjectSummary selected = picked.get();
            boolean switchProject = switch (selected.role()) {
                case NEW_JOINER -> joinerMenu.run(selected);
                case KNOWLEDGE_OWNER -> ownerMenu.run(selected);
                case ADMIN -> adminMenu.run(selected);
            };
            if (!switchProject) {
                return;
            }
        }
    }
}
