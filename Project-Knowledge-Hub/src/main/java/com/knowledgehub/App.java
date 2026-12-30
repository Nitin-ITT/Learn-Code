package com.knowledgehub;

import com.knowledgehub.console.ConsoleApp;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.Arrays;

/**
 * Application entry point for Project Knowledge Hub.
 * Starts the Spring Boot REST API server by default, or launches the interactive console client
 * when invoked with {@code --console}.
 */
@SpringBootApplication
public class App {

    public static void main(String[] args) {
        if (Arrays.asList(args).contains("--console")) {
            ConsoleApp.main(args);
            return;
        }
        SpringApplication.run(App.class, args);
    }
}
