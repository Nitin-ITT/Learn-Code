package com.knowledgehub.console;

import com.knowledgehub.domain.Role;

import java.io.Console;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.function.Function;

/**
 * Console I/O helper for reading menu choices, hidden passwords, and numbered selections.
 */
public class ConsoleInput {

    private final Scanner scanner;

    public ConsoleInput(Scanner scanner) {
        this.scanner = scanner;
    }

    public String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    public String readRequired(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isBlank()) {
                return value;
            }
            System.out.println("Value cannot be empty. Please try again.");
        }
    }

    public String readPassword(String prompt) {
        Console console = System.console();
        if (console != null) {
            char[] chars = console.readPassword("%s", prompt);
            return chars == null ? "" : new String(chars);
        }
        return readLine(prompt);
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            String raw = readLine(prompt);
            try {
                int value = Integer.parseInt(raw);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // Re-prompt below
            }
            System.out.printf("Please enter a number between %d and %d.%n", min, max);
        }
    }

    public Integer readOptionalInt(String prompt) {
        String raw = readLine(prompt);
        if (raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            System.out.println("Invalid number; using default.");
            return null;
        }
    }

    public Role readRole(boolean allowAdmin) {
        System.out.println("Select role:");
        System.out.println("1. New Joiner");
        System.out.println("2. Knowledge Owner");
        if (allowAdmin) {
            System.out.println("3. Administrator");
        }
        int choice = readInt("Choice: ", 1, allowAdmin ? 3 : 2);
        return switch (choice) {
            case 1 -> Role.NEW_JOINER;
            case 2 -> Role.KNOWLEDGE_OWNER;
            default -> Role.ADMIN;
        };
    }

    /**
     * Displays a numbered list and returns the chosen element, or empty if the user chooses 0 (Cancel).
     */
    public <T> Optional<T> pickFromList(String title, List<T> items, Function<T, String> labelFn) {
        if (items.isEmpty()) {
            System.out.println("No items found.");
            return Optional.empty();
        }
        System.out.println("\n" + title);
        for (int i = 0; i < items.size(); i++) {
            System.out.printf("%d. %s%n", i + 1, labelFn.apply(items.get(i)));
        }
        System.out.println("0. Back / Cancel");
        int choice = readInt("Select number: ", 0, items.size());
        if (choice == 0) {
            return Optional.empty();
        }
        return Optional.of(items.get(choice - 1));
    }

    public void printPageHeader(String title) {
        String bar = "+" + "-".repeat(54) + "+";
        System.out.println("\n" + bar);
        System.out.printf("| %-52s |%n", title);
        System.out.println(bar);
    }

    public void printSection(String title) {
        System.out.println("\n--- " + title + " ---");
    }

    public String progressBar(int completed, int total) {
        int pct = total == 0 ? 0 : (int) Math.round((completed * 100.0) / total);
        int width = 20;
        int filled = total == 0 ? 0 : (int) Math.round((pct / 100.0) * width);
        String bar = "#".repeat(filled) + "-".repeat(width - filled);
        return String.format("[%s] %d%% (%d/%d)", bar, pct, completed, total);
    }

    public boolean confirm(String prompt) {
        String raw = readLine(prompt + " (y/N): ");
        return "y".equalsIgnoreCase(raw) || "yes".equalsIgnoreCase(raw);
    }

    public void pause() {
        System.out.print("\nPress Enter to continue...");
        scanner.nextLine();
    }
}
