package com.sparkz.qa_automation.api;

import com.sparkz.qa_automation.api.endpoints.M3Endpoints;
import com.sparkz.qa_automation.config.TestConfig;
import com.sparkz.qa_automation.context.M3TestContext.PlantSnapshot;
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
 * Reusable REST Assured helper for Member 3 (Admin Plant Management) tests.
 * Uses TestConfig for base URL and admin credentials without modifying M1's ApiClient.
 */
@Component
public class M3ApiHelper {

    public RequestSpecification baseSpec() {
        return new RequestSpecBuilder()
                .setBaseUri(TestConfig.getBaseUrl())
                .setAccept(ContentType.JSON)
                .setContentType(ContentType.JSON)
                .build();
    }

    public RequestSpecification authSpec(String adminToken) {
        return baseSpec().header("Authorization", "Bearer " + adminToken);
    }

    public String loginAsAdmin() {
        Response response = RestAssured.given()
                .spec(baseSpec())
                .body(Map.of(
                        "username", TestConfig.getAdminUsername(),
                        "password", TestConfig.getAdminPassword()))
                .when()
                .post(M3Endpoints.ADMIN_LOGIN);
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Admin login failed: HTTP "
                    + response.statusCode() + " - " + response.asString());
        }
        String token = response.jsonPath().getString("data.token");
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("No data.token returned from admin login: " + response.asString());
        }
        return token;
    }

    public Response get(String path, String adminToken) {
        return RestAssured.given().spec(authSpec(adminToken)).when().get(path);
    }

    public Response get(String path, String adminToken, Map<String, ?> queryParams) {
        return RestAssured.given()
                .spec(authSpec(adminToken))
                .queryParams(queryParams)
                .when()
                .get(path);
    }

    public Response getById(String pathTemplate, long id, String adminToken) {
        return RestAssured.given()
                .spec(authSpec(adminToken))
                .pathParam("id", id)
                .when()
                .get(pathTemplate);
    }

    public Response post(String path, Object body, String adminToken) {
        return RestAssured.given()
                .spec(authSpec(adminToken))
                .body(body)
                .when()
                .post(path);
    }

    public Response putById(String pathTemplate, long id, Object body, String adminToken) {
        return RestAssured.given()
                .spec(authSpec(adminToken))
                .pathParam("id", id)
                .body(body)
                .when()
                .put(pathTemplate);
    }

    public Response deleteById(String pathTemplate, long id, String adminToken) {
        return RestAssured.given()
                .spec(authSpec(adminToken))
                .pathParam("id", id)
                .when()
                .delete(pathTemplate);
    }

    public List<Map<String, Object>> listMainCategories(String adminToken) {
        Response response = get(M3Endpoints.ADMIN_CATEGORIES_MAIN, adminToken);
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Failed to fetch main categories: HTTP " + response.statusCode());
        }
        List<Map<String, Object>> list = response.jsonPath().getList("data");
        return list != null ? list : List.of();
    }

    public List<Map<String, Object>> listSubCategories(String adminToken) {
        Response response = get(M3Endpoints.ADMIN_CATEGORIES_SUB, adminToken);
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Failed to fetch sub-categories: HTTP " + response.statusCode());
        }
        List<Map<String, Object>> list = response.jsonPath().getList("data");
        return list != null ? list : List.of();
    }

    public long ensureMainCategory(String adminToken, String name) {
        for (Map<String, Object> cat : listMainCategories(adminToken)) {
            if (name.equalsIgnoreCase(String.valueOf(cat.get("name")))) {
                return toLong(cat.get("id"));
            }
        }
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("parentId", null);
        Response response = post(M3Endpoints.ADMIN_CATEGORIES, body, adminToken);
        assertOkOrCreated(response, "create main category " + name);
        return response.jsonPath().getLong("data.id");
    }

    public long ensureSubCategory(String adminToken, String subName, long parentId) {
        for (Map<String, Object> cat : listSubCategories(adminToken)) {
            if (subName.equalsIgnoreCase(String.valueOf(cat.get("name")))
                    && toLong(cat.get("parentId")) == parentId) {
                return toLong(cat.get("id"));
            }
        }
        Map<String, Object> body = Map.of("name", subName, "parentId", parentId);
        Response response = post(M3Endpoints.ADMIN_CATEGORIES, body, adminToken);
        assertOkOrCreated(response, "create sub-category " + subName);
        return response.jsonPath().getLong("data.id");
    }

    public List<Map<String, Object>> listAllPlants(String adminToken) {
        Response response = get(M3Endpoints.ADMIN_PLANTS, adminToken, Map.of("size", 100));
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Failed to list plants: HTTP " + response.statusCode());
        }
        List<Map<String, Object>> content = response.jsonPath().getList("data.content");
        return content != null ? content : List.of();
    }

    public int getTotalPlantCount(String adminToken) {
        Response response = get(M3Endpoints.ADMIN_PLANTS, adminToken, Map.of("size", 10));
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Failed to get plant count: HTTP " + response.statusCode());
        }
        Integer total = response.jsonPath().get("data.totalElements");
        return total != null ? total : 0;
    }

    public Map<String, Object> findPlantByExactName(String adminToken, String exactName) {
        for (Map<String, Object> plant : listAllPlants(adminToken)) {
            if (exactName.equalsIgnoreCase(String.valueOf(plant.get("name")))) {
                return plant;
            }
        }
        return null;
    }

    public PlantSnapshot getPlantSnapshot(String adminToken, long plantId) {
        Response response = getById(M3Endpoints.ADMIN_PLANT_BY_ID, plantId, adminToken);
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Failed to fetch plant " + plantId + ": HTTP " + response.statusCode());
        }
        return new PlantSnapshot(
                response.jsonPath().getLong("data.id"),
                response.jsonPath().getString("data.name"),
                response.jsonPath().getLong("data.categoryId"),
                new BigDecimal(response.jsonPath().getString("data.price")),
                response.jsonPath().getInt("data.quantity"));
    }

    public void restorePlant(String adminToken, PlantSnapshot snapshot) {
        Map<String, Object> body = Map.of(
                "name", snapshot.name(),
                "categoryId", snapshot.categoryId(),
                "price", snapshot.price().toPlainString(),
                "quantity", snapshot.quantity());
        putById(M3Endpoints.ADMIN_PLANT_BY_ID, snapshot.id(), body, adminToken);
    }

    public long createPlant(String adminToken, String name, long categoryId, String price, int quantity) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("categoryId", categoryId);
        body.put("price", price);
        body.put("quantity", quantity);
        Response response = post(M3Endpoints.ADMIN_PLANTS, body, adminToken);
        assertOkOrCreated(response, "create plant " + name);
        return response.jsonPath().getLong("data.id");
    }

    public long ensurePlantExists(String adminToken, String name, long categoryId, String price, int quantity) {
        Map<String, Object> existing = findPlantByExactName(adminToken, name);
        if (existing != null) {
            return toLong(existing.get("id"));
        }
        return createPlant(adminToken, name, categoryId, price, quantity);
    }

    public void deletePlantIfExistsByName(String adminToken, String name) {
        Map<String, Object> existing = findPlantByExactName(adminToken, name);
        if (existing != null) {
            deleteById(M3Endpoints.ADMIN_PLANT_BY_ID, toLong(existing.get("id")), adminToken);
        }
    }

    public long ensurePlantHasSale(String adminToken, long plantId, List<Long> createdSaleIds) {
        Response salesResp = get(M3Endpoints.ADMIN_SALES, adminToken, Map.of("size", 100));
        if (salesResp.statusCode() == 200) {
            List<Map<String, Object>> sales = salesResp.jsonPath().getList("data.content");
            if (sales != null) {
                for (Map<String, Object> sale : sales) {
                    if (sale.get("plantId") != null && toLong(sale.get("plantId")) == plantId) {
                        return toLong(sale.get("id"));
                    }
                }
            }
        }
        Response createSale = post(M3Endpoints.ADMIN_SALES, Map.of("plantId", plantId, "quantity", 1), adminToken);
        assertOkOrCreated(createSale, "create sale for plant " + plantId);
        long saleId = createSale.jsonPath().getLong("data.id");
        createdSaleIds.add(saleId);
        return saleId;
    }

    public Long findAnyPlantIdWithSales(String adminToken) {
        Response salesResp = get(M3Endpoints.ADMIN_SALES, adminToken, Map.of("size", 100));
        if (salesResp.statusCode() != 200) {
            return null;
        }
        List<Map<String, Object>> sales = salesResp.jsonPath().getList("data.content");
        if (sales != null) {
            for (Map<String, Object> sale : sales) {
                if (sale.get("plantId") != null) {
                    return toLong(sale.get("plantId"));
                }
            }
        }
        return null;
    }

    public void ensureMinimumPlants(String adminToken, int minCount, long subCategoryId, List<Long> createdPlantIds) {
        int current = getTotalPlantCount(adminToken);
        if (current >= minCount) {
            return;
        }
        String suffix = String.valueOf(System.currentTimeMillis() % 100000);
        int toCreate = minCount - current;
        for (int i = 1; i <= toCreate; i++) {
            String name = String.format("M3Pg%s_%02d", suffix, i);
            long id = createPlant(adminToken, name, subCategoryId, "10.00", 10);
            createdPlantIds.add(id);
        }
    }

    public String uniqueName(String prefix) {
        String suffix = String.valueOf(System.nanoTime() % 1_000_000L);
        String name = prefix + " " + suffix;
        return name.length() <= 25 ? name : name.substring(0, 25).trim();
    }

    private void assertOkOrCreated(Response response, String action) {
        if (response.statusCode() != 200 && response.statusCode() != 201) {
            throw new IllegalStateException("Failed to " + action + ": HTTP "
                    + response.statusCode() + " - " + response.asString());
        }
    }

    public long toLong(Object value) {
        if (value instanceof Number num) {
            return num.longValue();
        }
        return Long.parseLong(String.valueOf(value));
    }
}
