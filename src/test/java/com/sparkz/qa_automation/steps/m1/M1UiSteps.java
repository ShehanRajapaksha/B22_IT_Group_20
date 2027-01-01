package com.sparkz.qa_automation.steps.m1;

import com.sparkz.qa_automation.api.ApiClient;
import com.sparkz.qa_automation.api.M1TestUserSetup;
import com.sparkz.qa_automation.config.DriverManager;
import com.sparkz.qa_automation.config.TestConfig;
import com.sparkz.qa_automation.context.TestContext;
import com.sparkz.qa_automation.pages.admin.AdminCategoriesPage;
import com.sparkz.qa_automation.pages.admin.AdminDashboardPage;
import com.sparkz.qa_automation.pages.admin.AdminLoginPage;
import com.sparkz.qa_automation.pages.admin.AdminPlantsPage;
import com.sparkz.qa_automation.pages.admin.AdminSalesPage;
import com.sparkz.qa_automation.pages.admin.AdminUsersPage;
import com.sparkz.qa_automation.pages.client.ClientBuyPlantPage;
import com.sparkz.qa_automation.pages.client.ClientCatalogPage;
import com.sparkz.qa_automation.pages.client.ClientHeaderComponent;
import com.sparkz.qa_automation.pages.client.ClientLoginPage;
import com.sparkz.qa_automation.pages.client.ClientPurchasesPage;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for M1 UI scenarios (M1_UI_01 through M1_UI_15).
 */
public class M1UiSteps {

    @Autowired
    private TestContext context;

    @Autowired
    private ApiClient apiClient;

    @Autowired
    private M1TestUserSetup testUserSetup;

    private WebDriver driver() {
        return DriverManager.getDriver();
    }

    @Given("the user is a Guest with a cleared browser session")
    public void theUserIsAGuestWithClearedBrowserSession() {
        driver().manage().deleteAllCookies();
    }

    @Given("the user is logged in to the Client App with default client credentials")
    public void theUserIsLoggedInToClientAppWithDefaultCredentials() {
        ClientLoginPage loginPage = new ClientLoginPage(driver()).open();
        loginPage.login(TestConfig.getClientUsername(), TestConfig.getClientPassword());
        loginPage.waitForUrlNotContains(ClientLoginPage.PATH);
        assertFalse(loginPage.getCurrentPath().startsWith(ClientLoginPage.PATH),
                "Expected client login to succeed and leave /client/login");
    }

    @Given("the user is logged in to the Admin App with default admin credentials")
    public void theUserIsLoggedInToAdminAppWithDefaultCredentials() {
        AdminLoginPage loginPage = new AdminLoginPage(driver()).open();
        loginPage.login(TestConfig.getAdminUsername(), TestConfig.getAdminPassword());
        loginPage.waitForUrlContains(AdminDashboardPage.PATH);
    }

    @Given("the inactive test client is active and logged in to the Client App")
    public void theInactiveTestClientIsActiveAndLoggedIn() {
        String adminToken = apiClient.loginAsAdmin();
        context.setAdminToken(adminToken);

        String inactiveUsername = TestConfig.getInactiveClientUsername();
        long inactiveId = testUserSetup.ensureInactiveClientActive(adminToken).id();
        context.setInactiveClientId(inactiveId);
        context.setRestoreInactiveClientInAfter(true);

        ClientLoginPage clientLoginPage = new ClientLoginPage(driver()).open();
        clientLoginPage.login(inactiveUsername, TestConfig.getInactiveClientPassword());
        clientLoginPage.waitForUrlNotContains(ClientLoginPage.PATH);
        assertFalse(clientLoginPage.getCurrentPath().startsWith(ClientLoginPage.PATH),
                "Expected inactive test client login to succeed before deactivation");
    }

    @And("an Admin deactivates the inactive test client from the Admin App in another browser")
    public void adminDeactivatesInactiveTestClientInAnotherBrowser() {
        WebDriver adminDriver = DriverManager.createDriver();
        context.setSecondaryDriver(adminDriver);

        AdminLoginPage adminLoginPage = new AdminLoginPage(adminDriver).open();
        adminLoginPage.login(TestConfig.getAdminUsername(), TestConfig.getAdminPassword());
        adminLoginPage.waitForUrlContains(AdminDashboardPage.PATH);

        AdminUsersPage usersPage = new AdminUsersPage(adminDriver).open();
        usersPage.deactivateUserByUsername(TestConfig.getInactiveClientUsername());
        context.setRestoreInactiveClientInAfter(true);
    }

    @Given("the inactive test client is deactivated and logged out")
    public void theInactiveTestClientIsDeactivatedAndLoggedOut() {
        String adminToken = apiClient.loginAsAdmin();
        context.setAdminToken(adminToken);

        long registeredId = context.getInactiveClientId() != null
                ? context.getInactiveClientId()
                : testUserSetup.ensureInactiveClientRegistered(adminToken).id();
        long inactiveId = testUserSetup.ensureInactiveClientInactive(adminToken, registeredId).id();
        context.setInactiveClientId(inactiveId);
        context.setRestoreInactiveClientInAfter(true);

        driver().manage().deleteAllCookies();
    }

    @When("the user navigates to {string}")
    public void theUserNavigatesTo(String path) {
        new AdminDashboardPage(driver()).openPath(path);
    }

    @When("the user navigates to the Buy Plant page for test plant id {int}")
    public void theUserNavigatesToBuyPlantPage(int plantId) {
        new ClientBuyPlantPage(driver()).open(plantId);
    }

    @When("the Client clicks the My Purchases link in the header")
    public void theClientClicksMyPurchasesInHeader() {
        new ClientHeaderComponent(driver()).clickMyPurchases();
    }

    @When("the Guest opens {string}")
    public void theGuestOpens(String path) {
        new ClientCatalogPage(driver()).openPath(path);
    }

    @When("the Guest clicks a plant to open its details page")
    public void theGuestClicksAPlantToOpenDetailsPage() {
        new ClientCatalogPage(driver()).openFirstPlantDetails();
    }

    @When("the user clicks the {string} navigation link")
    public void theUserClicksTheNavigationLink(String itemName) {
        AdminDashboardPage dashboard = new AdminDashboardPage(driver());
        switch (itemName) {
            case "Dashboard" -> dashboard.clickNavDashboard();
            case "Plants" -> dashboard.clickNavPlants();
            case "Categories" -> dashboard.clickNavCategories();
            case "Sales" -> dashboard.clickNavSales();
            case "Users" -> dashboard.clickNavUsers();
            default -> throw new IllegalArgumentException("Unknown navigation item: " + itemName);
        }
    }

    @When("the user notes all counts on {string}")
    public void theUserNotesAllCountsOnDashboard(String path) {
        AdminDashboardPage dashboard = new AdminDashboardPage(driver());
        dashboard.openPath(path);
        dashboard.waitForUrlContains(AdminDashboardPage.PATH);

        context.getDashboardCounts().clear();
        context.getDashboardCounts().put("categories", dashboard.getTotalCategoriesCount());
        context.getDashboardCounts().put("plants", dashboard.getTotalPlantsCount());
        context.getDashboardCounts().put("sales", dashboard.getTotalSalesCount());
        context.getDashboardCounts().put("users", dashboard.getTotalClientUsersCount());
    }

    @And("the user notes total counts on {string}, {string}, {string}, and {string}")
    public void theUserNotesTotalCountsOnListPages(
            String categoriesPath, String plantsPath, String salesPath, String usersPath) {
        context.getListPageCounts().clear();

        AdminCategoriesPage categoriesPage = new AdminCategoriesPage(driver());
        categoriesPage.openPath(categoriesPath);
        context.getListPageCounts().put("categories", categoriesPage.getTotalCategoriesCount());

        AdminPlantsPage plantsPage = new AdminPlantsPage(driver());
        plantsPage.openPath(plantsPath);
        context.getListPageCounts().put("plants", plantsPage.getTotalPlantsCount());

        AdminSalesPage salesPage = new AdminSalesPage(driver());
        salesPage.openPath(salesPath);
        context.getListPageCounts().put("sales", salesPage.getTotalSalesCount());

        AdminUsersPage usersPage = new AdminUsersPage(driver());
        usersPage.openPath(usersPath);
        context.getListPageCounts().put("users", usersPage.getTotalUsersCount());
    }

    @Then("the user should be redirected to the Admin login page {string}")
    public void theUserShouldBeRedirectedToAdminLoginPage(String expectedPath) {
        AdminLoginPage loginPage = new AdminLoginPage(driver());
        loginPage.waitForUrlContains(expectedPath);
        assertTrue(loginPage.getCurrentPath().startsWith(expectedPath),
                "Expected redirect to " + expectedPath + " but was at " + loginPage.getCurrentUrl());
    }

    @And("no Admin dashboard data should be displayed")
    public void noAdminDashboardDataShouldBeDisplayed() {
        assertFalse(new AdminDashboardPage(driver()).isDashboardContentDisplayed(),
                "Admin dashboard data should not be visible to unauthenticated user");
    }

    @And("the Add Category form should not be displayed")
    public void theAddCategoryFormShouldNotBeDisplayed() {
        assertFalse(new AdminCategoriesPage(driver()).isAddCategoryFormDisplayed(),
                "Add Category form should not be visible to Guest");
    }

    @And("no Admin user list should be displayed")
    public void noAdminUserListShouldBeDisplayed() {
        assertFalse(new AdminUsersPage(driver()).isUserListDisplayed(),
                "Admin user list should not be visible to Guest");
    }

    @Then("the user should be redirected to the Client login page {string}")
    public void theUserShouldBeRedirectedToClientLoginPage(String expectedPath) {
        ClientLoginPage loginPage = new ClientLoginPage(driver());
        loginPage.waitForUrlContains(expectedPath);
        assertTrue(loginPage.getCurrentPath().startsWith(expectedPath),
                "Expected redirect to " + expectedPath + " but was at " + loginPage.getCurrentUrl());
    }

    @Then("the Client should be redirected to the Client login page {string}")
    public void theClientShouldBeRedirectedToClientLoginPage(String expectedPath) {
        theUserShouldBeRedirectedToClientLoginPage(expectedPath);
    }

    @And("the Client header should display Login and Register links without the admin username")
    public void theClientHeaderShouldDisplayLoginAndRegisterWithoutAdminUsername() {
        ClientHeaderComponent header = new ClientHeaderComponent(driver());
        assertTrue(header.isLoginLinkDisplayed(), "Login link should be visible in Client header");
        assertTrue(header.isRegisterLinkDisplayed(), "Register link should be visible in Client header");
        assertFalse(header.isUsernameDisplayed(TestConfig.getAdminUsername()),
                "Admin username should not appear as logged in on Client App header");
    }

    @And("no purchase records should be displayed")
    public void noPurchaseRecordsShouldBeDisplayed() {
        assertFalse(new ClientPurchasesPage(driver()).arePurchasesDisplayed(),
                "Purchase records should not be visible to Guest");
    }

    @And("the Buy Plant form should not be displayed")
    public void theBuyPlantFormShouldNotBeDisplayed() {
        assertFalse(new ClientBuyPlantPage(driver()).isBuyPlantFormDisplayed(),
                "Buy Plant form should not be visible to Guest");
    }

    @And("the page should display the message {string}")
    public void thePageShouldDisplayMessage(String expectedMessage) {
        String actualText = new ClientLoginPage(driver()).getAlertOrBodyText();
        assertTrue(actualText.contains(expectedMessage),
                "Expected message '" + expectedMessage + "' but page showed: " + actualText);
    }

    @Then("the Plant Catalog page should be loaded")
    public void thePlantCatalogPageShouldBeLoaded() {
        assertTrue(new ClientCatalogPage(driver()).isCatalogLoaded(),
                "Plant Catalog page should load for Guest");
    }

    @Then("the Plant Details page should be loaded")
    public void thePlantDetailsPageShouldBeLoaded() {
        assertTrue(new ClientCatalogPage(driver()).isPlantDetailsLoaded(),
                "Plant Details page should load for Guest");
    }

    @And("the Client header should display Login and Register links")
    public void theClientHeaderShouldDisplayLoginAndRegisterLinks() {
        ClientHeaderComponent header = new ClientHeaderComponent(driver());
        assertTrue(header.isLoginLinkDisplayed(), "Login link should be visible in Client header");
        assertTrue(header.isRegisterLinkDisplayed(), "Register link should be visible in Client header");
    }

    @Then("the Dashboard should display the Categories card with main categories and sub-categories")
    public void dashboardShouldDisplayCategoriesCard() {
        String text = new AdminDashboardPage(driver()).getCategoriesCardText().toLowerCase();
        assertTrue(text.contains("main"), "Categories card should mention main categories: " + text);
        assertTrue(text.contains("sub"), "Categories card should mention sub-categories: " + text);
    }

    @And("the Dashboard should display the Plants card with total and Low stock")
    public void dashboardShouldDisplayPlantsCard() {
        String text = new AdminDashboardPage(driver()).getPlantsCardText().toLowerCase();
        assertTrue(text.contains("plant") || text.contains("total"),
                "Plants card should show total plants: " + text);
        assertTrue(text.contains("low stock"), "Plants card should show Low stock: " + text);
    }

    @And("the Dashboard should display the Sales card with total sales and total revenue")
    public void dashboardShouldDisplaySalesCard() {
        String text = new AdminDashboardPage(driver()).getSalesCardText().toLowerCase();
        assertTrue(text.contains("sales"), "Sales card should show total sales: " + text);
        assertTrue(text.contains("revenue"), "Sales card should show total revenue: " + text);
    }

    @And("the Dashboard should display the Client Users card with total, Active, and Inactive")
    public void dashboardShouldDisplayClientUsersCard() {
        String text = new AdminDashboardPage(driver()).getUsersCardText().toLowerCase();
        assertTrue(text.contains("total"), "Client Users card should show total: " + text);
        assertTrue(text.contains("active"), "Client Users card should show Active: " + text);
        assertTrue(text.contains("inactive"), "Client Users card should show Inactive: " + text);
    }

    @Then("the navigation item {string} should be highlighted as active")
    public void theNavigationItemShouldBeHighlightedAsActive(String itemName) {
        assertTrue(new AdminDashboardPage(driver()).isNavItemActive(itemName),
                "Expected navigation item '" + itemName + "' to be highlighted as active");
    }

    @Then("the Plants card should show total plants {int} and low stock {int}")
    public void thePlantsCardShouldShowTotals(int expectedTotal, int expectedLowStock) {
        AdminDashboardPage dashboard = new AdminDashboardPage(driver());
        assertEquals(expectedTotal, dashboard.getTotalPlantsCount(), "Total plants mismatch");
        assertEquals(expectedLowStock, dashboard.getLowStockPlantsCount(), "Low stock plants mismatch");
    }

    @Then("the Sales card should show total sales {int} and total revenue {string}")
    public void theSalesCardShouldShowTotals(int expectedSales, String expectedRevenue) {
        AdminDashboardPage dashboard = new AdminDashboardPage(driver());
        assertEquals(expectedSales, dashboard.getTotalSalesCount(), "Total sales mismatch");
        assertEquals(expectedRevenue, dashboard.getTotalRevenueFormatted(), "Total revenue format mismatch");
    }

    @Then("the Client Users card should show total {int}, active {int}, and inactive {int}")
    public void theClientUsersCardShouldShowTotals(int expectedTotal, int expectedActive, int expectedInactive) {
        AdminDashboardPage dashboard = new AdminDashboardPage(driver());
        assertEquals(expectedTotal, dashboard.getTotalClientUsersCount(), "Total client users mismatch");
        assertEquals(expectedActive, dashboard.getActiveClientUsersCount(), "Active client users mismatch");
        assertEquals(expectedInactive, dashboard.getInactiveClientUsersCount(), "Inactive client users mismatch");
    }

    @Then("every Dashboard count should equal the total shown on its corresponding list page")
    public void everyDashboardCountShouldEqualListPageTotal() {
        for (String key : new String[]{"categories", "plants", "sales", "users"}) {
            assertEquals(
                    context.getListPageCounts().get(key),
                    context.getDashboardCounts().get(key),
                    "Mismatch between Dashboard and list page total for: " + key);
        }
    }

    @Given("at least {int} plants exist for pagination testing")
    public void atLeastPlantsExistForPaginationTesting(int minCount) {
        String adminToken = apiClient.loginAsAdmin();
        context.setAdminToken(adminToken);
        apiClient.ensureMinimumPlants(adminToken, minCount, context.getTempPlantIds());
    }

    @When("the user navigates to {string} and collects all plant IDs across every page")
    public void theUserNavigatesAndCollectsAllPlantIdsAcrossEveryPage(String path) {
        AdminPlantsPage plantsPage = new AdminPlantsPage(driver());
        plantsPage.openPath(path);
        context.setExpectedPlantTotal(plantsPage.getTotalPlantsCount());
        context.getCollectedPlantIds().clear();
        context.getCollectedPlantIds().addAll(plantsPage.collectAllPlantIdsAcrossPages());
    }

    @Then("the number of unique plants shown across all pages should equal the list total")
    public void uniquePlantsAcrossPagesShouldEqualListTotal() {
        int expected = context.getExpectedPlantTotal();
        int actual = context.getCollectedPlantIds().size();
        assertEquals(expected, actual,
                "Paging skipped or duplicated plant rows: list total=" + expected
                        + " but unique plants displayed across all pages=" + actual);
    }

    @Then("the plant {string} should display the Low stock badge")
    public void thePlantShouldDisplayLowStockBadge(String plantName) {
        assertTrue(new AdminPlantsPage(driver()).hasLowStockBadgeForPlant(plantName),
                "Expected 'Low' stock badge for plant '" + plantName + "'");
    }

    @And("the plant {string} should not display the Low stock badge")
    public void thePlantShouldNotDisplayLowStockBadge(String plantName) {
        assertFalse(new AdminPlantsPage(driver()).hasLowStockBadgeForPlant(plantName),
                "Did not expect 'Low' stock badge for plant '" + plantName + "'");
    }

    @And("the user clicks the View users link on the Client Users card")
    public void theUserClicksViewUsersLinkOnClientUsersCard() {
        AdminDashboardPage dashboard = new AdminDashboardPage(driver());
        dashboard.clickViewUsersLink();
        dashboard.waitForUrlNotContains(AdminDashboardPage.PATH);
    }

    @Then("the browser should navigate to {string}")
    public void theBrowserShouldNavigateTo(String expectedPath) {
        String actualPath = new AdminDashboardPage(driver()).getCurrentPath();
        assertEquals(expectedPath, actualPath,
                "Expected navigation to " + expectedPath + " but browser opened " + actualPath);
    }
}
