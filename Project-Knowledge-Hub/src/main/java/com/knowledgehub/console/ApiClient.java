package com.knowledgehub.console;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.knowledgehub.api.dto.ApiErrorResponse;
import com.knowledgehub.api.dto.AuthDtos.ChangePasswordRequest;
import com.knowledgehub.api.dto.AuthDtos.LoginRequest;
import com.knowledgehub.api.dto.AuthDtos.LoginResponse;
import com.knowledgehub.api.dto.AuthDtos.MessageResponse;
import com.knowledgehub.api.dto.AuthDtos.UpdateProfileRequest;
import com.knowledgehub.api.dto.AuthDtos.UserProfileResponse;
import com.knowledgehub.api.dto.AuthDtos.UserSummary;
import com.knowledgehub.api.dto.KnowledgeDtos.AssignOwnerRequest;
import com.knowledgehub.api.dto.KnowledgeDtos.CategoryRequest;
import com.knowledgehub.api.dto.KnowledgeDtos.ChecklistItemRequest;
import com.knowledgehub.api.dto.KnowledgeDtos.ChecklistItemResponse;
import com.knowledgehub.api.dto.KnowledgeDtos.FeedbackReportResponse;
import com.knowledgehub.api.dto.KnowledgeDtos.MergeCategoryRequest;
import com.knowledgehub.api.dto.KnowledgeDtos.ResourceRequest;
import com.knowledgehub.api.dto.KnowledgeDtos.ResourceResponse;
import com.knowledgehub.api.dto.KnowledgeDtos.SubmitReportRequest;
import com.knowledgehub.api.dto.ProjectDtos.AddMemberRequest;
import com.knowledgehub.api.dto.ProjectDtos.AddMemberResponse;
import com.knowledgehub.api.dto.ProjectDtos.ChangeRoleRequest;
import com.knowledgehub.api.dto.ProjectDtos.CreateProjectRequest;
import com.knowledgehub.api.dto.ProjectDtos.MemberResponse;
import com.knowledgehub.api.dto.ProjectDtos.UpdateProjectRequest;
import com.knowledgehub.domain.Category;
import com.knowledgehub.domain.ChecklistItem;
import com.knowledgehub.domain.FeedbackReport;
import com.knowledgehub.domain.MemberProgress;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.Project;
import com.knowledgehub.domain.ReportStatus;
import com.knowledgehub.domain.ReportType;
import com.knowledgehub.domain.ResourceType;
import com.knowledgehub.domain.Role;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * HTTP client communicating with the Project Knowledge Hub Spring Boot REST API.
 */
public class ApiClient {

    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private String jwtToken;

    public ApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public void logout() {
        this.jwtToken = null;
    }

    public LoginResponse login(String email, String password) {
        LoginResponse response = send("POST", "/auth/login", new LoginRequest(email, password),
                new TypeReference<>() {});
        this.jwtToken = response.token();
        return response;
    }

    public List<UserSummary> listAllUsers() {
        return send("GET", "/users", null, new TypeReference<>() {});
    }

    public UserProfileResponse getProfile() {
        return send("GET", "/users/me", null, new TypeReference<>() {});
    }

    public UserProfileResponse updateProfile(String name) {
        return send("PUT", "/users/me", new UpdateProfileRequest(name), new TypeReference<>() {});
    }

    public MessageResponse changePassword(String currentPassword, String newPassword) {
        return send("PUT", "/users/me/password", new ChangePasswordRequest(currentPassword, newPassword),
                new TypeReference<>() {});
    }

    public Project createProject(String name, String description, Integer reviewIntervalDays) {
        return send("POST", "/projects", new CreateProjectRequest(name, description, reviewIntervalDays),
                new TypeReference<>() {});
    }

    public Project getProject(UUID projectId) {
        return send("GET", "/projects/" + projectId, null, new TypeReference<>() {});
    }

    public Project updateProject(UUID projectId, String name, String description, Integer reviewIntervalDays) {
        return send("PUT", "/projects/" + projectId,
                new UpdateProjectRequest(name, description, reviewIntervalDays), new TypeReference<>() {});
    }

    public void deleteProject(UUID projectId) {
        sendVoid("DELETE", "/projects/" + projectId);
    }

    public PageResult<Project> listProjects(int page, int size) {
        return send("GET", "/projects?page=" + page + "&size=" + size, null, new TypeReference<>() {});
    }

    public PageResult<MemberResponse> listMembers(UUID projectId, int page, int size) {
        return send("GET", "/projects/" + projectId + "/members?page=" + page + "&size=" + size,
                null, new TypeReference<>() {});
    }

    public AddMemberResponse addMember(UUID projectId, String name, String email, Role role, String initialPassword) {
        return send("POST", "/projects/" + projectId + "/members",
                new AddMemberRequest(name, email, role, initialPassword), new TypeReference<>() {});
    }

    public void changeMemberRole(UUID projectId, UUID userId, Role role) {
        send("PUT", "/projects/" + projectId + "/members/" + userId, new ChangeRoleRequest(role),
                new TypeReference<MessageResponse>() {});
    }

    public void removeMember(UUID projectId, UUID userId) {
        sendVoid("DELETE", "/projects/" + projectId + "/members/" + userId);
    }

    public PageResult<Category> listCategories(UUID projectId, int page, int size) {
        return send("GET", "/projects/" + projectId + "/categories?page=" + page + "&size=" + size,
                null, new TypeReference<>() {});
    }

    public Category addCategory(UUID projectId, String name) {
        return send("POST", "/projects/" + projectId + "/categories", new CategoryRequest(name),
                new TypeReference<>() {});
    }

    public void renameCategory(UUID projectId, UUID categoryId, String newName) {
        send("PUT", "/projects/" + projectId + "/categories/" + categoryId, new CategoryRequest(newName),
                new TypeReference<MessageResponse>() {});
    }

    public void mergeCategories(UUID projectId, UUID sourceId, UUID targetId) {
        send("POST", "/projects/" + projectId + "/categories/" + sourceId + "/merge",
                new MergeCategoryRequest(targetId), new TypeReference<MessageResponse>() {});
    }

    public void deleteCategory(UUID projectId, UUID categoryId) {
        sendVoid("DELETE", "/projects/" + projectId + "/categories/" + categoryId);
    }

    public PageResult<ResourceResponse> searchResources(
            UUID projectId,
            String keyword,
            UUID categoryId,
            ResourceType type,
            int page,
            int size) {
        StringBuilder path = new StringBuilder("/projects/").append(projectId)
                .append("/resources?page=").append(page).append("&size=").append(size);
        if (keyword != null && !keyword.isBlank()) {
            path.append("&keyword=").append(URLEncoder.encode(keyword, StandardCharsets.UTF_8));
        }
        if (categoryId != null) {
            path.append("&categoryId=").append(categoryId);
        }
        if (type != null) {
            path.append("&type=").append(type.name());
        }
        return send("GET", path.toString(), null, new TypeReference<>() {});
    }

    public PageResult<ResourceResponse> listMyResources(UUID projectId, int page, int size) {
        return send("GET", "/projects/" + projectId + "/resources/mine?page=" + page + "&size=" + size,
                null, new TypeReference<>() {});
    }

    public PageResult<ResourceResponse> listDueForReview(UUID projectId, int page, int size) {
        return send("GET", "/projects/" + projectId + "/resources/due-for-review?page=" + page + "&size=" + size,
                null, new TypeReference<>() {});
    }

    public PageResult<ResourceResponse> listUnownedResources(UUID projectId, int page, int size) {
        return send("GET", "/projects/" + projectId + "/resources/unowned?page=" + page + "&size=" + size,
                null, new TypeReference<>() {});
    }

    public ResourceResponse getResource(UUID projectId, UUID resourceId) {
        return send("GET", "/projects/" + projectId + "/resources/" + resourceId,
                null, new TypeReference<>() {});
    }

    public ResourceResponse addResource(
            UUID projectId,
            UUID categoryId,
            String title,
            String description,
            ResourceType type,
            String link) {
        return send("POST", "/projects/" + projectId + "/resources",
                new ResourceRequest(categoryId, title, description, type, link), new TypeReference<>() {});
    }

    public ResourceResponse updateResource(
            UUID projectId,
            UUID resourceId,
            UUID categoryId,
            String title,
            String description,
            ResourceType type,
            String link) {
        return send("PUT", "/projects/" + projectId + "/resources/" + resourceId,
                new ResourceRequest(categoryId, title, description, type, link), new TypeReference<>() {});
    }

    public void assignOwner(UUID projectId, UUID resourceId, UUID ownerId) {
        send("PUT", "/projects/" + projectId + "/resources/" + resourceId + "/owner",
                new AssignOwnerRequest(ownerId), new TypeReference<MessageResponse>() {});
    }

    public void markReviewed(UUID projectId, UUID resourceId) {
        send("PUT", "/projects/" + projectId + "/resources/" + resourceId + "/review",
                null, new TypeReference<MessageResponse>() {});
    }

    public void deleteResource(UUID projectId, UUID resourceId) {
        sendVoid("DELETE", "/projects/" + projectId + "/resources/" + resourceId);
    }

    public List<ChecklistItemResponse> getChecklist(UUID projectId) {
        return send("GET", "/projects/" + projectId + "/checklist", null, new TypeReference<>() {});
    }

    public ChecklistItem addChecklistItem(UUID projectId, int position, String title, UUID resourceId) {
        return send("POST", "/projects/" + projectId + "/checklist",
                new ChecklistItemRequest(position, title, resourceId), new TypeReference<>() {});
    }

    public ChecklistItem updateChecklistItem(UUID projectId, UUID itemId, int position, String title, UUID resourceId) {
        return send("PUT", "/projects/" + projectId + "/checklist/" + itemId,
                new ChecklistItemRequest(position, title, resourceId), new TypeReference<>() {});
    }

    public void deleteChecklistItem(UUID projectId, UUID itemId) {
        sendVoid("DELETE", "/projects/" + projectId + "/checklist/" + itemId);
    }

    public void markChecklistComplete(UUID projectId, UUID itemId) {
        send("POST", "/projects/" + projectId + "/checklist/" + itemId + "/complete",
                null, new TypeReference<MessageResponse>() {});
    }

    public void unmarkChecklistComplete(UUID projectId, UUID itemId) {
        sendVoid("DELETE", "/projects/" + projectId + "/checklist/" + itemId + "/complete");
    }

    public List<MemberProgress> getTeamProgress(UUID projectId) {
        return send("GET", "/projects/" + projectId + "/checklist/progress", null, new TypeReference<>() {});
    }

    public FeedbackReport submitReport(UUID projectId, UUID resourceId, ReportType type, String message) {
        return send("POST", "/projects/" + projectId + "/reports",
                new SubmitReportRequest(resourceId, type, message), new TypeReference<>() {});
    }

    public PageResult<FeedbackReportResponse> listReports(UUID projectId, ReportStatus status, int page, int size) {
        return send("GET", "/projects/" + projectId + "/reports?status=" + status + "&page=" + page + "&size=" + size,
                null, new TypeReference<>() {});
    }

    public void resolveReport(UUID projectId, UUID reportId) {
        send("PUT", "/projects/" + projectId + "/reports/" + reportId + "/resolve",
                null, new TypeReference<MessageResponse>() {});
    }

    private <T> T send(String method, String path, Object body, TypeReference<T> typeRef) {
        HttpResponse<String> response = execute(method, path, body);
        if (response.statusCode() >= 400) {
            throw parseError(response);
        }
        try {
            return mapper.readValue(response.body(), typeRef);
        } catch (IOException ex) {
            throw new ApiClientException(response.statusCode(), "PARSE_ERROR",
                    "Failed to parse server response: " + ex.getMessage());
        }
    }

    private void sendVoid(String method, String path) {
        HttpResponse<String> response = execute(method, path, null);
        if (response.statusCode() >= 400) {
            throw parseError(response);
        }
    }

    private HttpResponse<String> execute(String method, String path, Object body) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/json");
            if (jwtToken != null) {
                builder.header("Authorization", "Bearer " + jwtToken);
            }
            if (body != null) {
                String json = mapper.writeValueAsString(body);
                builder.header("Content-Type", "application/json");
                builder.method(method, HttpRequest.BodyPublishers.ofString(json));
            } else {
                builder.method(method, HttpRequest.BodyPublishers.noBody());
            }
            return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiClientException(0, "INTERRUPTED", "Request interrupted.");
        } catch (IOException ex) {
            throw new ApiClientException(0, "CONNECTION_ERROR",
                    "Cannot reach REST API at " + baseUrl + ". Is the server running?");
        }
    }

    private ApiClientException parseError(HttpResponse<String> response) {
        try {
            ApiErrorResponse err = mapper.readValue(response.body(), ApiErrorResponse.class);
            return new ApiClientException(err.status(), err.error(), err.message());
        } catch (IOException ex) {
            return new ApiClientException(response.statusCode(), "HTTP_" + response.statusCode(),
                    "Request failed with status " + response.statusCode());
        }
    }
}
