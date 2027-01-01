package com.sparkz.qa_automation.api;

import com.sparkz.qa_automation.api.endpoints.M6Endpoints;
import com.sparkz.qa_automation.config.TestConfig;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST Assured client helpers dedicated to Module 6 (M6) API and UI test setup/assertions.
 */
@Component
public class M6ApiClient {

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

    public Response getPublic(String path) {
        return RestAssured.given().spec(baseRequest()).when().get(path);
    }

    public Response getPublicWithQuery(String path, Map<String, ?> queryParams) {
        return RestAssured.given()
                .spec(baseRequest())
                .queryParams(queryParams)
                .when()
                .get(path);
    }

    public Response getPublicById(String path, long id) {
        return RestAssured.given()
                .spec(baseRequest())
                .pathParam("id", id)
                .when()
                .get(path);
    }

    public Response getAuthorized(String path, String bearerToken) {
        return RestAssured.given()
                .spec(authorizedRequest(bearerToken))
                .when()
                .get(path);
    }

    public Response getAuthorizedWithQuery(String path, String bearerToken, Map<String, ?> queryParams) {
        return RestAssured.given()
                .spec(authorizedRequest(bearerToken))
                .queryParams(queryParams)
                .when()
                .get(path);
    }

    public Response getAuthorizedById(String path, String bearerToken, long id) {
        return RestAssured.given()
                .spec(authorizedRequest(bearerToken))
                .pathParam("id", id)
                .when()
                .get(path);
    }

    public Response postAuthorized(String path, Object body, String bearerToken) {
        RequestSpecification spec = (bearerToken == null) ? baseRequest() : authorizedRequest(bearerToken);
        return RestAssured.given()
                .spec(spec)
                .body(body)
                .when()
                .post(path);
    }

    public Response putAuthorizedById(String path, long id, Object body, String bearerToken) {
        return RestAssured.given()
                .spec(authorizedRequest(bearerToken))
                .pathParam("id", id)
                .body(body)
                .when()
                .put(path);
    }

    public Response deleteAuthorizedById(String path, long id, String bearerToken) {
        return RestAssured.given()
                .spec(authorizedRequest(bearerToken))
                .pathParam("id", id)
                .when()
                .delete(path);
    }

    public String loginAsAdmin() {
        return login(M6Endpoints.ADMIN_LOGIN, TestConfig.getAdminUsername(), TestConfig.getAdminPassword());
    }

    public String loginAsClient() {
        return login(M6Endpoints.CLIENT_LOGIN, TestConfig.getClientUsername(), TestConfig.getClientPassword());
    }

    public String loginAsClient(String username, String password) {
        return login(M6Endpoints.CLIENT_LOGIN, username, password);
    }

    private String login(String endpoint, String username, String password) {
        Response response = postAuthorized(endpoint, Map.of("username", username, "password", password), null);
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

    public int getAdminPlantQuantity(String adminToken, long plantId) {
        Response response = getAuthorizedById(M6Endpoints.ADMIN_PLANT_BY_ID, adminToken, plantId);
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Failed to fetch plant " + plantId + ": HTTP "
                    + response.statusCode() + " - " + response.asString());
        }
        Integer quantity = response.jsonPath().get("data.quantity");
        if (quantity == null) {
            throw new IllegalStateException("Missing data.quantity for plant " + plantId);
        }
        return quantity;
    }

    public void updatePlant(String adminToken, long plantId, String name, long categoryId,
                            BigDecimal price, int quantity) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("categoryId", categoryId);
        body.put("price", price);
        body.put("quantity", quantity);

        Response response = putAuthorizedById(M6Endpoints.ADMIN_PLANT_BY_ID, plantId, body, adminToken);
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Failed to update plant '" + name + "' (id=" + plantId + "): HTTP "
                    + response.statusCode() + " - " + response.asString());
        }
    }

    public Response createClientPurchase(String clientToken, long plantId, Object quantity) {
        Map<String, Object> body = new HashMap<>();
        body.put("plantId", plantId);
        body.put("quantity", quantity);
        return postAuthorized(M6Endpoints.CLIENT_PURCHASES, body, clientToken);
    }

    public Response deleteAdminSale(String adminToken, long saleId) {
        return deleteAuthorizedById(M6Endpoints.ADMIN_SALE_BY_ID, saleId, adminToken);
    }

    public List<Map<String, Object>> fetchAllContent(String path, String bearerToken) {
        Response response = getAuthorized(path + (path.contains("?") ? "&size=100" : "?size=100"), bearerToken);
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Failed to GET " + path + ": HTTP "
                    + response.statusCode() + " - " + response.asString());
        }
        List<Map<String, Object>> content = response.jsonPath().getList("data.content");
        if (content != null) {
            return content;
        }
        List<Map<String, Object>> data = response.jsonPath().getList("data");
        return data != null ? data : List.of();
    }
}

