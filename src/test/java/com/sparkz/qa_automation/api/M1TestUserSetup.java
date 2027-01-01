package com.sparkz.qa_automation.api;

import com.sparkz.qa_automation.api.endpoints.M1Endpoints;
import com.sparkz.qa_automation.config.TestConfig;
import io.restassured.response.Response;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class M1TestUserSetup {

    @Autowired
    private ApiClient apiClient;

    public TestUser ensureInactiveClientRegistered(String adminToken) {
        String username = TestConfig.getInactiveClientUsername();
        String password = TestConfig.getInactiveClientPassword();
        Response response = apiClient.registerClient(Map.of(
                "fullName", "M1 Inactive",
                "email", username + "@qatraining.local",
                "username", username,
                "password", password,
                "confirmPassword", password));
        if (response.statusCode() != 200 && response.statusCode() != 201 && response.statusCode() != 409) {
            throw new IllegalStateException("Failed to register inactive test client '" + username
                    + "': HTTP " + response.statusCode() + " - " + response.asString());
        }

        Map<String, Object> registered = findUserByUsername(adminToken, username);
        if (registered == null) {
            throw new IllegalStateException("Registration API did not create or find inactive test client '" + username
                    + "': HTTP " + response.statusCode() + " - " + response.asString());
        }
        return toTestUser(registered);
    }

    public TestUser ensureInactiveClientActive(String adminToken) {
        return ensureStatus(adminToken, "ACTIVE");
    }

    public TestUser ensureInactiveClientInactive(String adminToken, long expectedUserId) {
        TestUser user = requireInactiveClient(adminToken);
        if (user.id() != expectedUserId) {
            throw new IllegalStateException("Inactive test client ID changed: expected "
                    + expectedUserId + " but found " + user.id());
        }
        return ensureStatus(adminToken, expectedUserId, user.status(), "INACTIVE");
    }

    private TestUser ensureStatus(String adminToken, String targetStatus) {
        TestUser user = requireInactiveClient(adminToken);
        return ensureStatus(adminToken, user.id(), user.status(), targetStatus);
    }

    private TestUser ensureStatus(String adminToken, long userId, String currentStatus, String targetStatus) {
        if (targetStatus.equalsIgnoreCase(currentStatus)) {
            return new TestUser(userId, currentStatus);
        }
        String expectedCurrentStatus = "ACTIVE".equals(targetStatus) ? "INACTIVE" : "ACTIVE";
        if (!expectedCurrentStatus.equalsIgnoreCase(currentStatus)) {
            throw new IllegalStateException("Cannot set inactive test client " + userId + " to " + targetStatus
                    + " from unexpected status '" + currentStatus + "'");
        }

        Response response = "ACTIVE".equals(targetStatus)
                ? apiClient.activateUser(adminToken, userId)
                : apiClient.deactivateUser(adminToken, userId);
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Failed to set inactive test client " + userId + " to " + targetStatus
                    + ": HTTP " + response.statusCode() + " - " + response.asString());
        }

        TestUser updated = requireInactiveClient(adminToken);
        if (!targetStatus.equalsIgnoreCase(updated.status())) {
            throw new IllegalStateException("Inactive test client " + userId + " status did not change to "
                    + targetStatus + "; found '" + updated.status() + "'");
        }
        return updated;
    }

    private TestUser requireInactiveClient(String adminToken) {
        String username = TestConfig.getInactiveClientUsername();
        Map<String, Object> user = findUserByUsername(adminToken, username);
        if (user == null) {
            throw new IllegalStateException("Expected user '" + username + "' to exist in " + M1Endpoints.ADMIN_USERS);
        }
        return toTestUser(user);
    }

    private TestUser toTestUser(Map<String, Object> user) {
        return new TestUser(toLong(user.get("id")), String.valueOf(user.get("status")));
    }

    private Map<String, Object> findUserByUsername(String adminToken, String username) {
        String path = M1Endpoints.ADMIN_USERS + "?size=100&search=" + username;
        Response response = apiClient.get(path, adminToken);
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Failed to GET " + path + ": HTTP "
                    + response.statusCode() + " - " + response.asString());
        }
        List<Map<String, Object>> users = response.jsonPath().getList("data.content");
        if (users == null) {
            users = response.jsonPath().getList("data");
        }
        if (users != null) {
            for (Map<String, Object> user : users) {
                if (username.equalsIgnoreCase(String.valueOf(user.get("username")))) {
                    return user;
                }
            }
        }
        return null;
    }

    private long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(String.valueOf(value));
    }

    public record TestUser(long id, String status) {
    }
}
