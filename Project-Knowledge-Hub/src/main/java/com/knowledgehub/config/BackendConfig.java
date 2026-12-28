package com.knowledgehub.config;

import com.knowledgehub.repository.CategoryRepository;
import com.knowledgehub.repository.ChecklistRepository;
import com.knowledgehub.repository.FeedbackReportRepository;
import com.knowledgehub.repository.ProjectMemberRepository;
import com.knowledgehub.repository.ProjectRepository;
import com.knowledgehub.repository.ResourceRepository;
import com.knowledgehub.repository.TransactionManager;
import com.knowledgehub.repository.UserRepository;
import com.knowledgehub.repository.jdbc.JdbcCategoryRepository;
import com.knowledgehub.repository.jdbc.JdbcChecklistRepository;
import com.knowledgehub.repository.jdbc.JdbcFeedbackReportRepository;
import com.knowledgehub.repository.jdbc.JdbcProjectMemberRepository;
import com.knowledgehub.repository.jdbc.JdbcProjectRepository;
import com.knowledgehub.repository.jdbc.JdbcResourceRepository;
import com.knowledgehub.repository.jdbc.JdbcUserRepository;
import com.knowledgehub.service.AccessControl;
import com.knowledgehub.service.AuthService;
import com.knowledgehub.service.CategoryService;
import com.knowledgehub.service.ChecklistService;
import com.knowledgehub.service.FeedbackService;
import com.knowledgehub.service.PasswordHasher;
import com.knowledgehub.service.ProjectService;
import com.knowledgehub.service.ResourceService;
import com.knowledgehub.service.UserService;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring configuration wiring existing repositories and services into the Spring Boot application context.
 */
@Configuration
public class BackendConfig {

    @Bean
    public AppConfig appConfig() {
        return AppConfig.load();
    }

    @Bean(destroyMethod = "close")
    public HikariDataSource dataSource(AppConfig config) {
        return DataSourceFactory.createAndMigrate(config);
    }

    @Bean
    public TransactionManager transactionManager(HikariDataSource dataSource) {
        return new TransactionManager(dataSource);
    }

    @Bean
    public UserRepository userRepository(TransactionManager txManager) {
        return new JdbcUserRepository(txManager);
    }

    @Bean
    public ProjectRepository projectRepository(TransactionManager txManager) {
        return new JdbcProjectRepository(txManager);
    }

    @Bean
    public ProjectMemberRepository projectMemberRepository(TransactionManager txManager) {
        return new JdbcProjectMemberRepository(txManager);
    }

    @Bean
    public CategoryRepository categoryRepository(TransactionManager txManager) {
        return new JdbcCategoryRepository(txManager);
    }

    @Bean
    public ResourceRepository resourceRepository(TransactionManager txManager) {
        return new JdbcResourceRepository(txManager);
    }

    @Bean
    public ChecklistRepository checklistRepository(TransactionManager txManager) {
        return new JdbcChecklistRepository(txManager);
    }

    @Bean
    public FeedbackReportRepository feedbackReportRepository(TransactionManager txManager) {
        return new JdbcFeedbackReportRepository(txManager);
    }

    @Bean
    public PasswordHasher passwordHasher() {
        return new PasswordHasher();
    }

    @Bean
    public AccessControl accessControl(ProjectMemberRepository memberRepository) {
        return new AccessControl(memberRepository);
    }

    @Bean
    public AuthService authService(UserRepository userRepository, PasswordHasher hasher, AppConfig config) {
        return new AuthService(userRepository, hasher, config.getMinPasswordLength());
    }

    @Bean
    public UserService userService(
            UserRepository userRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository memberRepository,
            TransactionManager txManager,
            AccessControl accessControl,
            PasswordHasher passwordHasher,
            AuthService authService) {
        return new UserService(
                userRepository,
                projectRepository,
                memberRepository,
                txManager,
                accessControl,
                passwordHasher,
                authService
        );
    }

    @Bean
    public ProjectService projectService(
            ProjectRepository projectRepository,
            ProjectMemberRepository memberRepository,
            TransactionManager txManager,
            AccessControl accessControl,
            AppConfig config) {
        return new ProjectService(
                projectRepository,
                memberRepository,
                txManager,
                accessControl,
                config.getDefaultReviewIntervalDays()
        );
    }

    @Bean
    public CategoryService categoryService(
            CategoryRepository categoryRepository,
            ResourceRepository resourceRepository,
            TransactionManager txManager,
            AccessControl accessControl) {
        return new CategoryService(categoryRepository, resourceRepository, txManager, accessControl);
    }

    @Bean
    public ResourceService resourceService(
            ResourceRepository resourceRepository,
            CategoryRepository categoryRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository memberRepository,
            AccessControl accessControl) {
        return new ResourceService(
                resourceRepository,
                categoryRepository,
                projectRepository,
                memberRepository,
                accessControl
        );
    }

    @Bean
    public ChecklistService checklistService(
            ChecklistRepository checklistRepository,
            ResourceRepository resourceRepository,
            ProjectMemberRepository memberRepository,
            UserRepository userRepository,
            AccessControl accessControl) {
        return new ChecklistService(
                checklistRepository, resourceRepository, memberRepository, userRepository, accessControl);
    }

    @Bean
    public FeedbackService feedbackService(
            FeedbackReportRepository reportRepository,
            ResourceRepository resourceRepository,
            TransactionManager txManager,
            AccessControl accessControl) {
        return new FeedbackService(reportRepository, resourceRepository, txManager, accessControl);
    }

    @Bean
    public CommandLineRunner adminBootstrapRunner(
            UserRepository userRepository,
            PasswordHasher passwordHasher,
            AppConfig config) {
        return args -> new AdminBootstrap(userRepository, passwordHasher, config).ensureInitialAdminExists();
    }
}
