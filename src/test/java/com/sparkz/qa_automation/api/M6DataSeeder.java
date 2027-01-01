package com.sparkz.qa_automation.api;

import com.sparkz.qa_automation.api.endpoints.M6Endpoints;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Idempotent API-based data seeder and baseline restorer for Module 6 (M6) scenarios.
 * Ensures the following baseline records exist with exact expected values:
 * <ul>
 *   <li>Categories: Indoor (main) -> Succulents, Ferns; Outdoor (main) -> Flowering</li>
 *   <li>Plants:
 *     <ul>
 *       <li>Aloe Vera (Indoor > Succulents, 10.00, stock 8)</li>
 *       <li>Snake Plant (Indoor > Succulents, 15.50, stock 3)</li>
 *       <li>Boston Fern (Indoor > Ferns, 20.00, stock 0)</li>
 *       <li>Garden Rose (Outdoor > Flowering, 12.00, stock 6)</li>
 *       <li>Aloe 100% Pure (Indoor > Succulents, 11.00, stock 5)</li>
 *       <li>Aloe_Vera (Indoor > Succulents, 11.50, stock 5)</li>
 *       <li>Cactus Tie (Indoor > Succulents, 15.50, stock 7)</li>
 *     </ul>
 *   </li>
 *   <li>Client accounts: buyer2 / Buyer2@123 and buyer3 / Buyer3@123</li>
 * </ul>
 */
@Component
public class M6DataSeeder {

    public static final String CAT_INDOOR = "Indoor";
    public static final String CAT_OUTDOOR = "Outdoor";
    public static final String SUB_SUCCULENTS = "Succulents";
    public static final String SUB_FERNS = "Ferns";
    public static final String SUB_FLOWERING = "Flowering";

    public static final String PLANT_ALOE_VERA = "Aloe Vera";
    public static final String PLANT_SNAKE_PLANT = "Snake Plant";
    public static final String PLANT_BOSTON_FERN = "Boston Fern";
    public static final String PLANT_GARDEN_ROSE = "Garden Rose";
    public static final String PLANT_ALOE_PERCENT = "Aloe 100% Pure";
    public static final String PLANT_ALOE_UNDERSCORE = "Aloe_Vera";
    public static final String PLANT_CACTUS_TIE = "Cactus Tie";

    public static final String BUYER2_USERNAME = "buyer2";
    public static final String BUYER2_PASSWORD = "Buyer2@123";
    public static final String BUYER3_USERNAME = "buyer3";
    public static final String BUYER3_PASSWORD = "Buyer3@123";

    private static final Object SEED_LOCK = new Object();

    private final Map<String, Long> categoryIds = new HashMap<>();
    private final Map<String, Long> plantIds = new HashMap<>();
    private final Map<String, PlantBaseline> baselines = new HashMap<>();
    private volatile boolean initialized = false;

    @Autowired
    private M6ApiClient apiClient;

    public void ensureSeeded() {
        synchronized (SEED_LOCK) {
            if (!initialized) {
                seedAll();
                initialized = true;
            }
        }
    }

    public void restoreBaselinePlants() {
        synchronized (SEED_LOCK) {
            ensureSeeded();
            String adminToken = apiClient.loginAsAdmin();
            for (PlantBaseline baseline : baselines.values()) {
                Long id = plantIds.get(baseline.name());
                if (id != null) {
                    apiClient.updatePlant(
                            adminToken,
                            id,
                            baseline.name(),
                            baseline.categoryId(),
                            baseline.price(),
                            baseline.quantity());
                }
            }
        }
    }

    public void updatePlantPrice(String adminToken, String plantName, BigDecimal newPrice) {
        ensureSeeded();
        long id = getPlantId(plantName);
        PlantBaseline baseline = baselines.get(plantName);
        int currentStock = apiClient.getAdminPlantQuantity(adminToken, id);
        apiClient.updatePlant(adminToken, id, plantName, baseline.categoryId(), newPrice, currentStock);
    }

    public long getCategoryId(String categoryName) {
        ensureSeeded();
        Long id = categoryIds.get(categoryName);
        if (id == null) {
            throw new IllegalStateException("M6 category ID not seeded for: " + categoryName);
        }
        return id;
    }

    public long getPlantId(String plantName) {
        ensureSeeded();
        Long id = plantIds.get(plantName);
        if (id == null) {
            throw new IllegalStateException("M6 plant ID not seeded for: " + plantName);
        }
        return id;
    }

    public void ensureClientHasNoPurchases(String adminToken, String username) {
        List<Map<String, Object>> sales = apiClient.fetchAllContent(
                M6Endpoints.ADMIN_SALES + "?customerType=CLIENT&search=" + username, adminToken);
        for (Map<String, Object> sale : sales) {
            if (username.equalsIgnoreCase(String.valueOf(sale.get("customer")))) {
                long saleId = toLong(sale.get("id"));
                apiClient.deleteAdminSale(adminToken, saleId);
            }
        }
    }

    private void seedAll() {
        String adminToken = apiClient.loginAsAdmin();

        // 1. Categories
        List<Map<String, Object>> categories = apiClient.fetchAllContent(M6Endpoints.ADMIN_CATEGORIES, adminToken);
        long indoorId = findOrCreateCategory(adminToken, categories, CAT_INDOOR, null);
        long outdoorId = findOrCreateCategory(adminToken, categories, CAT_OUTDOOR, null);
        long succulentsId = findOrCreateCategory(adminToken, categories, SUB_SUCCULENTS, indoorId);
        long fernsId = findOrCreateCategory(adminToken, categories, SUB_FERNS, indoorId);
        long floweringId = findOrCreateCategory(adminToken, categories, SUB_FLOWERING, outdoorId);

        categoryIds.put(CAT_INDOOR, indoorId);
        categoryIds.put(CAT_OUTDOOR, outdoorId);
        categoryIds.put(SUB_SUCCULENTS, succulentsId);
        categoryIds.put(SUB_FERNS, fernsId);
        categoryIds.put(SUB_FLOWERING, floweringId);

        // 2. Plants (Snake Plant is created before Cactus Tie so Snake Plant has the lower ID for 15.50 tie-break)
        List<PlantBaseline> specs = List.of(
                new PlantBaseline(PLANT_ALOE_VERA, succulentsId, new BigDecimal("10.00"), 8),
                new PlantBaseline(PLANT_SNAKE_PLANT, succulentsId, new BigDecimal("15.50"), 3),
                new PlantBaseline(PLANT_BOSTON_FERN, fernsId, new BigDecimal("20.00"), 0),
                new PlantBaseline(PLANT_GARDEN_ROSE, floweringId, new BigDecimal("12.00"), 6),
                new PlantBaseline(PLANT_ALOE_PERCENT, succulentsId, new BigDecimal("11.00"), 5),
                new PlantBaseline(PLANT_ALOE_UNDERSCORE, succulentsId, new BigDecimal("11.50"), 5),
                new PlantBaseline(PLANT_CACTUS_TIE, succulentsId, new BigDecimal("15.50"), 7)
        );

        List<Map<String, Object>> plants = apiClient.fetchAllContent(M6Endpoints.ADMIN_PLANTS, adminToken);
        for (PlantBaseline spec : specs) {
            long plantId = findOrCreateAndSyncPlant(adminToken, plants, spec);
            plantIds.put(spec.name(), plantId);
            baselines.put(spec.name(), spec);
        }

        // 3. Dedicated client accounts for isolation and empty-state tests
        ensureClientAccount(BUYER2_USERNAME, "Buyer Two", "buyer2@qatraining.local", BUYER2_PASSWORD);
        ensureClientAccount(BUYER3_USERNAME, "Buyer Three", "buyer3@qatraining.local", BUYER3_PASSWORD);
        ensureClientHasNoPurchases(adminToken, BUYER3_USERNAME);
    }

    private long findOrCreateCategory(
            String adminToken, List<Map<String, Object>> categories, String name, Long parentId) {
        for (Map<String, Object> cat : categories) {
            String existingName = String.valueOf(cat.get("name"));
            Long existingParent = toLongOrNull(cat.get("parentId"));
            if (name.equalsIgnoreCase(existingName) && Objects.equals(parentId, existingParent)) {
                return toLong(cat.get("id"));
            }
        }
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);
        Response response = apiClient.postAuthorized(M6Endpoints.ADMIN_CATEGORIES, body, adminToken);
        if (response.statusCode() != 200 && response.statusCode() != 201) {
            throw new IllegalStateException("Failed to create category '" + name + "': HTTP "
                    + response.statusCode() + " - " + response.asString());
        }
        return response.jsonPath().getLong("data.id");
    }

    private long findOrCreateAndSyncPlant(
            String adminToken, List<Map<String, Object>> plants, PlantBaseline spec) {
        for (Map<String, Object> plant : plants) {
            if (spec.name().equalsIgnoreCase(String.valueOf(plant.get("name")))) {
                long id = toLong(plant.get("id"));
                apiClient.updatePlant(adminToken, id, spec.name(), spec.categoryId(), spec.price(), spec.quantity());
                return id;
            }
        }
        Map<String, Object> body = Map.of(
                "name", spec.name(),
                "categoryId", spec.categoryId(),
                "price", spec.price(),
                "quantity", spec.quantity());
        Response response = apiClient.postAuthorized(M6Endpoints.ADMIN_PLANTS, body, adminToken);
        if (response.statusCode() != 200 && response.statusCode() != 201) {
            throw new IllegalStateException("Failed to create plant '" + spec.name() + "': HTTP "
                    + response.statusCode() + " - " + response.asString());
        }
        return response.jsonPath().getLong("data.id");
    }

    private void ensureClientAccount(String username, String fullName, String email, String password) {
        Map<String, Object> body = Map.of(
                "fullName", fullName,
                "email", email,
                "username", username,
                "password", password,
                "confirmPassword", password);
        // Send X-Requested-With to match the browser registration flow and avoid REG-BUG-01.
        Response response = RestAssured.given()
                .spec(apiClient.baseRequest())
                .header("X-Requested-With", "XMLHttpRequest")
                .body(body)
                .when()
                .post(M6Endpoints.CLIENT_REGISTER);
        if (response.statusCode() != 200 && response.statusCode() != 201 && response.statusCode() != 409) {
            throw new IllegalStateException("Failed to seed client '" + username + "': HTTP "
                    + response.statusCode() + " - " + response.asString());
        }
    }

    private long toLong(Object value) {
        if (value instanceof Number num) {
            return num.longValue();
        }
        return Long.parseLong(String.valueOf(value));
    }

    private Long toLongOrNull(Object value) {
        return value == null ? null : toLong(value);
    }

    private record PlantBaseline(String name, long categoryId, BigDecimal price, int quantity) {
    }
}

