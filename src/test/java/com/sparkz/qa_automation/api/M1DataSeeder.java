package com.sparkz.qa_automation.api;

import com.sparkz.qa_automation.api.endpoints.M1Endpoints;
import com.sparkz.qa_automation.config.TestConfig;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Idempotent API-based seeder for the Module 1 (M1) baseline dataset.
 * Checks for each expected record and creates only what is missing:
 * <ul>
 *   <li>Categories: M1Main (main), M1SubA and M1SubB (sub-categories)</li>
 *   <li>Plants (final stock): M1 Zero (0), M1 Four (4, id 2 on empty DB), M1 Five (5), M1 Twenty (20)</li>
 *   <li>Sales: 1 Admin sale (2 x M1 Twenty @ 10.00 = 20.00), 1 Client purchase (1 x M1 Four @ 15.50 = 15.50)</li>
 *   <li>User: m1_inactive (registered and deactivated)</li>
 * </ul>
 */
@Component
public class M1DataSeeder {

    public static final String MAIN_CATEGORY = "M1Main";
    public static final String SUB_CATEGORY_A = "M1SubA";
    public static final String SUB_CATEGORY_B = "M1SubB";

    public static final String PLANT_ZERO = "M1 Zero";
    public static final String PLANT_FOUR = "M1 Four";
    public static final String PLANT_FIVE = "M1 Five";
    public static final String PLANT_TWENTY = "M1 Twenty";

    private static final Object SEED_LOCK = new Object();
    private static volatile boolean seededForRun = false;

    @Autowired
    private ApiClient apiClient;

    /**
     * Ensures the M1 baseline dataset exists. Runs at most once per JVM test execution
     * unless {@link #forceEnsureSeeded()} is called.
     */
    public void ensureSeeded() {
        if (!TestConfig.isM1AutoSeedEnabled() || seededForRun) {
            return;
        }
        synchronized (SEED_LOCK) {
            if (seededForRun) {
                return;
            }
            seedMissingData();
            seededForRun = true;
        }
    }

    /**
     * Checks and seeds any missing M1 baseline records immediately without caching.
     */
    public void forceEnsureSeeded() {
        if (!TestConfig.isM1AutoSeedEnabled()) {
            return;
        }
        synchronized (SEED_LOCK) {
            seedMissingData();
            seededForRun = true;
        }
    }

    /**
     * Ensures the dedicated inactive test client exists and is currently INACTIVE.
     */
    public void ensureInactiveClientDeactivated() {
        if (!TestConfig.isM1AutoSeedEnabled()) {
            return;
        }
        String adminToken = apiClient.loginAsAdmin();
        ensureInactiveClient(adminToken, true);
    }

    private void seedMissingData() {
        String adminToken = apiClient.loginAsAdmin();

        // 1. Categories
        List<Map<String, Object>> categories = fetchContentList(M1Endpoints.ADMIN_CATEGORIES + "?size=100", adminToken);
        long mainId = findOrCreateCategory(adminToken, categories, MAIN_CATEGORY, null);
        long subAId = findOrCreateCategory(adminToken, categories, SUB_CATEGORY_A, mainId);
        long subBId = findOrCreateCategory(adminToken, categories, SUB_CATEGORY_B, mainId);

        // 2. Existing sales (checked before plants so initial stock accounts for pending seeded sales)
        List<Map<String, Object>> sales = fetchContentList(M1Endpoints.ADMIN_SALES + "?size=100", adminToken);
        boolean hasAdminSale = hasSale(sales, "ADMIN", PLANT_TWENTY);
        boolean hasClientPurchase = hasSale(sales, "CLIENT", PLANT_FOUR);

        // 3. Plants (created in order so on a clean DB M1 Four gets ID 2)
        List<Map<String, Object>> plants = fetchContentList(M1Endpoints.ADMIN_PLANTS + "?size=100", adminToken);
        findOrCreatePlant(adminToken, plants, PLANT_ZERO, subAId, new BigDecimal("5.00"), 0);
        PlantLookup plantFour = findOrCreatePlant(
                adminToken, plants, PLANT_FOUR, subAId, new BigDecimal("15.50"), hasClientPurchase ? 4 : 5);
        findOrCreatePlant(adminToken, plants, PLANT_FIVE, subBId, new BigDecimal("8.00"), 5);
        PlantLookup plantTwenty = findOrCreatePlant(
                adminToken, plants, PLANT_TWENTY, subBId, new BigDecimal("10.00"), hasAdminSale ? 20 : 22);

        // 4. Sales (only create if missing and stock was seeded/sufficient)
        if (!hasAdminSale && (plantTwenty.created() || plantTwenty.quantity() >= 22)) {
            Response saleResp = apiClient.post(
                    M1Endpoints.ADMIN_SALES,
                    Map.of("plantId", plantTwenty.id(), "quantity", 2),
                    adminToken);
            assertCreated(saleResp, "create Admin sale for " + PLANT_TWENTY);
        }

        if (!hasClientPurchase && (plantFour.created() || plantFour.quantity() >= 5)) {
            String clientToken = apiClient.loginAsClient();
            Response purchaseResp = apiClient.post(
                    M1Endpoints.CLIENT_PURCHASES,
                    Map.of("plantId", plantFour.id(), "quantity", 1),
                    clientToken);
            assertCreated(purchaseResp, "create Client purchase for " + PLANT_FOUR);
        }

        // 5. Dedicated inactive client user
        ensureInactiveClient(adminToken, true);
    }

    private long findOrCreateCategory(
            String adminToken, List<Map<String, Object>> categories, String name, Long parentId) {
        for (Map<String, Object> cat : categories) {
            String existingName = String.valueOf(cat.get("name"));
            Long existingParent = toLongOrNull(cat.get("parentId"));
            if (name.equalsIgnoreCase(existingName) && java.util.Objects.equals(parentId, existingParent)) {
                return toLong(cat.get("id"));
            }
        }
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);
        Response response = apiClient.post(M1Endpoints.ADMIN_CATEGORIES, body, adminToken);
        assertCreated(response, "create category " + name);
        return response.jsonPath().getLong("data.id");
    }

    private PlantLookup findOrCreatePlant(
            String adminToken,
            List<Map<String, Object>> plants,
            String name,
            long categoryId,
            BigDecimal price,
            int initialQuantity) {
        for (Map<String, Object> plant : plants) {
            if (name.equalsIgnoreCase(String.valueOf(plant.get("name")))) {
                return new PlantLookup(toLong(plant.get("id")), toInt(plant.get("quantity")), false);
            }
        }
        Map<String, Object> body = Map.of(
                "name", name,
                "categoryId", categoryId,
                "price", price,
                "quantity", initialQuantity);
        Response response = apiClient.post(M1Endpoints.ADMIN_PLANTS, body, adminToken);
        assertCreated(response, "create plant " + name);
        return new PlantLookup(response.jsonPath().getLong("data.id"), initialQuantity, true);
    }

    private boolean hasSale(List<Map<String, Object>> sales, String customerType, String plantName) {
        for (Map<String, Object> sale : sales) {
            if (customerType.equalsIgnoreCase(String.valueOf(sale.get("customerType")))
                    && plantName.equalsIgnoreCase(String.valueOf(sale.get("plantName")))) {
                return true;
            }
        }
        return false;
    }

    private void ensureInactiveClient(String adminToken, boolean deactivate) {
        String username = TestConfig.getInactiveClientUsername();
        String password = TestConfig.getInactiveClientPassword();

        Map<String, Object> existing = findUserByUsername(adminToken, username);
        long userId;
        String currentStatus;
        if (existing == null) {
            Map<String, Object> body = Map.of(
                    "fullName", "M1 Inactive",
                    "email", username + "@qatraining.local",
                    "username", username,
                    "password", password,
                    "confirmPassword", password);
            // Send X-Requested-With so the seeded user is created through the same path as the UI
            // registration flow (without touching ApiClient, so actual API tests stay unaltered).
            Response registerResp = RestAssured.given()
                    .spec(apiClient.baseRequest())
                    .header("X-Requested-With", "XMLHttpRequest")
                    .body(body)
                    .when()
                    .post(M1Endpoints.CLIENT_REGISTER);
            if (registerResp.statusCode() == 200 || registerResp.statusCode() == 201) {
                Number idNum = registerResp.jsonPath().get("data.user.id");
                if (idNum == null) {
                    idNum = registerResp.jsonPath().get("data.id");
                }
                userId = idNum != null
                        ? idNum.longValue()
                        : requireUserByUsername(adminToken, username).id();
                currentStatus = "ACTIVE";
            } else if (registerResp.statusCode() == 409) {
                UserLookup found = requireUserByUsername(adminToken, username);
                userId = found.id();
                currentStatus = found.status();
            } else {
                throw new IllegalStateException("Failed to register inactive test client '" + username
                        + "': HTTP " + registerResp.statusCode() + " - " + registerResp.asString());
            }
        } else {
            userId = toLong(existing.get("id"));
            currentStatus = String.valueOf(existing.get("status"));
        }

        if (deactivate && !"INACTIVE".equalsIgnoreCase(currentStatus)) {
            Response resp = apiClient.deactivateUser(adminToken, userId);
            if (resp.statusCode() != 200) {
                throw new IllegalStateException("Failed to deactivate test client '" + username
                        + "': HTTP " + resp.statusCode() + " - " + resp.asString());
            }
        }
    }

    private Map<String, Object> findUserByUsername(String adminToken, String username) {
        List<Map<String, Object>> users = fetchContentList(
                M1Endpoints.ADMIN_USERS + "?size=100&search=" + username, adminToken);
        for (Map<String, Object> user : users) {
            if (username.equalsIgnoreCase(String.valueOf(user.get("username")))) {
                return user;
            }
        }
        return null;
    }

    private UserLookup requireUserByUsername(String adminToken, String username) {
        Map<String, Object> user = findUserByUsername(adminToken, username);
        if (user == null) {
            throw new IllegalStateException("Expected user '" + username + "' to exist in " + M1Endpoints.ADMIN_USERS);
        }
        return new UserLookup(toLong(user.get("id")), String.valueOf(user.get("status")));
    }

    private List<Map<String, Object>> fetchContentList(String path, String adminToken) {
        Response response = apiClient.get(path, adminToken);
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

    private void assertCreated(Response response, String action) {
        if (response.statusCode() != 200 && response.statusCode() != 201) {
            throw new IllegalStateException("Failed to " + action + ": HTTP "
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
        if (value == null) {
            return null;
        }
        return toLong(value);
    }

    private int toInt(Object value) {
        if (value instanceof Number num) {
            return num.intValue();
        }
        return Integer.parseInt(String.valueOf(value));
    }

    private record PlantLookup(long id, int quantity, boolean created) {
    }

    private record UserLookup(long id, String status) {
    }
}
