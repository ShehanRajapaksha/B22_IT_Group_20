package lk.ac.mrt.itqa.categoryautomation.steps;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.cucumber.java.en.Then;
import lk.ac.mrt.itqa.categoryautomation.pages.CategoryPage;
import lk.ac.mrt.itqa.categoryautomation.pages.CategoryPage.Row;
import lk.ac.mrt.itqa.categoryautomation.support.AdminApi;
import lk.ac.mrt.itqa.categoryautomation.support.Browsers;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static lk.ac.mrt.itqa.categoryautomation.pages.CategoryPage.LIST;
import static lk.ac.mrt.itqa.categoryautomation.support.AdminApi.CATEGORIES;
import static lk.ac.mrt.itqa.categoryautomation.support.AdminApi.WORKBOOK_BASELINE;
import static lk.ac.mrt.itqa.categoryautomation.support.AdminApi.unique;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

public class CategoryUiSteps {
    private AdminApi api;
    private WebDriver driver;
    private CategoryPage page;

    @Before("@original_ui or @ui_regression")
    public void setup() {
        api = new AdminApi();
        driver = Browsers.chrome();
        page = new CategoryPage(driver);
        page.login();
    }

    @After("@original_ui or @ui_regression")
    public void teardown(Scenario scenario) {
        try {
            if (driver != null && scenario.isFailed()) {
                try {
                    scenario.attach(((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES),
                            "image/png", "Browser failure");
                } catch (WebDriverException error) {
                    scenario.log("Browser screenshot unavailable: " + error.getClass().getSimpleName());
                }
            }
        } finally {
            try {
                if (driver != null) {
                    driver.quit();
                }
            } finally {
                if (api != null) {
                    api.cleanUp();
                }
            }
        }
    }

    @Then("the first category page shows ten records and the second shows three in ID order")
    public void pagination() {
        int current = total();
        assumeTrue("Requires exactly 13 categories. Found " + current + " and existing records are preserved", current <= 13);
        for (int i = current; i < 13; i++) {
            api.fixture(unique("Page"), null);
        }
        assertEquals("Pagination fixture count", 13, total());
        page.open("");
        List<Long> ids = new ArrayList<>(page.rows().stream().map(Row::id).toList());
        assertEquals(10, ids.size());
        page.page(2);
        List<Long> remaining = page.rows().stream().map(Row::id).toList();
        assertEquals(3, remaining.size());
        ids.addAll(remaining);
        List<Long> allIds = api.request().queryParam("size", 13).get(CATEGORIES).then().statusCode(200)
                .extract().jsonPath().getList("data.content.id", Long.class);
        assertEquals(allIds.stream().sorted().toList(), ids);
        assertEquals(13, ids.stream().distinct().count());
    }

    @Then("mixed-case partial search finds Indoor and excludes Outdoor")
    public void mixedCaseSearch() {
        for (String name : List.of("Indoor", "Outdoor")) {
            if (matches(name, null).isEmpty()) {
                api.fixture(name, null);
            }
        }
        page.open("");
        page.search("iNd");
        List<Row> rows = allPages(api.search("iNd").size());
        assertTrue(rows.stream().anyMatch(row -> row.name().equals("Indoor")));
        assertTrue(rows.stream().noneMatch(row -> row.name().equals("Outdoor")));
        assertTrue(rows.stream().allMatch(row -> row.name().toLowerCase(Locale.ROOT).contains("ind")));
    }

    @Then("selecting a parent shows only its children")
    public void filterByParent() {
        String indoor = WORKBOOK_BASELINE ? "Indoor" : unique("Indoor");
        String outdoor = WORKBOOK_BASELINE ? "Outdoor" : unique("Outdoor");
        long parent = WORKBOOK_BASELINE ? api.existing(indoor, null) : api.fixture(indoor, null);
        long other = WORKBOOK_BASELINE ? api.existing(outdoor, null) : api.fixture(outdoor, null);
        long ferns = WORKBOOK_BASELINE ? api.existing("Ferns", parent) : api.fixture("Ferns", parent);
        long foliage = WORKBOOK_BASELINE ? api.existing("Foliage", parent) : api.fixture("Foliage", parent);
        if (!WORKBOOK_BASELINE) {
            api.fixture("Shrubs", other);
        }
        page.open("");
        page.filterParent(parent);
        assertEquals(List.of(new Row(ferns, "Ferns", indoor), new Row(foliage, "Foliage", indoor)), page.rows());
    }

    @Then("sorting by parent puts roots first ascending and last descending with ID tie breaks")
    public void parentSorting() {
        if (!WORKBOOK_BASELINE) {
            long indoor = api.fixture(unique("Indoor"), null);
            long outdoor = api.fixture(unique("Outdoor"), null);
            api.fixture("Ferns", indoor);
            api.fixture("Foliage", indoor);
            api.fixture("Shrubs", outdoor);
        }
        int total = total();
        page.open("");
        List<Row> unsorted = allPages(total);
        assertEquals(total, unsorted.size());
        assertEquals(total, unsorted.stream().map(Row::id).distinct().count());
        Comparator<Row> byParent = Comparator.comparing(Row::parent,
                Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER));
        page.sortParent();
        assertEquals(unsorted.stream().sorted(byParent.thenComparingLong(Row::id)).toList(), allPages(total));
        page.sortParent();
        assertEquals(unsorted.stream().sorted(byParent.reversed().thenComparingLong(Row::id)).toList(), allPages(total));
    }

    @Then("a search with no matching categories shows No category found")
    public void emptyList() {
        assumeTrue("The original no-match search must have zero matches", api.search("ZZNoMatch987").isEmpty());
        page.open("");
        page.search("ZZNoMatch987");
        assertEquals("No category found", page.emptyText());
        assertTrue(page.rows().isEmpty());
    }

    @Then("saving Greenhouse with surrounding spaces creates a trimmed main category")
    public void createTrimmed() {
        assertCreated("  Greenhouse  ", "Greenhouse", null, null);
    }

    @Then("saving Shade under an existing main category displays its parent")
    public void createChild() {
        String name = WORKBOOK_BASELINE ? "Indoor" : unique("Indoor");
        long parent = WORKBOOK_BASELINE ? api.existing(name, null) : api.fixture(name, null);
        assertCreated("Shade", "Shade", parent, name);
    }

    @Then("saving a blank category name shows the required field error without adding a row")
    public void blankName() {
        assertNameError("", "Category name is required");
    }

    @Then("saving an eleven-character category name shows the length error without adding a row")
    public void longName() {
        assertNameError("ABCDEFGHIJK", "Category name must be between 3 and 10 characters");
    }

    @Then("saving a lowercase duplicate under the same parent shows the duplicate error")
    public void duplicateName() {
        String name = WORKBOOK_BASELINE ? "Indoor" : unique("Indoor");
        long id = WORKBOOK_BASELINE ? api.existing(name, null) : api.fixture(name, null);
        assertNameError(name.toLowerCase(Locale.ROOT), "Category name already exists");
        assertEquals(List.of(id), matches(name, null));
    }

    @Then("the edit parent dropdown lists main categories and excludes the edited category")
    public void dropdown() {
        String indoor = WORKBOOK_BASELINE ? "Indoor" : unique("Indoor");
        String outdoor = WORKBOOK_BASELINE ? "Outdoor" : unique("Outdoor");
        long edited = WORKBOOK_BASELINE ? api.existing(indoor, null) : api.fixture(indoor, null);
        long child = api.fixture("Ferns", WORKBOOK_BASELINE ? api.existing(outdoor, null) : api.fixture(outdoor, null));
        List<String> mains = api.request().get(CATEGORIES + "/main").then().statusCode(200)
                .extract().jsonPath().getList("data.name", String.class);
        List<String> expected = new ArrayList<>(List.of("None (main category)"));
        expected.addAll(mains.stream().filter(name -> !name.equals(indoor)).toList());
        page.form(edited);
        assertEquals(expected, page.parentOptions());
        assertTrue(page.parentOptions().contains(outdoor));
        assertFalse(page.parentOptions().contains(indoor));
        assertFalse("Child " + child + " must not appear in the parent dropdown", page.parentOptions().contains("Ferns"));
    }

    @Then("editing an unused main category saves the new name on the same record")
    public void edit() {
        String oldName = WORKBOOK_BASELINE ? "Shade" : unique("Shade");
        String newName = WORKBOOK_BASELINE ? "Forest" : unique("Forest");
        long id;
        if (WORKBOOK_BASELINE) {
            id = api.existing(newName, null);
            api.temporarilyRename(id, newName, oldName, null);
        } else {
            id = api.fixture(oldName, null);
        }
        page.form(id);
        page.save(newName, null);
        assertEquals("Category updated successfully", page.alert("success"));
        assertEquals(LIST, page.path());
        page.search(newName);
        assertEquals(List.of(new Row(id, newName, null)), page.rows());
        assertTrue(matches(oldName, null).isEmpty());
    }

    @Then("clearing the parent of a category containing a plant shows the parent field error")
    public void rejectPromotion() {
        String parent = WORKBOOK_BASELINE ? "Indoor" : unique("Indoor");
        long parentId = WORKBOOK_BASELINE ? api.existing(parent, null) : api.fixture(parent, null);
        long child = WORKBOOK_BASELINE ? api.existing("Ferns", parentId) : api.fixture("Ferns", parentId);
        long plant = WORKBOOK_BASELINE ? api.existingPlant(child) : api.plant(child);
        page.form(child);
        page.save("Ferns", null);
        assertEquals("A category with plants must stay a sub-category", page.fieldError("parent"));
        assertEquals(LIST + "/edit/" + child, page.path());
        api.get(child).then().statusCode(200).body("data.parentId", equalTo((int) parentId));
        assertPlantCategory(plant, child);
    }

    @Then("cancel preserves an unused category and confirm deletes it")
    public void deleteUnused() {
        String name = WORKBOOK_BASELINE ? "Temporary" : unique("Temp");
        long id = api.fixture(name, null);
        page.open("");
        page.search(name);
        assertEquals("Are you sure you want to delete the category \"" + name + "\"?", page.requestDelete(id));
        page.respondToDelete(false);
        assertEquals(List.of(new Row(id, name, null)), page.rows());
        assertFalse(page.hasAlert());
        api.get(id).then().statusCode(200);
        page.requestDelete(id);
        page.respondToDelete(true);
        assertEquals("Category deleted successfully", page.alert("success"));
        assertTrue(page.rows().isEmpty());
        api.get(id).then().statusCode(404);
    }

    @Then("deleting a category with one plant shows the singular conflict and preserves both records")
    public void rejectDeletingInUse() {
        String name = WORKBOOK_BASELINE ? "Ferns" : unique("Ferns");
        String parent = WORKBOOK_BASELINE ? "Indoor" : unique("Indoor");
        long id = WORKBOOK_BASELINE ? api.existing(name, api.existing(parent, null)) : api.fixture(name, api.fixture(parent, null));
        long plant = WORKBOOK_BASELINE ? api.existingPlant(id) : api.plant(id);
        page.open("");
        page.search(name);
        page.requestDelete(id);
        page.respondToDelete(true);
        assertEquals("Category cannot be deleted because it has 1 plant.", page.alert("danger"));
        page.open("");
        page.search(name);
        assertEquals(List.of(new Row(id, name, parent)), page.rows());
        assertPlantCategory(plant, id);
    }

    @Then("an invalid category page size in the URL falls back to ten rows")
    public void invalidSize() {
        int expected = Math.min(total(), 10);
        page.open("?size=101");
        assertFalse("Invalid address showed an error alert", page.hasAlert());
        assertEquals(expected, page.rows().size());
    }

    @Then("browser Back restores the preceding category search")
    public void backRestoresSearch() {
        page.visitSales();
        page.open("");
        page.search("Indoor");
        assertTrue(page.address().contains("search=Indoor"));
        List<Row> expected = page.rows();
        page.search("Ferns");
        assertTrue(page.address().contains("search=Ferns"));
        page.back();
        assertEquals(LIST, page.path());
        assertTrue(page.address().contains("search=Indoor"));
        page.awaitSearchResult("Indoor", expected);
    }

    @Then("reset clears the category search field and removes the search filter")
    public void resetClearsSearch() {
        page.open("");
        List<Row> defaultRows = page.rows();
        page.search("Indoor");
        page.reset();
        assertEquals("", page.searchText());
        assertFalse(page.address().contains("search="));
        assertEquals(defaultRows, page.rows());
    }

    private void assertCreated(String input, String expected, Long parent, String parentName) {
        assumeTrue(expected + " must be absent under the target parent", matches(expected, parent).isEmpty());
        page.form(null);
        page.save(input, parent);
        String success = page.alert("success");
        List<Long> ids = matches(expected, parent);
        assertEquals("Expected exactly one category from the successful UI submission", 1, ids.size());
        api.track(CATEGORIES, ids.getFirst());
        assertEquals("Category created successfully", success);
        assertEquals(LIST, page.path());
        page.search(expected);
        assertTrue(page.rows().contains(new Row(ids.getFirst(), expected, parentName)));
    }

    private void assertNameError(String input, String message) {
        int initial = total();
        page.form(null);
        page.save(input, null);
        assertEquals(message, page.fieldError("name"));
        assertEquals(LIST + "/add", page.path());
        assertEquals(initial, total());
    }

    private void assertPlantCategory(long plant, long category) {
        api.request().get("/api/admin/plants/{id}", plant).then().statusCode(200)
                .body("data.categoryId", equalTo((int) category));
    }

    private List<Long> matches(String name, Long parent) {
        return api.categoryIds(name, parent);
    }

    private List<Row> allPages(int total) {
        List<Row> rows = new ArrayList<>(page.rows());
        for (int next = 2; (next - 1) * 10 < total; next++) {
            page.page(next);
            rows.addAll(page.rows());
        }
        return rows;
    }

    private int total() {
        return api.categoryCount();
    }
}
