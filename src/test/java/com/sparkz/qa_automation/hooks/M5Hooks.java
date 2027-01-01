package com.sparkz.qa_automation.hooks;

import com.sparkz.qa_automation.api.ApiClient;
import com.sparkz.qa_automation.api.endpoints.M1Endpoints;
import com.sparkz.qa_automation.context.TestContext;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sets up the preconditions of the M5 scenarios that need existing data.
 */
public class M5Hooks {

    private static final String INACTIVE_USERNAME = "m5_inactive";
    private static final String ADMIN_CATEGORY_BY_ID = M1Endpoints.ADMIN_CATEGORIES + "/{id}";

    @Autowired
    private TestContext context;

    @Autowired
    private ApiClient apiClient;

    /** Categories created for this scenario, sub-category first so they can be deleted in order. */
    private final List<Long> tempCategoryIds = new ArrayList<>();

    /** M5_API_11 / M5_UI_11: Client m5_inactive is registered and then deactivated. */
    @Before("@M5_API_11 or @M5_UI_11")
    public void ensureInactiveClient() {
        String adminToken = apiClient.loginAsAdmin();
        Map<String, Object> user = findInactiveClient(adminToken);
        if (user == null) {
            Response response = apiClient.post(M1Endpoints.CLIENT_REGISTER, Map.of(
                    "fullName", "Inactive Client",
                    "email", INACTIVE_USERNAME + "@test.com",
                    "username", INACTIVE_USERNAME,
                    "password", "Secret@123",
                    "confirmPassword", "Secret@123"), null);
            requireStatus(response, 201, "register " + INACTIVE_USERNAME);
            user = findInactiveClient(adminToken);
            if (user == null) {
                throw new IllegalStateException(INACTIVE_USERNAME + " was registered but is not in the user list");
            }
        }
        if (!"INACTIVE".equals(user.get("status"))) {
            long userId = ((Number) user.get("id")).longValue();
            requireStatus(apiClient.deactivateUser(adminToken, userId), 200, "deactivate " + INACTIVE_USERNAME);
        }
    }

    /** The Plant Catalog can only be recognised as loaded when it lists at least one plant. */
    @Before("@M5_UI_03 or @M5_UI_15 or @REG-BUG-03")
    public void ensureCatalogHasPlant() {
        String adminToken = apiClient.loginAsAdmin();
        Response plants = apiClient.get(M1Endpoints.ADMIN_PLANTS, adminToken);
        requireStatus(plants, 200, "list plants");
        if (plants.jsonPath().getInt("data.totalElements") > 0) {
            return;
        }
        Response categories = apiClient.get(M1Endpoints.ADMIN_CATEGORIES + "?size=100", adminToken);
        requireStatus(categories, 200, "list categories");
        List<Map<String, Object>> existing = categories.jsonPath().getList("data.content");
        if (existing.stream().allMatch(category -> category.get("parentId") == null)) {
            String suffix = String.valueOf(System.currentTimeMillis() % 100000);
            long mainId = createCategory(adminToken, "M5M" + suffix, null);
            createCategory(adminToken, "M5S" + suffix, mainId);
        }
        // Temporary plants are deleted by Hooks.cleanupTempPlants.
        apiClient.ensureMinimumPlants(adminToken, 1, context.getTempPlantIds());
    }

    /** Runs after Hooks.cleanupTempPlants (order 2): a category that has plants cannot be deleted. */
    @After(value = "@M5", order = 0)
    public void cleanupTempCategories() {
        if (tempCategoryIds.isEmpty()) {
            return;
        }
        String adminToken = apiClient.loginAsAdmin();
        for (Long categoryId : tempCategoryIds) {
            RestAssured.given()
                    .spec(apiClient.authorizedRequest(adminToken))
                    .pathParam("id", categoryId)
                    .when()
                    .delete(ADMIN_CATEGORY_BY_ID);
        }
        tempCategoryIds.clear();
    }

    private Map<String, Object> findInactiveClient(String adminToken) {
        Response response = apiClient.get(
                M1Endpoints.ADMIN_USERS + "?size=100&search=" + INACTIVE_USERNAME, adminToken);
        requireStatus(response, 200, "search users");
        List<Map<String, Object>> users = response.jsonPath().getList("data.content");
        return users.stream()
                .filter(user -> INACTIVE_USERNAME.equalsIgnoreCase(String.valueOf(user.get("username"))))
                .findFirst()
                .orElse(null);
    }

    private long createCategory(String adminToken, String name, Long parentId) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);
        Response response = apiClient.post(M1Endpoints.ADMIN_CATEGORIES, body, adminToken);
        requireStatus(response, 201, "create category " + name);
        long id = response.jsonPath().getLong("data.id");
        tempCategoryIds.add(0, id);
        return id;
    }

    private void requireStatus(Response response, int expected, String action) {
        if (response.statusCode() != expected) {
            throw new IllegalStateException("M5 setup failed to " + action + ": HTTP "
                    + response.statusCode() + " - " + response.asString());
        }
    }
}
