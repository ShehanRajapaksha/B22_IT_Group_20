package com.sparkz.qa_automation.steps.m3;

import com.sparkz.qa_automation.api.M3ApiHelper;
import com.sparkz.qa_automation.api.endpoints.M3Endpoints;
import com.sparkz.qa_automation.context.M3TestContext;
import com.sparkz.qa_automation.context.M3TestContext.PlantSnapshot;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Member 3 Admin Plant Management API scenarios (M3_API_01..M3_API_15).
 */
public class M3ApiSteps {

    @Autowired
    private M3TestContext m3Context;

    @Autowired
    private M3ApiHelper m3Api;

    private long[] ensureIndoorHierarchy() {
        String token = m3Context.getAdminToken();
        long indoorId = m3Api.ensureMainCategory(token, "Indoor");
        long fernsId = m3Api.ensureSubCategory(token, "Ferns", indoorId);
        long succulentId = m3Api.ensureSubCategory(token, "Succulent", indoorId);
        m3Context.setMainCategoryId(indoorId);
        m3Context.setSubCategoryId(succulentId);
        m3Context.setSecondSubCategoryId(fernsId);
        return new long[]{indoorId, fernsId, succulentId};
    }

    private void trackCreatedIdIfPresent(Response response) {
        if (response.statusCode() == 200 || response.statusCode() == 201) {
            Number id = response.jsonPath().get("data.id");
            if (id != null) {
                m3Context.getCreatedPlantIds().add(id.longValue());
            }
        }
    }

    @Given("an Admin bearer token is ready for plant API tests")
    public void adminBearerTokenReady() {
        m3Context.setAdminToken(m3Api.loginAsAdmin());
    }

    @And("sub-category {string} ID is resolved for plant API tests")
    public void resolveSubCategoryId(String subCategoryName) {
        long[] cats = ensureIndoorHierarchy();
        m3Context.setSubCategoryId(cats[2]);
    }

    @And("main category {string} ID is resolved for plant API tests")
    public void resolveMainCategoryId(String mainCategoryName) {
        long[] cats = ensureIndoorHierarchy();
        m3Context.setMainCategoryId(cats[0]);
    }

    @And("a unique plant name with prefix {string} is prepared for cleanup")
    public void prepareUniquePlantNameForApi(String prefix) {
        String name = m3Api.uniqueName(prefix);
        m3Context.setTargetPlantName(name);
        m3Context.getCleanupPlantNames().add(name);
    }

    @And("baseline plant {string} and sub-category {string} exist for plant API tests")
    public void ensureBaselinePlantAndSubCategory(String plantName, String subCategoryName) {
        long[] cats = ensureIndoorHierarchy();
        m3Api.ensurePlantExists(m3Context.getAdminToken(), plantName, cats[2], "15.00", 8);
    }

    @And("I record the current total plant count via API")
    public void recordCurrentTotalPlantCount() {
        m3Context.setInitialPlantCount(m3Api.getTotalPlantCount(m3Context.getAdminToken()));
    }

    @And("baseline plant {string} is snapshotted for API restoration")
    public void snapshotBaselinePlantForApi(String plantName) {
        long[] cats = ensureIndoorHierarchy();
        long id = m3Api.ensurePlantExists(m3Context.getAdminToken(), plantName, cats[2], "15.00", 8);
        PlantSnapshot snapshot = m3Api.getPlantSnapshot(m3Context.getAdminToken(), id);
        m3Context.getOriginalPlantSnapshots().put(id, snapshot);
        m3Context.setTargetPlantId(id);
        m3Context.setTargetPlantName(snapshot.name());
    }

    @And("main category {string} has sub-categories {string} and {string} each with at least one plant via API")
    public void ensureMainCategorySubCategoriesPopulated(String mainName, String sub1, String sub2) {
        String token = m3Context.getAdminToken();
        long mainId = m3Api.ensureMainCategory(token, mainName);
        long sub1Id = m3Api.ensureSubCategory(token, sub1, mainId);
        long sub2Id = m3Api.ensureSubCategory(token, sub2, mainId);
        m3Context.setMainCategoryId(mainId);
        m3Context.setSecondSubCategoryId(sub1Id);
        m3Context.setSubCategoryId(sub2Id);

        List<Map<String, Object>> plants = m3Api.listAllPlants(token);
        if (plants.stream().noneMatch(p -> m3Api.toLong(p.get("categoryId")) == sub1Id)) {
            long id = m3Api.createPlant(token, m3Api.uniqueName("M3 ApiSub1"), sub1Id, "20.00", 6);
            m3Context.getCreatedPlantIds().add(id);
        }
        if (plants.stream().noneMatch(p -> m3Api.toLong(p.get("categoryId")) == sub2Id)) {
            long id = m3Api.createPlant(token, m3Api.uniqueName("M3 ApiSub2"), sub2Id, "18.00", 8);
            m3Context.getCreatedPlantIds().add(id);
        }
    }

    @And("a plant with at least one sale record is prepared for API delete restriction test")
    public void preparePlantWithSaleRecord() {
        String token = m3Context.getAdminToken();
        Long existingWithSale = m3Api.findAnyPlantIdWithSales(token);
        if (existingWithSale != null) {
            m3Context.setTargetPlantId(existingWithSale);
            return;
        }
        long[] cats = ensureIndoorHierarchy();
        long plantId = m3Api.createPlant(token, m3Api.uniqueName("M3 Sold"), cats[2], "15.50", 5);
        m3Context.getCreatedPlantIds().add(plantId);
        m3Api.ensurePlantHasSale(token, plantId, m3Context.getCreatedSaleIds());
        m3Context.setTargetPlantId(plantId);
    }

    @And("a temporary plant without sales is created via API")
    public void createTempPlantWithoutSales() {
        long[] cats = ensureIndoorHierarchy();
        String name = m3Api.uniqueName("M3 DelApi");
        long id = m3Api.createPlant(m3Context.getAdminToken(), name, cats[2], "12.50", 10);
        m3Context.setTargetPlantId(id);
        m3Context.setTargetPlantName(name);
        m3Context.getCreatedPlantIds().add(id);
    }

    @When("I send a POST request to {string} with prepared name, Succulent category, numeric price {double}, and quantity {int}")
    public void postPreparedPlantNumericPrice(String path, double price, int quantity) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", m3Context.getTargetPlantName());
        body.put("categoryId", m3Context.getSubCategoryId());
        body.put("price", price);
        body.put("quantity", quantity);
        Response response = m3Api.post(path, body, m3Context.getAdminToken());
        trackCreatedIdIfPresent(response);
        m3Context.setResponse(response);
    }

    @When("I send a POST request to {string} with name {string}, Succulent category, numeric price {double}, and quantity {int}")
    public void postNamedPlantNumericPrice(String path, String name, double price, int quantity) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("categoryId", m3Context.getSubCategoryId());
        body.put("price", price);
        body.put("quantity", quantity);
        Response response = m3Api.post(path, body, m3Context.getAdminToken());
        trackCreatedIdIfPresent(response);
        m3Context.setResponse(response);
    }

    @When("I send a POST request to {string} with prepared name, Succulent category, text price {string}, and quantity {int}")
    public void postPreparedPlantTextPrice(String path, String priceText, int quantity) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", m3Context.getTargetPlantName());
        body.put("categoryId", m3Context.getSubCategoryId());
        body.put("price", priceText);
        body.put("quantity", quantity);
        Response response = m3Api.post(path, body, m3Context.getAdminToken());
        trackCreatedIdIfPresent(response);
        m3Context.setResponse(response);
    }

    @When("I send a POST request to {string} with name {string}, Succulent category, numeric price {double}, and decimal quantity {double}")
    public void postNamedPlantDecimalQty(String path, String name, double price, double quantity) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("categoryId", m3Context.getSubCategoryId());
        body.put("price", price);
        body.put("quantity", quantity);
        Response response = m3Api.post(path, body, m3Context.getAdminToken());
        trackCreatedIdIfPresent(response);
        m3Context.setResponse(response);
    }

    @When("I send a POST request to {string} with name {string}, Indoor main category, numeric price {double}, and quantity {int}")
    public void postPlantUnderMainCategory(String path, String name, double price, int quantity) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("categoryId", m3Context.getMainCategoryId());
        body.put("price", price);
        body.put("quantity", quantity);
        Response response = m3Api.post(path, body, m3Context.getAdminToken());
        trackCreatedIdIfPresent(response);
        m3Context.setResponse(response);
    }

    @When("I send a PUT request to update {string} keeping its name with price {string} and quantity {int}")
    public void putPlantKeepingOwnName(String plantName, String priceText, int quantity) {
        PlantSnapshot snapshot = m3Context.getOriginalPlantSnapshots().get(m3Context.getTargetPlantId());
        Map<String, Object> body = Map.of(
                "name", snapshot.name(),
                "categoryId", snapshot.categoryId(),
                "price", priceText,
                "quantity", quantity);
        Response response = m3Api.putById(M3Endpoints.ADMIN_PLANT_BY_ID, snapshot.id(), body, m3Context.getAdminToken());
        m3Context.setResponse(response);
    }

    @When("I send a GET request to {string} with query param {string} = {string}")
    public void getPlantsWithQueryParam(String path, String param, String value) {
        Response response = m3Api.get(path, m3Context.getAdminToken(), Map.of(param, value));
        m3Context.setResponse(response);
    }

    @When("I send a GET request to {string} filtered by main category {string}")
    public void getPlantsFilteredByMainCategory(String path, String mainName) {
        Response response = m3Api.get(
                path, m3Context.getAdminToken(), Map.of("categoryId", m3Context.getMainCategoryId()));
        m3Context.setResponse(response);
    }

    @When("I send a DELETE request for that plant via API")
    public void deleteTargetPlantViaApi() {
        Response response = m3Api.deleteById(
                M3Endpoints.ADMIN_PLANT_BY_ID, m3Context.getTargetPlantId(), m3Context.getAdminToken());
        m3Context.setResponse(response);
    }

    @When("I send a GET request for that plant via API")
    public void getTargetPlantViaApi() {
        Response response = m3Api.getById(
                M3Endpoints.ADMIN_PLANT_BY_ID, m3Context.getTargetPlantId(), m3Context.getAdminToken());
        m3Context.setResponse(response);
    }

    @Then("the plant API status code should be {int}")
    public void assertPlantApiStatus(int expectedStatus) {
        assertEquals(expectedStatus, m3Context.getResponse().statusCode(),
                "Unexpected status code. Body: " + m3Context.getResponse().asString());
    }

    @And("the plant API field {string} should be true")
    public void assertPlantApiFieldTrue(String jsonPath) {
        assertEquals(Boolean.TRUE, m3Context.getResponse().jsonPath().getBoolean(jsonPath));
    }

    @And("the plant API field {string} should be false")
    public void assertPlantApiFieldFalse(String jsonPath) {
        assertEquals(Boolean.FALSE, m3Context.getResponse().jsonPath().getBoolean(jsonPath));
    }

    @And("the plant API field {string} should be {string}")
    public void assertPlantApiFieldString(String jsonPath, String expectedValue) {
        assertEquals(expectedValue, m3Context.getResponse().jsonPath().getString(jsonPath),
                "Mismatch for field '" + jsonPath + "' in body: " + m3Context.getResponse().asString());
    }

    @And("the plant API field {string} should start with {string}")
    public void assertPlantApiFieldStartsWith(String jsonPath, String prefix) {
        String actual = m3Context.getResponse().jsonPath().getString(jsonPath);
        assertTrue(actual != null && actual.startsWith(prefix),
                "Expected '" + jsonPath + "' to start with '" + prefix + "' but was: " + actual);
    }

    @And("the plant API decimal field {string} should be {string}")
    public void assertPlantApiDecimalField(String jsonPath, String expectedValue) {
        String raw = m3Context.getResponse().jsonPath().getString(jsonPath);
        BigDecimal actual = new BigDecimal(raw).setScale(2, RoundingMode.HALF_UP);
        BigDecimal expected = new BigDecimal(expectedValue).setScale(2, RoundingMode.HALF_UP);
        assertEquals(expected, actual, "Decimal mismatch for '" + jsonPath + "'");
    }

    @And("the plant API integer field {string} should be {int}")
    public void assertPlantApiIntField(String jsonPath, int expectedValue) {
        assertEquals(expectedValue, m3Context.getResponse().jsonPath().getInt(jsonPath));
    }

    @And("the total plant count via API should remain unchanged")
    public void assertTotalPlantCountUnchanged() {
        int current = m3Api.getTotalPlantCount(m3Context.getAdminToken());
        assertEquals(m3Context.getInitialPlantCount(), current, "Plant count should not have changed");
    }

    @And("no plant named {string} should exist via API")
    public void assertNoPlantNamed(String plantName) {
        assertNull(m3Api.findPlantByExactName(m3Context.getAdminToken(), plantName),
                "Plant '" + plantName + "' should not exist");
    }

    @And("the response should contain plants from both sub-categories sorted by name ascending with at most {int} items")
    public void assertMainCategoryFilteredResults(int maxItems) {
        List<Map<String, Object>> content = m3Context.getResponse().jsonPath().getList("data.content");
        assertTrue(content != null && !content.isEmpty(), "Expected filtered plants in data.content");
        assertTrue(content.size() <= maxItems, "Expected at most " + maxItems + " items per page");

        long sub1 = m3Context.getSecondSubCategoryId();
        long sub2 = m3Context.getSubCategoryId();
        Set<Long> returnedCategoryIds = content.stream()
                .map(p -> m3Api.toLong(p.get("categoryId")))
                .collect(Collectors.toSet());
        assertTrue(returnedCategoryIds.contains(sub1) && returnedCategoryIds.contains(sub2),
                "Expected plants from both sub-categories (" + sub1 + ", " + sub2 + "), got: " + returnedCategoryIds);

        List<String> actualNames = content.stream()
                .map(p -> String.valueOf(p.get("name")))
                .toList();
        List<String> sortedNames = new ArrayList<>(actualNames);
        sortedNames.sort(Comparator.comparing(String::toLowerCase));
        assertEquals(sortedNames, actualNames, "Filtered plants should be sorted by name ascending");
        assertFalse(returnedCategoryIds.stream().anyMatch(id -> id != sub1 && id != sub2 && id.equals(m3Context.getMainCategoryId())),
                "Main category itself must not be directly assigned to plants");
    }
}
