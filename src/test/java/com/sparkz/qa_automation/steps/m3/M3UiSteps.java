package com.sparkz.qa_automation.steps.m3;

import com.sparkz.qa_automation.api.M3ApiHelper;
import com.sparkz.qa_automation.config.DriverManager;
import com.sparkz.qa_automation.config.TestConfig;
import com.sparkz.qa_automation.context.M3TestContext;
import com.sparkz.qa_automation.context.M3TestContext.PlantSnapshot;
import com.sparkz.qa_automation.pages.admin.AdminDashboardPage;
import com.sparkz.qa_automation.pages.admin.AdminLoginPage;
import com.sparkz.qa_automation.pages.admin.M3AdminPlantFormPage;
import com.sparkz.qa_automation.pages.admin.M3AdminPlantsPage;
import com.sparkz.qa_automation.pages.admin.M3AdminPlantsPage.PlantRow;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Member 3 Admin Plant Management UI scenarios (M3_UI_01..M3_UI_16).
 */
public class M3UiSteps {

    private static final Pattern TWO_DECIMAL_MONEY = Pattern.compile("^[\\d,]+\\.\\d{2}$");

    @Autowired
    private M3TestContext m3Context;

    @Autowired
    private M3ApiHelper m3Api;

    private String lowQtyFourName;
    private String lowQtyFiveName;
    private String lowQtyZeroName;

    private WebDriver driver() {
        return DriverManager.getDriver();
    }

    private String adminToken() {
        if (m3Context.getAdminToken() == null) {
            m3Context.setAdminToken(m3Api.loginAsAdmin());
        }
        return m3Context.getAdminToken();
    }

    private long[] ensureIndoorHierarchy() {
        String token = adminToken();
        long indoorId = m3Api.ensureMainCategory(token, "Indoor");
        long fernsId = m3Api.ensureSubCategory(token, "Ferns", indoorId);
        long succulentId = m3Api.ensureSubCategory(token, "Succulent", indoorId);
        m3Context.setMainCategoryId(indoorId);
        m3Context.setSubCategoryId(succulentId);
        m3Context.setSecondSubCategoryId(fernsId);
        return new long[]{indoorId, fernsId, succulentId};
    }

    private long ensureAloeVera() {
        long[] cats = ensureIndoorHierarchy();
        return m3Api.ensurePlantExists(adminToken(), "Aloe Vera", cats[2], "15.00", 8);
    }

    @Given("an Admin has plant management data ready with more than 10 plants")
    public void ensureMoreThanTenPlants() {
        long[] cats = ensureIndoorHierarchy();
        m3Api.ensureMinimumPlants(adminToken(), 11, cats[2], m3Context.getCreatedPlantIds());
    }

    @Given("an Admin has baseline plant {string} ready for plant management")
    public void ensureBaselinePlantReady(String plantName) {
        if ("Aloe Vera".equalsIgnoreCase(plantName)) {
            ensureAloeVera();
        } else {
            long[] cats = ensureIndoorHierarchy();
            m3Api.ensurePlantExists(adminToken(), plantName, cats[2], "12.00", 6);
        }
    }

    @Given("main category {string} has sub-categories {string} and {string} each with at least one plant")
    public void ensureMainCategoryWithTwoPopulatedSubCategories(String mainName, String sub1, String sub2) {
        String token = adminToken();
        long mainId = m3Api.ensureMainCategory(token, mainName);
        long sub1Id = m3Api.ensureSubCategory(token, sub1, mainId);
        long sub2Id = m3Api.ensureSubCategory(token, sub2, mainId);
        m3Context.setMainCategoryId(mainId);
        m3Context.setSubCategoryId(sub2Id);
        m3Context.setSecondSubCategoryId(sub1Id);

        List<Map<String, Object>> plants = m3Api.listAllPlants(token);
        boolean sub1HasPlant = plants.stream().anyMatch(p -> m3Api.toLong(p.get("categoryId")) == sub1Id);
        boolean sub2HasPlant = plants.stream().anyMatch(p -> m3Api.toLong(p.get("categoryId")) == sub2Id);

        if (!sub1HasPlant) {
            long id = m3Api.createPlant(token, m3Api.uniqueName("M3 Sub1"), sub1Id, "20.00", 6);
            m3Context.getCreatedPlantIds().add(id);
        }
        if (!sub2HasPlant) {
            long id = m3Api.createPlant(token, m3Api.uniqueName("M3 Sub2"), sub2Id, "18.00", 8);
            m3Context.getCreatedPlantIds().add(id);
        }
    }

    @Given("temporary plants exist with quantities 4, 5, and 0 for low stock boundary testing")
    public void createLowStockBoundaryPlants() {
        long[] cats = ensureIndoorHierarchy();
        String token = adminToken();
        lowQtyFourName = m3Api.uniqueName("M3 Low4");
        lowQtyFiveName = m3Api.uniqueName("M3 Low5");
        lowQtyZeroName = m3Api.uniqueName("M3 Low0");

        m3Context.getCreatedPlantIds().add(m3Api.createPlant(token, lowQtyFourName, cats[2], "10.00", 4));
        m3Context.getCreatedPlantIds().add(m3Api.createPlant(token, lowQtyFiveName, cats[2], "10.00", 5));
        m3Context.getCreatedPlantIds().add(m3Api.createPlant(token, lowQtyZeroName, cats[2], "10.00", 0));
    }

    @Given("main and sub-categories exist for plant management")
    public void ensureMainAndSubCategoriesExist() {
        ensureIndoorHierarchy();
    }

    @Given("sub-category {string} exists and a new valid plant name is prepared")
    public void prepareNewValidPlantName(String subCategoryName) {
        ensureIndoorHierarchy();
        String candidate = "Jade Plant";
        if (m3Api.findPlantByExactName(adminToken(), candidate) != null) {
            candidate = m3Api.uniqueName("Jade Plant");
        }
        m3Context.setTargetPlantName(candidate);
        m3Context.getCleanupPlantNames().add(candidate);
    }

    @Given("sub-category {string} exists for plant management")
    public void ensureSubCategoryExists(String subCategoryName) {
        ensureIndoorHierarchy();
    }

    @Given("sub-category {string} exists and a unique {string} plant name is prepared")
    public void prepareUniqueBugPlantName(String subCategoryName, String prefix) {
        ensureIndoorHierarchy();
        String name = m3Api.uniqueName(prefix);
        m3Context.setTargetPlantName(name);
        m3Context.getCleanupPlantNames().add(name);
    }

    @Given("an Admin has baseline plant {string} snapshotted for restoration")
    public void snapshotBaselinePlant(String plantName) {
        long plantId = ensureAloeVera();
        PlantSnapshot snapshot = m3Api.getPlantSnapshot(adminToken(), plantId);
        m3Context.getOriginalPlantSnapshots().put(plantId, snapshot);
        m3Context.setTargetPlantId(plantId);
        m3Context.setTargetPlantName(snapshot.name());
        m3Context.setOriginalPriceText(String.format("%.2f", snapshot.price()));
        m3Context.setOriginalQuantityText(String.valueOf(snapshot.quantity()));
        m3Context.setOriginalCategoryValue(String.valueOf(snapshot.categoryId()));
    }

    @Given("a temporary deletable plant with no sales exists for delete testing")
    public void createTempDeletablePlant() {
        long[] cats = ensureIndoorHierarchy();
        String name = m3Api.uniqueName("M3 Delete");
        long id = m3Api.createPlant(adminToken(), name, cats[2], "12.50", 5);
        m3Context.setTargetPlantId(id);
        m3Context.setTargetPlantName(name);
        m3Context.getCreatedPlantIds().add(id);
    }

    @Given("baseline plant {string} exists with at least one sale record")
    public void ensureBaselinePlantHasSale(String plantName) {
        long plantId = ensureAloeVera();
        m3Api.ensurePlantHasSale(adminToken(), plantId, m3Context.getCreatedSaleIds());
        m3Context.setTargetPlantId(plantId);
        m3Context.setTargetPlantName(plantName);
    }

    @And("the Admin is logged in to the Admin App for plant management")
    public void loginToAdminApp() {
        AdminLoginPage loginPage = new AdminLoginPage(driver()).open();
        loginPage.login(TestConfig.getAdminUsername(), TestConfig.getAdminPassword());
        loginPage.waitForUrlContains(AdminDashboardPage.PATH);
    }

    @When("the Admin opens the Plants list page {string}")
    public void openPlantsListPage(String path) {
        new M3AdminPlantsPage(driver()).open();
    }

    @When("the Admin opens the Add Plant page {string}")
    public void openAddPlantPage(String path) {
        new M3AdminPlantFormPage(driver()).openAdd();
    }

    @And("the Admin searches plants by name {string}")
    public void searchPlantsByName(String term) {
        new M3AdminPlantsPage(driver()).searchByName(term);
    }

    @And("the Admin filters plants by main category {string}")
    public void filterPlantsByMainCategory(String mainCategoryName) {
        new M3AdminPlantsPage(driver()).selectCategoryFilterByText("All " + mainCategoryName);
    }

    @When("the Admin filters plants by sub-category {string}")
    public void filterPlantsBySubCategory(String subCategoryName) {
        new M3AdminPlantsPage(driver()).selectCategoryFilterByText(subCategoryName);
    }

    @And("the Admin clicks the Add Plant button")
    public void clickAddPlantButton() {
        new M3AdminPlantsPage(driver()).clickAddPlant();
    }

    @And("the Admin submits the plant form with prepared name, category {string}, price {string}, and quantity {string}")
    public void submitPlantFormWithPreparedName(String categoryName, String price, String quantity) {
        M3AdminPlantFormPage form = new M3AdminPlantFormPage(driver());
        form.fillForm(m3Context.getTargetPlantName(), categoryName, price, quantity);
        form.clickSave();
    }

    @And("the Admin submits the plant form with name {string}, category {string}, price {string}, and quantity {string}")
    public void submitPlantForm(String name, String categoryName, String price, String quantity) {
        M3AdminPlantFormPage form = new M3AdminPlantFormPage(driver());
        form.fillForm(name, categoryName, price, quantity);
        form.clickSave();
    }

    @And("the Admin saves the empty Add Plant form")
    public void saveEmptyAddPlantForm() {
        new M3AdminPlantFormPage(driver()).clickSave();
    }

    @And("the Admin clicks Edit for plant {string}")
    public void clickEditForPlant(String plantName) {
        new M3AdminPlantsPage(driver()).clickEditForPlant(plantName);
    }

    @When("the Admin changes the plant price to {string} and clicks Save")
    public void changePriceAndSave(String newPrice) {
        M3AdminPlantFormPage form = new M3AdminPlantFormPage(driver());
        form.setPrice(newPrice);
        form.clickSave();
    }

    @And("the Admin clicks Delete for the deletable plant and cancels the prompt")
    public void deleteDeletablePlantAndCancel() {
        M3AdminPlantsPage plantsPage = new M3AdminPlantsPage(driver());
        plantsPage.clickDeleteForPlant(m3Context.getTargetPlantName());
        plantsPage.cancelDelete();
    }

    @When("the Admin clicks Delete for the deletable plant and confirms the prompt")
    public void deleteDeletablePlantAndConfirm() {
        M3AdminPlantsPage plantsPage = new M3AdminPlantsPage(driver());
        plantsPage.clickDeleteForPlant(m3Context.getTargetPlantName());
        plantsPage.confirmDelete();
    }

    @And("the Admin clicks Delete for plant {string} and confirms the prompt")
    public void deleteNamedPlantAndConfirm(String plantName) {
        M3AdminPlantsPage plantsPage = new M3AdminPlantsPage(driver());
        plantsPage.clickDeleteForPlant(plantName);
        plantsPage.confirmDelete();
    }

    @Then("the Plants table should display columns {string}, {string}, {string}, {string}, and {string}")
    public void verifyTableColumns(String c1, String c2, String c3, String c4, String c5) {
        List<String> expected = List.of(c1, c2, c3, c4, c5);
        List<String> actual = new M3AdminPlantsPage(driver()).getColumnHeaders();
        assertEquals(expected, actual, "Unexpected Plants table headers");
    }

    @And("the Plants list page 1 should display {int} rows sorted by Name ascending")
    public void verifyRowsCountAndDefaultSort(int expectedRows) {
        M3AdminPlantsPage plantsPage = new M3AdminPlantsPage(driver());
        List<PlantRow> rows = plantsPage.getVisibleRows();
        assertEquals(expectedRows, rows.size(), "Page 1 should display " + expectedRows + " plants");

        List<String> actualNames = rows.stream().map(PlantRow::name).toList();
        List<String> sortedNames = new ArrayList<>(actualNames);
        sortedNames.sort(Comparator.comparing(String::toLowerCase));
        assertEquals(sortedNames, actualNames, "Default plant list should be sorted by Name ascending");
    }

    @And("every visible plant price should be formatted with 2 decimal places")
    public void verifyTwoDecimalPrices() {
        for (PlantRow row : new M3AdminPlantsPage(driver()).getVisibleRows()) {
            assertTrue(TWO_DECIMAL_MONEY.matcher(row.price()).matches(),
                    "Price should have 2 decimals for plant '" + row.name() + "' but was: " + row.price());
        }
    }

    @And("the Add Plant button, paging controls, and row Edit and Delete buttons should be displayed")
    public void verifyButtonsAndPagingDisplayed() {
        M3AdminPlantsPage plantsPage = new M3AdminPlantsPage(driver());
        assertTrue(plantsPage.isAddPlantButtonDisplayed(), "+ Add Plant button should be visible");
        assertTrue(plantsPage.isPaginationDisplayed(), "Pagination controls should be visible");
        assertTrue(plantsPage.allVisibleRowsHaveEditAndDelete(), "Each row must have Edit and Delete actions");
    }

    @Then("only plants containing {string} ignoring case should be listed including {string}")
    public void verifyPartialCaseInsensitiveSearch(String term, String mustInclude) {
        List<PlantRow> rows = new M3AdminPlantsPage(driver()).getVisibleRows();
        assertFalse(rows.isEmpty(), "Expected matching plants for search term: " + term);
        String needle = term.toLowerCase();
        for (PlantRow row : rows) {
            assertTrue(row.name().toLowerCase().contains(needle),
                    "Unexpected plant '" + row.name() + "' returned for search '" + term + "'");
        }
        assertTrue(rows.stream().anyMatch(r -> r.name().equalsIgnoreCase(mustInclude)),
                "Expected search results to include '" + mustInclude + "'");
    }

    @Then("the Plants list should display empty message {string}")
    public void verifyEmptyPlantsMessage(String expectedMessage) {
        assertEquals(expectedMessage, new M3AdminPlantsPage(driver()).getEmptyMessage());
    }

    @Then("all displayed plants should belong to main category {string}")
    public void verifyPlantsBelongToMainCategory(String expectedMainCategory) {
        List<PlantRow> rows = new M3AdminPlantsPage(driver()).getVisibleRows();
        assertFalse(rows.isEmpty(), "Expected plants under main category: " + expectedMainCategory);
        for (PlantRow row : rows) {
            assertEquals(expectedMainCategory, row.parentCategory(),
                    "Plant '" + row.name() + "' belongs to unexpected parent category");
        }
    }

    @Then("all displayed plants should belong to sub-category {string}")
    public void verifyPlantsBelongToSubCategory(String expectedSubCategory) {
        List<PlantRow> rows = new M3AdminPlantsPage(driver()).getVisibleRows();
        assertFalse(rows.isEmpty(), "Expected plants under sub-category: " + expectedSubCategory);
        for (PlantRow row : rows) {
            assertEquals(expectedSubCategory, row.subCategory(),
                    "Plant '" + row.name() + "' belongs to unexpected sub-category");
        }
    }

    @Then("the temporary plant with quantity 4 should display the {string} badge")
    public void verifyLowBadgeForQty4(String badgeText) {
        PlantRow row = new M3AdminPlantsPage(driver()).findRowByExactName(lowQtyFourName);
        assertEquals(4, row.quantity());
        assertTrue(row.hasLowBadge(), "Expected '" + badgeText + "' badge for quantity 4 (" + lowQtyFourName + ")");
    }

    @And("the temporary plant with quantity 0 should display the {string} badge")
    public void verifyLowBadgeForQty0(String badgeText) {
        PlantRow row = new M3AdminPlantsPage(driver()).findRowByExactName(lowQtyZeroName);
        assertEquals(0, row.quantity());
        assertTrue(row.hasLowBadge(), "Expected '" + badgeText + "' badge for quantity 0 (" + lowQtyZeroName + ")");
    }

    @And("the temporary plant with quantity 5 should not display the {string} badge")
    public void verifyNoLowBadgeForQty5(String badgeText) {
        PlantRow row = new M3AdminPlantsPage(driver()).findRowByExactName(lowQtyFiveName);
        assertEquals(5, row.quantity());
        assertFalse(row.hasLowBadge(),
                "PLT-BUG-01: Did not expect '" + badgeText + "' badge for quantity 5 (" + lowQtyFiveName + ")");
    }

    @Then("the browser should be on the Add Plant page {string}")
    public void verifyOnAddPlantPage(String expectedPath) {
        M3AdminPlantFormPage form = new M3AdminPlantFormPage(driver());
        form.waitUntilReady();
        assertEquals(expectedPath, form.getCurrentPath());
    }

    @And("the Plant category dropdown should list only sub-categories and no main categories")
    public void verifyDropdownOnlySubCategories() {
        String token = adminToken();
        Set<Long> mainIds = m3Api.listMainCategories(token).stream()
                .map(c -> m3Api.toLong(c.get("id")))
                .collect(Collectors.toSet());
        Set<Long> subIds = m3Api.listSubCategories(token).stream()
                .map(c -> m3Api.toLong(c.get("id")))
                .collect(Collectors.toSet());

        List<Long> dropdownIds = new M3AdminPlantFormPage(driver()).getSelectableCategoryIds();
        assertFalse(dropdownIds.isEmpty(), "Expected sub-categories in dropdown");
        for (Long id : dropdownIds) {
            assertFalse(mainIds.contains(id), "Main category ID " + id + " must not be selectable");
            assertTrue(subIds.contains(id), "Unexpected non-sub-category ID " + id + " in dropdown");
        }
    }

    @Then("the Admin should be redirected to {string} with alert {string}")
    public void verifyRedirectWithAlert(String expectedPath, String expectedMessage) {
        new M3AdminPlantFormPage(driver()).waitForPathExactly(expectedPath);
        M3AdminPlantsPage plantsPage = new M3AdminPlantsPage(driver());
        assertEquals(expectedPath, plantsPage.getCurrentPath());
        assertEquals(expectedMessage, plantsPage.waitForAlertVisible());
    }

    @And("the prepared plant should appear in the Plants list with price {string}")
    public void verifyPreparedPlantWithPrice(String expectedPrice) {
        PlantRow row = new M3AdminPlantsPage(driver()).findRowByExactName(m3Context.getTargetPlantName());
        assertEquals(expectedPrice, row.price(), "Unexpected formatted price for " + m3Context.getTargetPlantName());
    }

    @And("the plant {string} should appear in the Plants list with price {string}")
    public void verifyNamedPlantWithPrice(String plantName, String expectedPrice) {
        PlantRow row = new M3AdminPlantsPage(driver()).findRowByExactName(plantName);
        assertEquals(expectedPrice, row.price(), "Unexpected formatted price for " + plantName);
    }

    @Then("the Add Plant form should remain open with field errors:")
    public void verifyFieldErrorsTable(DataTable dataTable) {
        M3AdminPlantFormPage form = new M3AdminPlantFormPage(driver());
        assertEquals(M3AdminPlantFormPage.ADD_PATH, form.getCurrentPath());
        for (Map<String, String> expected : dataTable.asMaps(String.class, String.class)) {
            String field = expected.get("field");
            String message = expected.get("message");
            assertEquals(message, form.getFieldError(field), "Unexpected validation message for field: " + field);
        }
    }

    @Then("the plant form field {string} should show error {string}")
    public void verifySingleFieldError(String field, String expectedMessage) {
        M3AdminPlantFormPage form = new M3AdminPlantFormPage(driver());
        assertEquals(expectedMessage, form.getFieldError(field),
                "Unexpected validation message for field '" + field + "'");
    }

    @And("the Admin should remain on {string}")
    public void verifyRemainOnPath(String expectedPath) {
        M3AdminPlantFormPage form = new M3AdminPlantFormPage(driver());
        if (M3AdminPlantFormPage.ADD_PATH.equals(expectedPath)) {
            form.waitForSaveOutcome(M3AdminPlantsPage.PATH);
        }
        assertEquals(expectedPath, form.getCurrentPath(),
                "Expected to remain on " + expectedPath + " (validation should reject submission), but navigated to "
                        + form.getCurrentPath());
    }

    @And("the plant {string} should not be created")
    public void verifyPlantNotCreated(String plantName) {
        assertNull(m3Api.findPlantByExactName(adminToken(), plantName),
                "Plant '" + plantName + "' should not have been saved");
    }

    @And("the prepared plant should not exist in the database")
    public void verifyPreparedPlantNotInDb() {
        assertNull(m3Api.findPlantByExactName(adminToken(), m3Context.getTargetPlantName()),
                "PLT-BUG-002: Plant '" + m3Context.getTargetPlantName()
                        + "' with price 0 should not have been saved in the database");
    }

    @Then("the Edit Plant form should be pre-filled with the existing values of {string}")
    public void verifyEditFormPrefilled(String plantName) {
        M3AdminPlantFormPage form = new M3AdminPlantFormPage(driver());
        assertEquals(plantName, form.getNameValue(), "Edit form name mismatch");
        assertEquals(m3Context.getOriginalPriceText(), form.getPriceValue(), "Edit form price mismatch");
        assertEquals(m3Context.getOriginalQuantityText(), form.getQuantityValue(), "Edit form quantity mismatch");
        assertEquals(m3Context.getOriginalCategoryValue(), form.getSelectedCategoryValue(),
                "Edit form category mismatch");
    }

    @Then("the deletable plant should still be listed in the Plants table")
    public void verifyDeletablePlantListed() {
        assertTrue(new M3AdminPlantsPage(driver()).isPlantListed(m3Context.getTargetPlantName()),
                "Expected plant '" + m3Context.getTargetPlantName() + "' to remain listed after cancelling delete");
    }

    @Then("the Plants list should show alert {string}")
    public void verifyListAlert(String expectedMessage) {
        assertEquals(expectedMessage, new M3AdminPlantsPage(driver()).waitForAlertVisible());
    }

    @And("the deletable plant should no longer be listed in the Plants table")
    public void verifyDeletablePlantRemoved() {
        assertFalse(new M3AdminPlantsPage(driver()).isPlantListed(m3Context.getTargetPlantName()),
                "Expected plant '" + m3Context.getTargetPlantName() + "' to be removed after confirming delete");
    }

    @Then("the Plants list should show error alert {string}")
    public void verifyListErrorAlert(String expectedMessage) {
        M3AdminPlantsPage plantsPage = new M3AdminPlantsPage(driver());
        assertEquals(expectedMessage, plantsPage.waitForAlertVisible());
        assertEquals("danger", plantsPage.getAlertType());
    }

    @And("the plant {string} should still be listed in the Plants table")
    public void verifyNamedPlantStillListed(String plantName) {
        assertTrue(new M3AdminPlantsPage(driver()).isPlantListed(plantName),
                "Expected plant '" + plantName + "' to remain listed");
        assertNotNull(m3Api.findPlantByExactName(adminToken(), plantName));
    }
}
