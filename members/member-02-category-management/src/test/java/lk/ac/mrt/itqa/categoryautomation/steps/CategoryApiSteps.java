package lk.ac.mrt.itqa.categoryautomation.steps;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Then;
import io.restassured.response.Response;

import java.util.List;
import java.util.Map;

import static lk.ac.mrt.itqa.categoryautomation.support.AdminApi.*;
import lk.ac.mrt.itqa.categoryautomation.support.AdminApi;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

public class CategoryApiSteps {
    private AdminApi api;

    @Before("@original_api or @api_regression")
    public void authenticate() {
        api = new AdminApi();
    }

    @After("@original_api or @api_regression")
    public void cleanup() {
        if (api != null) {
            api.cleanUp();
        }
    }

    @Then("category list defaults to first page, 10 items, ID ascending")
    public void defaultList() {
        int current = total();
        assumeTrue("Requires exactly 13 categories. Found " + current + " and existing records are preserved", current <= 13);
        int missing = 13 - current;
        for (int i = 0; i < missing; i++) {
            api.fixture(unique("Page"), null);
        }
        List<Long> expected = api.request().queryParam("size", 13).get(CATEGORIES)
                .then().statusCode(200).body("data.totalElements", equalTo(13))
                .extract().jsonPath().getList("data.content.id", Long.class)
                .stream().sorted().limit(10).toList();
        List<Long> actual = result(api.request().get(CATEGORIES), 200, true, "Categories retrieved successfully")
                .then().body("data.page", equalTo(1)).body("data.size", equalTo(10))
                .extract().jsonPath().getList("data.content.id", Long.class);
        assertEquals(expected, actual);
    }

    @Then("^trim leading/trailing spaces before API category-name validation$")
    public void trimBeforeValidation() {
        requireRootAbsent("Greenhouse");
        long id = created("  Greenhouse  ", "Greenhouse", null);
        categoryDetails(id, "Greenhouse", null);
    }

    @Then("allow identical category names under different main parents")
    public void reuseNameAcrossParents() {
        long firstId = WORKBOOK_BASELINE ? api.existing("Indoor", null) : api.fixture(unique("In"), null);
        long secondId = WORKBOOK_BASELINE ? api.existing("Outdoor", null) : api.fixture(unique("Out"), null);
        long original = WORKBOOK_BASELINE ? api.existing("Ferns", firstId) : api.fixture("Ferns", firstId);
        long added = created("Ferns", "Ferns", secondId);
        assertNotEquals(original, added);
        categoryDetails(original, "Ferns", firstId);
        categoryDetails(added, "Ferns", secondId);
    }

    @Then("reject a parent-category ID that does not exist")
    public void rejectMissingParent() {
        requireAbsent("Lianas");
        assumeTrue("Category ID 99999 must be absent", api.get(99999).statusCode() == 404);
        validation(api.create(category("Lianas", 99999L)), 400, "parentId", "Parent category not found");
        assertTrue(api.search("Lianas").isEmpty());
    }

    @Then("reject self-parenting when editing a category")
    public void rejectSelfParent() {
        String name = WORKBOOK_BASELINE ? "Indoor" : unique("In");
        if (WORKBOOK_BASELINE) {
            api.temporarilyRename(api.existing(name, null), name, "IndoorBase", null);
        }
        long id = api.fixture(name, null);
        validation(api.update(id, name, id), 400, "parentId", "A category cannot be its own parent");
        categoryDetails(id, name, null);
    }

    @Then("create a valid main category with minimum-length name")
    public void createMinimumName() {
        requireRootAbsent("Her");
        long id = created("Her", "Her", null);
        categoryDetails(id, "Her", null);
    }

    @Then("create valid sub-category under a main category")
    public void createSubCategory() {
        String parentName = WORKBOOK_BASELINE ? "Indoor" : unique("In");
        long parent = WORKBOOK_BASELINE ? api.existing(parentName, null) : api.fixture(parentName, null);
        if (WORKBOOK_BASELINE) {
            api.temporarilyRename(api.existing("Ferns", parent), "Ferns", "Fronds", parent);
        }
        Response response = result(api.create(category("Ferns", parent)), 201, true, "Category created successfully");
        response.then().body("data.name", equalTo("Ferns")).body("data.parentName", equalTo(parentName));
        assertEquals(parent, response.jsonPath().getLong("data.parentId"));
        Number id = response.path("data.id");
        assertNotNull("Expected a newly created category ID", id);
        categoryDetails(id.longValue(), "Ferns", parent);
        categoryDetails(parent, parentName, null);
    }

    @Then("reject missing category name")
    public void rejectMissingName() {
        int before = total();
        Map<String, Object> requestBody = category(null, null);
        requestBody.remove("name");
        validation(api.create(requestBody), 400, "name", "Category name is required");
        assertEquals(before, total());
    }

    @Then("^reject category name below minimum [(]2 characters[)]$")
    public void rejectShortName() {
        int before = total();
        validation(api.create(category("AB", null)), 400, "name", "Category name must be between 3 and 10 characters");
        assertEquals(before, total());
    }

    @Then("reject promoting a plant-containing sub-category to a main category")
    public void rejectPromotion() {
        long parent = WORKBOOK_BASELINE ? api.existing("Indoor", null) : api.fixture(unique("In"), null);
        long child = WORKBOOK_BASELINE ? api.existing("Ferns", parent) : api.fixture("Ferns", parent);
        long plant = WORKBOOK_BASELINE ? api.existingPlant(child) : api.plant(child);
        validation(api.update(child, "Ferns", null), 400, "parentId", "A category with plants must stay a sub-category");
        categoryDetails(child, "Ferns", parent);
        api.request().get("/api/admin/plants/{id}", plant)
                .then().statusCode(200).body("data.categoryId", equalTo((int) child));
    }

    @Then("reject same-parent duplicate ignoring case")
    public void rejectDuplicate() {
        String name = WORKBOOK_BASELINE ? "Indoor" : unique("Indoor");
        long id = WORKBOOK_BASELINE ? api.existing(name, null) : api.fixture(name, null);
        validation(api.create(category(name.toLowerCase(java.util.Locale.ROOT), null)),
                409, "name", "Category name already exists");
        assertEquals(List.of(id), api.categoryIds(name, null));
        categoryDetails(id, name, null);
    }

    @Then("reject a sub-category as the parent of another sub-category")
    public void rejectThirdLevel() {
        long child = WORKBOOK_BASELINE ? api.existing("Ferns", api.existing("Indoor", null))
                : api.fixture("Ferns", api.fixture(unique("In"), null));
        int before = total();
        validation(api.create(category("Moss", child)), 400, "parentId", "Parent category must be a main category");
        assertEquals(before, total());
    }

    @Then("reject moving main category with children under another parent")
    public void rejectMovingRootWithChildren() {
        String root = WORKBOOK_BASELINE ? "Indoor" : unique("Indoor");
        long first = WORKBOOK_BASELINE ? api.existing(root, null) : api.fixture(root, null);
        long second = WORKBOOK_BASELINE ? api.existing("Outdoor", null) : api.fixture(unique("Out"), null);
        long child = WORKBOOK_BASELINE ? api.existing("Ferns", first) : api.fixture("Ferns", first);
        validation(api.update(first, root, second), 400, "parentId",
                "A category with sub-categories cannot be moved under another category");
        categoryDetails(first, root, null);
        categoryDetails(child, "Ferns", first);
    }

    @Then("reject deleting a category with two sub-categories")
    public void rejectDeletingParent() {
        String name = WORKBOOK_BASELINE ? "Indoor" : unique("Indoor");
        long parent = WORKBOOK_BASELINE ? api.existing(name, null) : api.fixture(name, null);
        long first = WORKBOOK_BASELINE ? api.existing("Ferns", parent) : api.fixture("Ferns", parent);
        long second = WORKBOOK_BASELINE ? api.existing("Foliage", parent) : api.fixture("Foliage", parent);
        result(api.delete(parent), 409, false, "Category cannot be deleted because it has 2 sub-categories.");
        categoryDetails(parent, name, null);
        categoryDetails(first, "Ferns", parent);
        categoryDetails(second, "Foliage", parent);
    }

    @Then("delete unused category")
    public void deleteUnused() {
        long id = api.fixture(WORKBOOK_BASELINE ? "Temporary" : unique("Temp"), null);
        result(api.delete(id), 200, true, "Category deleted successfully").then().body("data", nullValue());
        result(api.get(id), 404, false, "Category not found");
    }

    @Then("an extreme category page returns an empty successful result")
    public void extremePage() {
        result(api.request().queryParam("page", Integer.MAX_VALUE).get(CATEGORIES),
                200, true, "Categories retrieved successfully").then().body("data.content", empty());
    }

    private int total() {
        return api.categoryCount();
    }

    private void requireRootAbsent(String name) {
        assumeTrue("Root category " + name + " must be absent before the scenario", api.categoryIds(name, null).isEmpty());
    }

    private void requireAbsent(String name) {
        assumeTrue(name + " must be absent before the scenario",
                api.search(name).stream().noneMatch(row -> name.equalsIgnoreCase((String) row.get("name"))));
    }

    private long created(String input, String expected, Long parent) {
        Response response = result(api.create(category(input, parent)), 201, true, "Category created successfully");
        response.then().body("data.name", equalTo(expected)).body("data.parentId",
                parent == null ? nullValue() : equalTo(parent.intValue()));
        Number id = response.path("data.id");
        assertTrue("Expected a newly created ID", id != null && id.longValue() > 0);
        return id.longValue();
    }

    private void categoryDetails(long id, String name, Long parent) {
        api.get(id).then().statusCode(200).body("success", equalTo(true))
                .body("data.id", equalTo((int) id)).body("data.name", equalTo(name))
                .body("data.parentId", parent == null ? nullValue() : equalTo(parent.intValue()));
    }

    private static void validation(Response response, int status, String field, String message) {
        result(response, status, false, "Validation failed").then().body("errors." + field, equalTo(message));
    }

    private static Response result(Response response, int status, boolean success, String message) {
        return response.then().statusCode(status).body("success", equalTo(success))
                .body("message", equalTo(message)).extract().response();
    }
}
