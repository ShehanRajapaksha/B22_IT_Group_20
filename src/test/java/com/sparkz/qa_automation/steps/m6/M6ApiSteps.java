package com.sparkz.qa_automation.steps.m6;

import com.sparkz.qa_automation.api.M6ApiClient;
import com.sparkz.qa_automation.api.M6DataSeeder;
import com.sparkz.qa_automation.api.endpoints.M6Endpoints;
import com.sparkz.qa_automation.context.M6TestContext;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Module 6 API scenarios (M6_API_01 through M6_API_15).
 */
public class M6ApiSteps {

    @Autowired
    private M6TestContext context;

    @Autowired
    private M6ApiClient apiClient;

    @Autowired
    private M6DataSeeder dataSeeder;

    private String adminToken() {
        if (context.getAdminToken() == null) {
            context.setAdminToken(apiClient.loginAsAdmin());
        }
        return context.getAdminToken();
    }

    private String tokenForClient(String username) {
        if ("user".equalsIgnoreCase(username)) {
            if (context.getClientToken() == null) {
                context.setClientToken(apiClient.loginAsClient());
            }
            return context.getClientToken();
        }
        if (M6DataSeeder.BUYER2_USERNAME.equalsIgnoreCase(username)) {
            if (context.getBuyer2Token() == null) {
                context.setBuyer2Token(apiClient.loginAsClient(
                        M6DataSeeder.BUYER2_USERNAME, M6DataSeeder.BUYER2_PASSWORD));
            }
            return context.getBuyer2Token();
        }
        if (M6DataSeeder.BUYER3_USERNAME.equalsIgnoreCase(username)) {
            return apiClient.loginAsClient(M6DataSeeder.BUYER3_USERNAME, M6DataSeeder.BUYER3_PASSWORD);
        }
        throw new IllegalArgumentException("Unsupported M6 test client: " + username);
    }

    @Given("M6 Client {string} is authenticated via API")
    public void m6ClientIsAuthenticatedViaApi(String username) {
        tokenForClient(username);
    }

    @And("M6 Admin notes current stock of plant {string}")
    public void m6AdminNotesCurrentStockOfPlant(String plantName) {
        long plantId = dataSeeder.getPlantId(plantName);
        int stock = apiClient.getAdminPlantQuantity(adminToken(), plantId);
        context.setTrackedPlantId(plantId);
        context.setInitialStock(stock);
    }

    @Given("M6 Client {string} has purchased quantity {int} of {string} via API")
    public void m6ClientHasPurchasedViaApi(String username, int quantity, String plantName) {
        long plantId = dataSeeder.getPlantId(plantName);
        Response response = apiClient.createClientPurchase(tokenForClient(username), plantId, quantity);
        assertEquals(201, response.statusCode(),
                "Expected purchase setup to return 201 for " + username + ": " + response.asString());
        Long saleId = response.jsonPath().getLong("data.id");
        context.trackCreatedSale(saleId);
    }

    @Given("M6 Client {string} has purchased quantity {int} of {string} via API and tracks the purchase ID")
    public void m6ClientHasPurchasedAndTracksId(String username, int quantity, String plantName) {
        long plantId = dataSeeder.getPlantId(plantName);
        Response response = apiClient.createClientPurchase(tokenForClient(username), plantId, quantity);
        assertEquals(201, response.statusCode(),
                "Expected tracked purchase setup to return 201: " + response.asString());
        Long saleId = response.jsonPath().getLong("data.id");
        context.setTrackedPurchaseId(saleId);
        context.trackCreatedSale(saleId);
    }

    @And("M6 Admin deletes the tracked purchase via API")
    public void m6AdminDeletesTrackedPurchaseViaApi() {
        Long saleId = context.getTrackedPurchaseId();
        assertNotNull(saleId, "Tracked purchase ID must be present before deletion");
        Response response = apiClient.deleteAdminSale(adminToken(), saleId);
        assertEquals(200, response.statusCode(),
                "Expected Admin sale delete to return 200: " + response.asString());
    }

    @When("M6 Guest sends GET {string} with no query parameters")
    public void m6GuestSendsGetWithNoQueryParams(String path) {
        context.setResponse(apiClient.getPublic(path));
    }

    @When("M6 Guest searches public plants with query {string} and saves as {string}")
    public void m6GuestSearchesPublicPlantsAndSaves(String query, String key) {
        Response response = apiClient.getPublicWithQuery(
                M6Endpoints.CLIENT_PUBLIC_PLANTS, Map.of("search", query, "size", 100));
        context.getNamedResponses().put(key, response);
        context.setResponse(response);
    }

    @When("M6 Guest filters public plants by main category {string}")
    public void m6GuestFiltersPublicPlantsByMainCategory(String categoryName) {
        long categoryId = dataSeeder.getCategoryId(categoryName);
        Response response = apiClient.getPublicWithQuery(
                M6Endpoints.CLIENT_PUBLIC_PLANTS, Map.of("categoryId", categoryId, "size", 100));
        context.setResponse(response);
    }

    @When("M6 Guest fetches public plants sorted by {string} direction {string} with size {int}")
    public void m6GuestFetchesPublicPlantsSorted(String sortBy, String sortDir, int size) {
        Response response = apiClient.getPublicWithQuery(
                M6Endpoints.CLIENT_PUBLIC_PLANTS,
                Map.of("sortBy", sortBy, "sortDir", sortDir, "size", size));
        context.setResponse(response);
    }

    @When("M6 Guest fetches public plant details for {string}")
    public void m6GuestFetchesPublicPlantDetailsFor(String plantName) {
        long plantId = dataSeeder.getPlantId(plantName);
        context.setResponse(apiClient.getPublicById(M6Endpoints.CLIENT_PUBLIC_PLANT_BY_ID, plantId));
    }

    @When("M6 Client {string} purchases quantity {int} of plant {string} via API")
    public void m6ClientPurchasesQuantityOfPlantViaApi(String username, int quantity, String plantName) {
        long plantId = dataSeeder.getPlantId(plantName);
        Response response = apiClient.createClientPurchase(tokenForClient(username), plantId, quantity);
        context.setResponse(response);
        if (response.statusCode() == 201) {
            context.trackCreatedSale(response.jsonPath().getLong("data.id"));
        }
    }

    @When("M6 Client {string} purchases decimal quantity {double} of plant {string} via API")
    public void m6ClientPurchasesDecimalQuantityOfPlantViaApi(String username, double quantity, String plantName) {
        long plantId = dataSeeder.getPlantId(plantName);
        Response response = apiClient.createClientPurchase(tokenForClient(username), plantId, quantity);
        context.setResponse(response);
        if (response.statusCode() == 201) {
            context.trackCreatedSale(response.jsonPath().getLong("data.id"));
        }
    }

    @When("M6 Client {string} fetches My Purchases via API")
    public void m6ClientFetchesMyPurchasesViaApi(String username) {
        context.setResponse(apiClient.getAuthorized(M6Endpoints.CLIENT_PURCHASES, tokenForClient(username)));
    }

    @When("M6 Client {string} fetches My Purchases via API and saves as {string}")
    public void m6ClientFetchesMyPurchasesAndSaves(String username, String key) {
        Response response = apiClient.getAuthorized(M6Endpoints.CLIENT_PURCHASES, tokenForClient(username));
        context.getNamedResponses().put(key, response);
        context.setResponse(response);
    }

    @Then("the M6 API response status should be {int}")
    public void theM6ApiResponseStatusShouldBe(int expectedStatus) {
        assertEquals(expectedStatus, context.getResponse().statusCode(),
                "Unexpected HTTP status. Body: " + context.getResponse().asString());
    }

    @And("the M6 API response boolean {string} should be true")
    public void theM6ApiResponseBooleanShouldBeTrue(String path) {
        assertEquals(Boolean.TRUE, context.getResponse().jsonPath().getBoolean(path),
                "Expected '" + path + "' to be true. Body: " + context.getResponse().asString());
    }

    @And("the M6 API response boolean {string} should be false")
    public void theM6ApiResponseBooleanShouldBeFalse(String path) {
        assertEquals(Boolean.FALSE, context.getResponse().jsonPath().getBoolean(path),
                "Expected '" + path + "' to be false. Body: " + context.getResponse().asString());
    }

    @And("the M6 API response string {string} should be {string}")
    public void theM6ApiResponseStringShouldBe(String path, String expected) {
        assertEquals(expected, context.getResponse().jsonPath().getString(path),
                "Mismatch for '" + path + "'. Body: " + context.getResponse().asString());
    }

    @And("the M6 API response string {string} should end with {string}")
    public void theM6ApiResponseStringShouldEndWith(String path, String suffix) {
        String actual = context.getResponse().jsonPath().getString(path);
        assertNotNull(actual, "Missing field '" + path + "'. Body: " + context.getResponse().asString());
        assertTrue(actual.endsWith(suffix),
                "Expected '" + path + "' ('" + actual + "') to end with '" + suffix + "'");
    }

    @And("the M6 API response integer {string} should be {int}")
    public void theM6ApiResponseIntegerShouldBe(String path, int expected) {
        assertEquals(expected, context.getResponse().jsonPath().getInt(path),
                "Mismatch for integer '" + path + "'. Body: " + context.getResponse().asString());
    }

    @And("the M6 API response decimal {string} should be {string}")
    public void theM6ApiResponseDecimalShouldBe(String path, String expectedDecimal) {
        String raw = context.getResponse().jsonPath().getString(path);
        assertNotNull(raw, "Missing decimal field '" + path + "'. Body: " + context.getResponse().asString());
        assertEquals(0, new BigDecimal(expectedDecimal).compareTo(new BigDecimal(raw)),
                "Decimal mismatch for '" + path + "': expected " + expectedDecimal + " but was " + raw);
    }

    @And("the M6 catalog content should be sorted by name ascending")
    public void theM6CatalogContentShouldBeSortedByNameAscending() {
        List<Map<String, Object>> content = context.getResponse().jsonPath().getList("data.content");
        assertNotNull(content, "Expected data.content list");
        assertFalse(content.isEmpty(), "Expected non-empty catalog content");
        assertTrue(content.size() <= 12, "Expected at most 12 plants on page 1, got " + content.size());

        for (int i = 0; i < content.size() - 1; i++) {
            String current = String.valueOf(content.get(i).get("name"));
            String next = String.valueOf(content.get(i + 1).get("name"));
            assertTrue(current.compareToIgnoreCase(next) <= 0,
                    "Catalog not sorted by name ascending: '" + current + "' appeared before '" + next + "'");
        }
    }

    @And("every M6 catalog item should expose public catalog fields without raw quantity")
    public void everyM6CatalogItemShouldExposePublicFieldsWithoutRawQuantity() {
        List<Map<String, Object>> content = context.getResponse().jsonPath().getList("data.content");
        assertNotNull(content, "Expected data.content list");
        for (Map<String, Object> item : content) {
            assertNotNull(item.get("name"), "Missing name: " + item);
            assertNotNull(item.get("categoryPath"), "Missing categoryPath: " + item);
            assertNotNull(item.get("price"), "Missing price: " + item);
            assertNotNull(item.get("stockStatus"), "Missing stockStatus: " + item);
            assertNotNull(item.get("stockLabel"), "Missing stockLabel: " + item);
            assertNotNull(item.get("canBuy"), "Missing canBuy: " + item);
            assertFalse(item.containsKey("quantity"), "Public catalog must not expose raw quantity: " + item);
        }
    }

    @Then("the saved M6 response {string} should succeed with message {string} and contain only plant {string}")
    public void savedM6ResponseShouldContainOnlyPlant(String key, String message, String expectedPlant) {
        Response response = requireSavedResponse(key);
        assertEquals(200, response.statusCode(), "Expected HTTP 200 for " + key + ": " + response.asString());
        assertEquals(Boolean.TRUE, response.jsonPath().getBoolean("success"));
        assertEquals(message, response.jsonPath().getString("message"));

        List<String> names = response.jsonPath().getList("data.content.name", String.class);
        assertEquals(List.of(expectedPlant), names,
                "Expected only '" + expectedPlant + "' for " + key + " but got " + names);
    }

    @And("the saved M6 response {string} should succeed with message {string}")
    public void savedM6ResponseShouldSucceedWithMessage(String key, String message) {
        Response response = requireSavedResponse(key);
        assertEquals(200, response.statusCode(), "Expected HTTP 200 for " + key + ": " + response.asString());
        assertEquals(Boolean.TRUE, response.jsonPath().getBoolean("success"));
        assertEquals(message, response.jsonPath().getString("message"));
    }

    @And("the saved M6 response {string} should contain plants matching {string} and exclude {string}, {string}, and {string}")
    public void savedM6ResponseShouldMatchAndExclude(
            String key, String needle, String excluded1, String excluded2, String excluded3) {
        Response response = requireSavedResponse(key);
        List<String> names = response.jsonPath().getList("data.content.name", String.class);
        assertNotNull(names, "Expected non-null names list");
        assertFalse(names.isEmpty(), "Expected at least one plant matching '" + needle + "'");
        for (String name : names) {
            assertTrue(name.toLowerCase().contains(needle.toLowerCase()),
                    "Plant '" + name + "' does not contain '" + needle + "'");
        }
        assertFalse(names.contains(excluded1), "Did not expect '" + excluded1 + "' in " + names);
        assertFalse(names.contains(excluded2), "Did not expect '" + excluded2 + "' in " + names);
        assertFalse(names.contains(excluded3), "Did not expect '" + excluded3 + "' in " + names);
    }

    @And("the saved M6 response {string} should succeed with message {string} and contain an empty plant list")
    public void savedM6ResponseShouldContainEmptyPlantList(String key, String message) {
        Response response = requireSavedResponse(key);
        assertEquals(200, response.statusCode(), "Expected HTTP 200 for " + key + ": " + response.asString());
        assertEquals(Boolean.TRUE, response.jsonPath().getBoolean("success"));
        assertEquals(message, response.jsonPath().getString("message"));
        List<?> content = response.jsonPath().getList("data.content");
        assertNotNull(content);
        assertTrue(content.isEmpty(), "Expected empty plant list for " + key + " but got: " + content);
    }

    @And("the M6 catalog content should include {string}, {string}, and {string}")
    public void m6CatalogContentShouldIncludeThree(String p1, String p2, String p3) {
        List<String> names = context.getResponse().jsonPath().getList("data.content.name", String.class);
        assertNotNull(names);
        assertTrue(names.contains(p1), "Expected '" + p1 + "' in " + names);
        assertTrue(names.contains(p2), "Expected '" + p2 + "' in " + names);
        assertTrue(names.contains(p3), "Expected '" + p3 + "' in " + names);
    }

    @And("the M6 catalog content should not include {string}")
    public void m6CatalogContentShouldNotInclude(String excluded) {
        List<String> names = context.getResponse().jsonPath().getList("data.content.name", String.class);
        assertNotNull(names);
        assertFalse(names.contains(excluded), "Did not expect '" + excluded + "' in " + names);
    }

    @And("the M6 catalog content should be sorted by price descending with id ascending tie-break")
    public void m6CatalogSortedByPriceDescWithIdAscTieBreak() {
        List<Map<String, Object>> content = context.getResponse().jsonPath().getList("data.content");
        assertNotNull(content);
        assertTrue(content.size() >= 4, "Expected at least 4 plants for price sort verification");

        for (int i = 0; i < content.size() - 1; i++) {
            BigDecimal currentPrice = new BigDecimal(String.valueOf(content.get(i).get("price")));
            BigDecimal nextPrice = new BigDecimal(String.valueOf(content.get(i + 1).get("price")));
            int cmp = currentPrice.compareTo(nextPrice);
            assertTrue(cmp >= 0, "Prices not sorted descending at index " + i + ": "
                    + currentPrice + " before " + nextPrice);
            if (cmp == 0) {
                long currentId = ((Number) content.get(i).get("id")).longValue();
                long nextId = ((Number) content.get(i + 1).get("id")).longValue();
                assertTrue(currentId < nextId,
                        "Price tie (" + currentPrice + ") not broken by id ascending: "
                                + currentId + " before " + nextId);
            }
        }
    }

    @And("the M6 catalog price order should place {string}, {string}, {string}, and {string} in descending order")
    public void m6CatalogPriceOrderForNamedPlants(String first, String second, String third, String fourth) {
        List<String> names = context.getResponse().jsonPath().getList("data.content.name", String.class);
        int i1 = names.indexOf(first);
        int i2 = names.indexOf(second);
        int i3 = names.indexOf(third);
        int i4 = names.indexOf(fourth);
        assertTrue(i1 >= 0 && i2 >= 0 && i3 >= 0 && i4 >= 0,
                "All benchmark plants must exist in sorted response: " + names);
        assertTrue(i1 < i2 && i2 < i3 && i3 < i4,
                "Unexpected price order indices (" + i1 + ", " + i2 + ", " + i3 + ", " + i4 + ") in " + names);
    }

    @And("the M6 plant detail response should expose stock badge fields without raw quantity")
    public void m6PlantDetailResponseShouldExposeStockBadgeWithoutRawQuantity() {
        Map<String, Object> data = context.getResponse().jsonPath().getMap("data");
        assertNotNull(data);
        assertNotNull(data.get("stockStatus"));
        assertNotNull(data.get("stockLabel"));
        assertNotNull(data.get("canBuy"));
        assertFalse(data.containsKey("quantity"), "Plant details must not expose raw quantity: " + data);
    }

    @And("the M6 plant detail response should hide availableQuantity and contain no username")
    public void m6PlantDetailShouldHideAvailableQuantityAndNoUsername() {
        Map<String, Object> data = context.getResponse().jsonPath().getMap("data");
        assertNotNull(data);
        assertNull(data.get("availableQuantity"), "Expected availableQuantity to be null/absent: " + data);
        assertFalse(data.containsKey("quantity"), "Plant details must not expose raw quantity: " + data);
        assertFalse(data.containsKey("username"), "Public plant details must not contain username: " + data);
    }

    @And("the M6 plant detail response should hide availableQuantity and not expose stock count {int}")
    public void m6PlantDetailShouldHideAvailableQuantityAndNotExposeStockCount(int hiddenStock) {
        Map<String, Object> data = context.getResponse().jsonPath().getMap("data");
        assertNotNull(data);
        assertNull(data.get("availableQuantity"), "Expected availableQuantity to be null/absent: " + data);
        assertFalse(data.containsKey("quantity"), "Plant details must not expose raw quantity: " + data);
        assertFalse(String.valueOf(data.get("stockLabel")).contains(String.valueOf(hiddenStock)),
                "stockLabel must not expose exact quantity " + hiddenStock + ": " + data.get("stockLabel"));
    }

    @And("the M6 stock of plant {string} should have decreased by {int}")
    public void m6StockOfPlantShouldHaveDecreasedBy(String plantName, int expectedDelta) {
        long plantId = dataSeeder.getPlantId(plantName);
        int currentStock = apiClient.getAdminPlantQuantity(adminToken(), plantId);
        int expectedStock = context.getInitialStock() - expectedDelta;
        assertEquals(expectedStock, currentStock,
                "Expected stock of '" + plantName + "' to decrease from "
                        + context.getInitialStock() + " to " + expectedStock + " but was " + currentStock);
    }

    @And("the M6 stock of plant {string} should remain unchanged")
    public void m6StockOfPlantShouldRemainUnchanged(String plantName) {
        long plantId = dataSeeder.getPlantId(plantName);
        int currentStock = apiClient.getAdminPlantQuantity(adminToken(), plantId);
        assertEquals(context.getInitialStock().intValue(), currentStock,
                "Expected stock of '" + plantName + "' to remain " + context.getInitialStock()
                        + " but was " + currentStock);
    }

    @And("the M6 API response errors should contain only the quantity field without a stock message")
    public void m6ApiErrorsShouldContainOnlyQuantityWithoutStockMessage() {
        Map<String, Object> errors = context.getResponse().jsonPath().getMap("errors");
        assertNotNull(errors, "Expected errors map in response: " + context.getResponse().asString());
        assertEquals(1, errors.size(), "Expected only 1 field error, got: " + errors);
        assertTrue(errors.containsKey("quantity"), "Expected errors.quantity in " + errors);
        String body = context.getResponse().asString().toLowerCase();
        assertFalse(body.contains("available in stock"), "Did not expect stock message in: " + body);
        assertFalse(body.contains("greater than 0"), "Did not expect >0 message in: " + body);
    }

    @Then("the saved M6 purchases response {string} should have size {int}, UTC dates, include {string}, and exclude {string}")
    public void savedM6PurchasesResponseShouldMatchIsolationRules(
            String key, int expectedSize, String includedPlant, String excludedPlant) {
        Response response = requireSavedResponse(key);
        assertEquals(200, response.statusCode(), "Expected HTTP 200 for " + key + ": " + response.asString());
        assertEquals(Boolean.TRUE, response.jsonPath().getBoolean("success"));
        assertEquals("Purchases retrieved successfully", response.jsonPath().getString("message"));
        assertEquals(expectedSize, response.jsonPath().getInt("data.size"));

        List<Map<String, Object>> content = response.jsonPath().getList("data.content");
        assertNotNull(content);
        assertFalse(content.isEmpty(), "Expected purchases for " + key);

        List<String> plantNames = content.stream().map(m -> String.valueOf(m.get("plantName"))).toList();
        assertTrue(plantNames.contains(includedPlant), "Expected '" + includedPlant + "' in " + plantNames);
        assertFalse(plantNames.contains(excludedPlant), "Did not expect '" + excludedPlant + "' in " + plantNames);

        for (Map<String, Object> row : content) {
            String date = String.valueOf(row.get("purchaseDate"));
            assertTrue(date.endsWith("Z"), "Expected UTC ISO-8601 date ending with Z, got: " + date);
        }
    }

    @And("the M6 purchases list should not contain the tracked purchase ID")
    public void m6PurchasesListShouldNotContainTrackedPurchaseId() {
        Long deletedId = context.getTrackedPurchaseId();
        List<Map<String, Object>> content = context.getResponse().jsonPath().getList("data.content");
        assertNotNull(content);
        boolean found = content.stream()
                .map(row -> ((Number) row.get("id")).longValue())
                .anyMatch(id -> id.equals(deletedId));
        assertFalse(found, "Deleted purchase id=" + deletedId + " still appeared in My Purchases");
    }

    private Response requireSavedResponse(String key) {
        Response response = context.getNamedResponses().get(key);
        assertNotNull(response, "No saved M6 response found under key '" + key + "'");
        return response;
    }
}

