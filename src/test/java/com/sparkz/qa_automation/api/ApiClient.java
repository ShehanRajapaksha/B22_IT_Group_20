package com.sparkz.qa_automation.api;

import com.sparkz.qa_automation.api.endpoints.M1Endpoints;
import com.sparkz.qa_automation.config.TestConfig;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Reusable REST Assured client for authentication, raw HTTP calls, and M1 helper lookups.
 */
@Component
public class ApiClient {

    public RequestSpecification baseRequest() {
        return new RequestSpecBuilder()
                .setBaseUri(TestConfig.getBaseUrl())
                .setAccept(ContentType.JSON)
                .setContentType(ContentType.JSON)
                .build();
    }

    public RequestSpecification authorizedRequest(String bearerToken) {
        return baseRequest().header("Authorization", "Bearer " + bearerToken);
    }

    public Response get(String path) {
        return RestAssured.given().spec(baseRequest()).when().get(path);
    }

    public Response get(String path, String bearerToken) {
        return RestAssured.given().spec(authorizedRequest(bearerToken)).when().get(path);
    }

    public Response get(String path, String bearerToken, Map<String, ?> pathParams) {
        return RestAssured.given()
                .spec(authorizedRequest(bearerToken))
                .pathParams(pathParams)
                .when()
                .get(path);
    }

    public Response post(String path, Object body, String bearerToken) {
        RequestSpecification spec = (bearerToken == null) ? baseRequest() : authorizedRequest(bearerToken);
        return RestAssured.given()
                .spec(spec)
                .body(body)
                .when()
                .post(path);
    }

    public Response registerClient(Map<String, ?> body) {
        return RestAssured.given()
                .spec(baseRequest())
                .header("X-Requested-With", "XMLHttpRequest")
                .body(body)
                .when()
                .post(M1Endpoints.CLIENT_REGISTER);
    }

    public Response patch(String path, String bearerToken, Map<String, ?> pathParams) {
        return RestAssured.given()
                .spec(authorizedRequest(bearerToken))
                .pathParams(pathParams)
                .when()
                .patch(path);
    }

    public String loginAsAdmin() {
        return login(M1Endpoints.ADMIN_LOGIN, TestConfig.getAdminUsername(), TestConfig.getAdminPassword());
    }

    public String loginAsClient() {
        return login(M1Endpoints.CLIENT_LOGIN, TestConfig.getClientUsername(), TestConfig.getClientPassword());
    }

    public String loginAsClient(String username, String password) {
        return login(M1Endpoints.CLIENT_LOGIN, username, password);
    }

    private String login(String endpoint, String username, String password) {
        Response response = post(endpoint, Map.of("username", username, "password", password), null);
        if (response.statusCode() != 200) {
            throw new IllegalStateException(
                    "Login failed at " + endpoint + " for user '" + username + "': HTTP "
                            + response.statusCode() + " - " + response.asString());
        }
        String token = response.jsonPath().getString("data.token");
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("No data.token returned from " + endpoint + ": " + response.asString());
        }
        return token;
    }

    public String tamperToken(String validToken) {
        if (validToken == null || validToken.length() < 4) {
            throw new IllegalArgumentException("Token is too short to tamper last 4 characters.");
        }
        return validToken.substring(0, validToken.length() - 4) + "abcd";
    }

    public Response deactivateUser(String adminToken, long userId) {
        return patch(M1Endpoints.ADMIN_USER_DEACTIVATE, adminToken, Map.of("id", userId));
    }

    public Response activateUser(String adminToken, long userId) {
        return patch(M1Endpoints.ADMIN_USER_ACTIVATE, adminToken, Map.of("id", userId));
    }

    /**
     * Resolves a user ID by username from GET /api/admin/users, falling back to config if unavailable.
     */
    public long resolveUserIdByUsername(String adminToken, String username, long fallbackId) {
        Response response = get(M1Endpoints.ADMIN_USERS + "?size=100", adminToken);
        if (response.statusCode() == 200) {
            List<Map<String, Object>> users = response.jsonPath().getList("data.content");
            if (users == null) {
                users = response.jsonPath().getList("data");
            }
            if (users != null) {
                for (Map<String, Object> user : users) {
                    if (username.equalsIgnoreCase(String.valueOf(user.get("username")))) {
                        Object idValue = user.get("id");
                        if (idValue instanceof Number num) {
                            return num.longValue();
                        }
                    }
                }
            }
        }
        return fallbackId;
    }

    public int getAdminCategoryCount(String adminToken) {
        Response response = get(M1Endpoints.ADMIN_CATEGORIES, adminToken);
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Failed to fetch categories: HTTP " + response.statusCode());
        }
        Integer totalElements = response.jsonPath().get("data.totalElements");
        if (totalElements != null) {
            return totalElements;
        }
        Integer total = response.jsonPath().get("data.total");
        if (total != null) {
            return total;
        }
        List<?> content = response.jsonPath().getList("data.content");
        if (content != null) {
            return content.size();
        }
        List<?> dataList = response.jsonPath().getList("data");
        return dataList != null ? dataList.size() : 0;
    }

    public int getPlantQuantity(String adminToken, long plantId) {
        Response response = get(M1Endpoints.ADMIN_PLANT_BY_ID, adminToken, Map.of("id", plantId));
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Failed to fetch plant " + plantId + ": HTTP " + response.statusCode());
        }
        Integer quantity = response.jsonPath().get("data.quantity");
        if (quantity == null) {
            throw new IllegalStateException("data.quantity missing for plant " + plantId + ": " + response.asString());
        }
        return quantity;
    }

    /**
     * Ensures at least {@code minCount} plants exist by creating temporary plants via the Admin API
     * and recording their IDs in {@code createdIds} for cleanup in Hooks.
     */
    public void ensureMinimumPlants(String adminToken, int minCount, List<Long> createdIds) {
        Response listResp = get(M1Endpoints.ADMIN_PLANTS + "?size=100", adminToken);
        if (listResp.statusCode() != 200) {
            throw new IllegalStateException("Failed to list plants: HTTP " + listResp.statusCode());
        }
        Integer totalElements = listResp.jsonPath().get("data.totalElements");
        int current = totalElements != null ? totalElements : 0;
        if (current >= minCount) {
            return;
        }

        long subCategoryId = resolveAnySubCategoryId(adminToken);
        int toCreate = minCount - current;
        String suffix = String.valueOf(System.currentTimeMillis() % 10000);
        for (int i = 1; i <= toCreate; i++) {
            String name = String.format("M1Pg%s_%02d", suffix, i);
            Map<String, Object> body = Map.of(
                    "name", name,
                    "categoryId", subCategoryId,
                    "price", new BigDecimal("10.00"),
                    "quantity", 10);
            Response createResp = post(M1Endpoints.ADMIN_PLANTS, body, adminToken);
            if (createResp.statusCode() != 200 && createResp.statusCode() != 201) {
                throw new IllegalStateException("Failed to create temp plant '" + name
                        + "': HTTP " + createResp.statusCode() + " - " + createResp.asString());
            }
            createdIds.add(createResp.jsonPath().getLong("data.id"));
        }
    }

    private long resolveAnySubCategoryId(String adminToken) {
        Response catResp = get(M1Endpoints.ADMIN_CATEGORIES + "?size=100", adminToken);
        if (catResp.statusCode() != 200) {
            throw new IllegalStateException("Failed to list categories: HTTP " + catResp.statusCode());
        }
        List<Map<String, Object>> categories = catResp.jsonPath().getList("data.content");
        if (categories != null) {
            for (Map<String, Object> cat : categories) {
                if (cat.get("parentId") != null) {
                    return ((Number) cat.get("id")).longValue();
                }
            }
        }
        throw new IllegalStateException("No sub-category found to create temporary pagination test plants.");
    }
}
