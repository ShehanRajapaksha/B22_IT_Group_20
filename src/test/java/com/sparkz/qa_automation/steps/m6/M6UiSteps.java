package com.sparkz.qa_automation.steps.m6;

import com.sparkz.qa_automation.api.M6ApiClient;
import com.sparkz.qa_automation.api.M6DataSeeder;
import com.sparkz.qa_automation.config.DriverManager;
import com.sparkz.qa_automation.config.TestConfig;
import com.sparkz.qa_automation.context.M6TestContext;
import com.sparkz.qa_automation.pages.client.ClientLoginPage;
import com.sparkz.qa_automation.pages.client.ClientM6BuyPlantPage;
import com.sparkz.qa_automation.pages.client.ClientM6CatalogPage;
import com.sparkz.qa_automation.pages.client.ClientM6CatalogPage.CatalogCard;
import com.sparkz.qa_automation.pages.client.ClientM6PlantDetailsPage;
import com.sparkz.qa_automation.pages.client.ClientM6PurchasesPage;
import com.sparkz.qa_automation.pages.client.ClientM6PurchasesPage.PurchaseRow;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Module 6 UI scenarios (M6_UI_01 through M6_UI_17).
 */
public class M6UiSteps {

    @Autowired
    private M6TestContext context;

    @Autowired
    private M6ApiClient apiClient;

    @Autowired
    private M6DataSeeder dataSeeder;

    private WebDriver driver() {
        return DriverManager.getDriver();
    }

    private String adminToken() {
        if (context.getAdminToken() == null) {
            context.setAdminToken(apiClient.loginAsAdmin());
        }
        return context.getAdminToken();
    }

    private String passwordFor(String username) {
        if ("user".equalsIgnoreCase(username)) {
            return TestConfig.getClientPassword();
        }
        if (M6DataSeeder.BUYER2_USERNAME.equalsIgnoreCase(username)) {
            return M6DataSeeder.BUYER2_PASSWORD;
        }
        if (M6DataSeeder.BUYER3_USERNAME.equalsIgnoreCase(username)) {
            return M6DataSeeder.BUYER3_PASSWORD;
        }
        throw new IllegalArgumentException("Unsupported M6 UI test client: " + username);
    }

    private void clearBrowserSession() {
        driver().manage().deleteAllCookies();
        String currentUrl = driver().getCurrentUrl();
        if (currentUrl != null && currentUrl.startsWith(TestConfig.getBaseUrl())) {
            ((JavascriptExecutor) driver()).executeScript(
                    "window.localStorage.clear(); window.sessionStorage.clear();");
        }
    }

    private void loginClientUiFresh(String username) {
        ClientLoginPage loginPage = new ClientLoginPage(driver()).open();
        clearBrowserSession();
        loginPage.open();
        loginPage.login(username, passwordFor(username));
        loginPage.waitForUrlNotContains(ClientLoginPage.PATH);
        assertFalse(loginPage.getCurrentPath().startsWith(ClientLoginPage.PATH),
                "Expected Client login to succeed for '" + username + "'");
    }

    @Given("M6 Guest opens the Plant Catalog")
    public void m6GuestOpensThePlantCatalog() {
        ClientM6CatalogPage catalog = new ClientM6CatalogPage(driver()).open();
        clearBrowserSession();
        catalog.open();
    }

    @Given("M6 Client {string} is logged in to the Client App UI")
    public void m6ClientIsLoggedInToClientAppUi(String username) {
        loginClientUiFresh(username);
    }

    @And("M6 UI notes current stock of plant {string}")
    public void m6UiNotesCurrentStockOfPlant(String plantName) {
        long plantId = dataSeeder.getPlantId(plantName);
        context.setTrackedPlantId(plantId);
        context.setInitialStock(apiClient.getAdminPlantQuantity(adminToken(), plantId));
    }

    @Given("M6 UI prepares isolated purchases where {string} buys {int} {string}, {string} buys {int} {string}, and Admin updates {string} price to {string}")
    public void m6UiPreparesIsolatedPurchasesAndPriceUpdate(
            String client1, int qty1, String plant1,
            String client2, int qty2, String plant2,
            String plantToUpdate, String newPrice) {
        String token1 = apiClient.loginAsClient(client1, passwordFor(client1));
        String token2 = apiClient.loginAsClient(client2, passwordFor(client2));

        Response p1 = apiClient.createClientPurchase(token1, dataSeeder.getPlantId(plant1), qty1);
        assertEquals(201, p1.statusCode(), "Setup purchase 1 failed: " + p1.asString());
        context.trackCreatedSale(p1.jsonPath().getLong("data.id"));

        Response p2 = apiClient.createClientPurchase(token2, dataSeeder.getPlantId(plant2), qty2);
        assertEquals(201, p2.statusCode(), "Setup purchase 2 failed: " + p2.asString());
        context.trackCreatedSale(p2.jsonPath().getLong("data.id"));

        dataSeeder.updatePlantPrice(adminToken(), plantToUpdate, new BigDecimal(newPrice));
        context.setRestoreBaselinePlantsAfterScenario(true);
    }

    @Given("M6 Client {string} has no purchases")
    public void m6ClientHasNoPurchases(String username) {
        dataSeeder.ensureClientHasNoPurchases(adminToken(), username);
    }

    @Given("M6 UI creates a purchase of {int} {string} for {string} and Admin deletes that sale")
    public void m6UiCreatesPurchaseAndAdminDeletesIt(int quantity, String plantName, String username) {
        String clientToken = apiClient.loginAsClient(username, passwordFor(username));
        Response purchaseResp = apiClient.createClientPurchase(
                clientToken, dataSeeder.getPlantId(plantName), quantity);
        assertEquals(201, purchaseResp.statusCode(), "Failed to create setup purchase: " + purchaseResp.asString());
        long saleId = purchaseResp.jsonPath().getLong("data.id");
        context.setTrackedPurchaseId(saleId);
        context.trackCreatedSale(saleId);

        Response deleteResp = apiClient.deleteAdminSale(adminToken(), saleId);
        assertEquals(200, deleteResp.statusCode(), "Failed to delete setup sale: " + deleteResp.asString());
    }

    @When("M6 Guest searches the catalog for {string}")
    public void m6GuestSearchesTheCatalogFor(String query) {
        new ClientM6CatalogPage(driver()).searchByName(query);
    }

    @When("M6 Guest clears and searches the catalog for {string}")
    public void m6GuestClearsAndSearchesTheCatalogFor(String query) {
        new ClientM6CatalogPage(driver()).clearAndSearch(query);
    }

    @When("M6 Guest filters the catalog by category {string}")
    public void m6GuestFiltersTheCatalogByCategory(String categoryName) {
        long categoryId = dataSeeder.getCategoryId(categoryName);
        new ClientM6CatalogPage(driver()).selectCategoryById(categoryId);
    }

    @When("M6 Guest clicks Buy on {string}")
    public void m6GuestClicksBuyOn(String plantName) {
        new ClientM6CatalogPage(driver()).clickBuyOnPlant(plantName);
    }

    @When("M6 Client logs in on the Client login page as {string}")
    public void m6ClientLogsInOnClientLoginPageAs(String username) {
        ClientLoginPage loginPage = new ClientLoginPage(driver());
        loginPage.login(username, passwordFor(username));
        loginPage.waitForUrlNotContains(ClientLoginPage.PATH);
    }

    @When("M6 Guest opens the Plant Details page for {string}")
    public void m6GuestOpensPlantDetailsPageFor(String plantName) {
        driver().manage().deleteAllCookies();
        long plantId = dataSeeder.getPlantId(plantName);
        new ClientM6PlantDetailsPage(driver()).open(plantId);
    }

    @When("M6 Guest opens the Plant Details page for unknown id {long}")
    public void m6GuestOpensPlantDetailsForUnknownId(long unknownId) {
        driver().manage().deleteAllCookies();
        new ClientM6PlantDetailsPage(driver()).open(unknownId);
    }

    @When("M6 Guest clicks Back to Catalog")
    public void m6GuestClicksBackToCatalog() {
        ClientM6PlantDetailsPage detailsPage = new ClientM6PlantDetailsPage(driver());
        detailsPage.clickBackToCatalog();
        detailsPage.waitForUrlContains(ClientM6CatalogPage.PATH);
    }

    @When("M6 Client opens the Buy Plant page for {string}")
    public void m6ClientOpensBuyPlantPageFor(String plantName) {
        long plantId = dataSeeder.getPlantId(plantName);
        new ClientM6BuyPlantPage(driver()).open(plantId);
    }

    @When("M6 Client changes buy quantity to {string}")
    public void m6ClientChangesBuyQuantityTo(String quantity) {
        new ClientM6BuyPlantPage(driver()).setQuantity(quantity);
    }

    @When("M6 Client clicks Confirm Purchase")
    public void m6ClientClicksConfirmPurchase() {
        new ClientM6BuyPlantPage(driver()).clickConfirmPurchase();
    }

    @When("M6 Client {string} logs in and opens My Purchases")
    public void m6ClientLogsInAndOpensMyPurchases(String username) {
        loginClientUiFresh(username);
        new ClientM6PurchasesPage(driver()).open();
    }

    @When("M6 Client {string} logs in, opens My Purchases, and reloads the page")
    public void m6ClientLogsInOpensMyPurchasesAndReloads(String username) {
        loginClientUiFresh(username);
        ClientM6PurchasesPage purchasesPage = new ClientM6PurchasesPage(driver()).open();
        purchasesPage.reload();
    }

    @Then("the M6 Plant Catalog should show at most {int} plants on page 1 sorted by name ascending")
    public void m6PlantCatalogShouldShowAtMostNPlantsSortedAsc(int maxPerPage) {
        List<CatalogCard> cards = new ClientM6CatalogPage(driver()).getVisibleCards();
        assertFalse(cards.isEmpty(), "Expected plant cards on page 1");
        assertTrue(cards.size() <= maxPerPage,
                "Expected at most " + maxPerPage + " cards on page 1, found " + cards.size());
        for (int i = 0; i < cards.size() - 1; i++) {
            String current = cards.get(i).name();
            String next = cards.get(i + 1).name();
            assertTrue(current.compareToIgnoreCase(next) <= 0,
                    "Catalog cards not sorted ascending: '" + current + "' before '" + next + "'");
        }
    }

    @And("every visible M6 catalog card should display name, category, two-decimal price, stock badge, and Buy button")
    public void everyVisibleM6CatalogCardShouldDisplayRequiredFields() {
        List<CatalogCard> cards = new ClientM6CatalogPage(driver()).getVisibleCards();
        for (CatalogCard card : cards) {
            assertFalse(card.name().isBlank(), "Card missing name");
            assertFalse(card.category().isBlank(), "Card missing category for " + card.name());
            assertTrue(card.price().matches("^\\d+(,\\d{3})*\\.\\d{2}$"),
                    "Price must have 2 decimal places for " + card.name() + ", got: " + card.price());
            assertFalse(card.badgeText().isBlank(), "Card missing stock badge for " + card.name());
        }
    }

    @And("the M6 catalog should show two-decimal prices for {string} \\({string}), {string} \\({string}), {string} \\({string}), and {string} \\({string})")
    public void m6CatalogShouldShowTwoDecimalPricesForFourPlants(
            String p1, String price1, String p2, String price2,
            String p3, String price3, String p4, String price4) {
        ClientM6CatalogPage catalog = new ClientM6CatalogPage(driver());
        assertEquals(price1, catalog.findCardByPlantName(p1).price(), "Price mismatch for " + p1);
        assertEquals(price2, catalog.findCardByPlantName(p2).price(), "Price mismatch for " + p2);
        assertEquals(price3, catalog.findCardByPlantName(p3).price(), "Price mismatch for " + p3);
        assertEquals(price4, catalog.findCardByPlantName(p4).price(), "Price mismatch for " + p4);
    }

    @Then("the M6 catalog card for {string} should have a red {string} badge, a disabled Buy button, and hide quantity {string}")
    public void m6CatalogCardShouldHaveRedOutOfStockBadgeAndDisabledBuy(
            String plantName, String expectedBadge, String hiddenQty) {
        CatalogCard card = new ClientM6CatalogPage(driver()).findCardByPlantName(plantName);
        assertEquals(expectedBadge, card.badgeText(), "Unexpected badge text for " + plantName);
        assertTrue(card.isRedBadge(), "Expected red badge (text-bg-danger) for " + plantName
                + ", got classes: " + card.badgeClasses());
        assertFalse(card.buyEnabled(), "Expected Buy button to be disabled for out-of-stock plant " + plantName);
        assertFalse(card.badgeText().contains(hiddenQty),
                "Stock badge must not reveal quantity " + hiddenQty + ": " + card.badgeText());
    }

    @Then("the M6 catalog card for {string} should have an orange {string} badge and an enabled Buy button")
    public void m6CatalogCardShouldHaveOrangeLowStockBadgeAndEnabledBuy(String plantName, String expectedBadge) {
        CatalogCard card = new ClientM6CatalogPage(driver()).findCardByPlantName(plantName);
        assertEquals(expectedBadge, card.badgeText(), "Unexpected badge text for " + plantName);
        assertTrue(card.isOrangeBadge(), "Expected orange badge (badge-orange) for " + plantName
                + ", got classes: " + card.badgeClasses());
        assertTrue(card.buyEnabled(), "Expected Buy button to be enabled for low-stock plant " + plantName);
    }

    @Then("the M6 catalog card for {string} should have a green {string} badge, an enabled Buy button, and hide quantity {string}")
    public void m6CatalogCardShouldHaveGreenInStockBadgeAndHideQuantity(
            String plantName, String expectedBadge, String hiddenQty) {
        CatalogCard card = new ClientM6CatalogPage(driver()).findCardByPlantName(plantName);
        assertEquals(expectedBadge, card.badgeText(), "Unexpected badge text for " + plantName);
        assertTrue(card.isGreenBadge(), "Expected green badge (text-bg-success) for " + plantName
                + ", got classes: " + card.badgeClasses());
        assertTrue(card.buyEnabled(), "Expected Buy button to be enabled for in-stock plant " + plantName);
        assertFalse(card.fullText().matches("(?s).*\\b" + hiddenQty + "\\b.*"),
                "In-stock card must not display exact quantity " + hiddenQty + ": " + card.fullText());
    }

    @Then("the M6 catalog should display only the plant {string}")
    public void m6CatalogShouldDisplayOnlyPlant(String expectedPlant) {
        List<String> names = new ClientM6CatalogPage(driver()).getVisibleCards()
                .stream().map(CatalogCard::name).toList();
        assertEquals(List.of(expectedPlant), names,
                "Expected catalog to show only '" + expectedPlant + "', found: " + names);
    }

    @Then("the M6 category filter should list {string} with {string} and {string}, and {string} with {string}")
    public void m6CategoryFilterShouldListExpectedHierarchy(
            String main1, String sub1a, String sub1b, String main2, String sub2) {
        Map<String, List<String>> groups = new ClientM6CatalogPage(driver()).getCategoryFilterGroups();
        assertTrue(groups.containsKey(main1), "Category filter missing group '" + main1 + "': " + groups);
        assertTrue(groups.get(main1).contains(sub1a), "Group '" + main1 + "' missing '" + sub1a + "': " + groups);
        assertTrue(groups.get(main1).contains(sub1b), "Group '" + main1 + "' missing '" + sub1b + "': " + groups);
        assertTrue(groups.containsKey(main2), "Category filter missing group '" + main2 + "': " + groups);
        assertTrue(groups.get(main2).contains(sub2), "Group '" + main2 + "' missing '" + sub2 + "': " + groups);
    }

    @Then("the M6 catalog should include {string}, {string}, and {string} and exclude {string}")
    public void m6CatalogShouldIncludeThreeAndExcludeOne(String p1, String p2, String p3, String excluded) {
        List<String> names = new ClientM6CatalogPage(driver()).getVisibleCards()
                .stream().map(CatalogCard::name).toList();
        assertTrue(names.contains(p1), "Expected '" + p1 + "' in " + names);
        assertTrue(names.contains(p2), "Expected '" + p2 + "' in " + names);
        assertTrue(names.contains(p3), "Expected '" + p3 + "' in " + names);
        assertFalse(names.contains(excluded), "Did not expect '" + excluded + "' in " + names);
    }

    @Then("M6 browser should be redirected to the Client login page")
    public void m6BrowserShouldBeRedirectedToClientLoginPage() {
        ClientLoginPage loginPage = new ClientLoginPage(driver());
        loginPage.waitForUrlContains(ClientLoginPage.PATH);
        assertTrue(loginPage.isAtLoginPage(), "Expected Client login page, got: " + loginPage.getCurrentUrl());
    }

    @Then("M6 browser should open the Buy Plant page for {string}")
    public void m6BrowserShouldOpenBuyPlantPageFor(String plantName) {
        long plantId = dataSeeder.getPlantId(plantName);
        String expectedPath = "/client/plants/" + plantId + "/buy";
        ClientM6BuyPlantPage buyPage = new ClientM6BuyPlantPage(driver());
        buyPage.waitForUrlContains(expectedPath);
        buyPage.waitUntilLoaded();
        assertEquals(expectedPath, buyPage.getCurrentPath(),
                "Expected Buy page path " + expectedPath + " after login, got: " + buyPage.getCurrentUrl());
        assertEquals(plantName, buyPage.getPlantName(), "Buy page showed wrong plant");
    }

    @Then("the M6 Plant Details page should show name {string}, category {string}, price {string}, green {string} badge, enabled Buy button, and hide quantity {string}")
    public void m6PlantDetailsPageShouldShowExpectedDetails(
            String name, String category, String price, String badgeText, String hiddenQty) {
        ClientM6PlantDetailsPage details = new ClientM6PlantDetailsPage(driver());
        assertTrue(details.isDetailsDisplayed(), "Expected Plant Details card to be visible");
        assertEquals(name, details.getPlantName());
        assertEquals(category, details.getCategoryPath());
        assertEquals(price, details.getPrice());
        assertEquals(badgeText, details.getStockBadgeText());
        assertTrue(details.isStockBadgeGreen(), "Expected green In Stock badge on Plant Details");
        assertTrue(details.isBuyButtonEnabled(), "Expected enabled Buy button on Plant Details");
        assertFalse(details.getDetailsCardText().matches("(?s).*\\b" + hiddenQty + "\\b.*"),
                "Plant Details must not display exact quantity " + hiddenQty + ": " + details.getDetailsCardText());
    }

    @Then("M6 browser should navigate to {string}")
    public void m6BrowserShouldNavigateTo(String expectedPath) {
        ClientM6CatalogPage page = new ClientM6CatalogPage(driver());
        page.waitForUrlContains(expectedPath);
        assertEquals(expectedPath, page.getCurrentPath());
    }

    @Then("the M6 Plant Details page should display {string} without price, stock badge, or Buy button")
    public void m6PlantDetailsPageShouldDisplayNotFoundWithoutPlantData(String expectedMessage) {
        ClientM6PlantDetailsPage details = new ClientM6PlantDetailsPage(driver());
        assertTrue(details.isNotFoundDisplayed(), "Expected Plant Not Found panel to be visible");
        assertEquals(expectedMessage, details.getNotFoundMessage());
        assertFalse(details.isDetailsDisplayed(), "Plant details card should not be visible");
        assertFalse(details.isPriceDisplayed(), "Price should not be displayed");
        assertFalse(details.isStockBadgeDisplayed(), "Stock badge should not be displayed");
        assertFalse(details.isBuyButtonDisplayed(), "Buy button should not be displayed");
    }

    @Then("the M6 Buy page should show plant {string}, unit price {string}, available stock {string}, default quantity {string}, total {string}, and enabled Confirm Purchase")
    public void m6BuyPageShouldShowInitialValues(
            String plantName, String unitPrice, String stock, String defaultQty, String totalPrice) {
        ClientM6BuyPlantPage buyPage = new ClientM6BuyPlantPage(driver());
        assertEquals(plantName, buyPage.getPlantName());
        assertEquals(unitPrice, buyPage.getUnitPrice());
        assertEquals(stock, buyPage.getAvailableStock());
        assertEquals(defaultQty, buyPage.getQuantityValue());
        assertEquals(totalPrice, buyPage.getTotalPrice());
        assertTrue(buyPage.isConfirmPurchaseEnabled(), "Confirm Purchase button should be enabled");
    }

    @Then("the M6 Buy page total price should be {string}")
    public void m6BuyPageTotalPriceShouldBe(String expectedTotal) {
        assertEquals(expectedTotal, new ClientM6BuyPlantPage(driver()).getTotalPrice());
    }

    @Then("the M6 Buy page should show {string}, available stock {string}, and disabled Confirm Purchase")
    public void m6BuyPageShouldShowOutOfStockState(String expectedMessage, String expectedStock) {
        ClientM6BuyPlantPage buyPage = new ClientM6BuyPlantPage(driver());
        assertTrue(buyPage.isOutOfStockBannerDisplayed(), "Expected out-of-stock message banner");
        assertTrue(buyPage.getOutOfStockBannerText().contains(expectedMessage),
                "Expected '" + expectedMessage + "', got: " + buyPage.getOutOfStockBannerText());
        assertEquals(expectedStock, buyPage.getAvailableStock());
        assertFalse(buyPage.isConfirmPurchaseEnabled(), "Confirm Purchase button should be disabled");
    }

    @Then("M6 browser should remain on the Buy Plant page for {string}")
    public void m6BrowserShouldRemainOnBuyPlantPageFor(String plantName) {
        long plantId = dataSeeder.getPlantId(plantName);
        String expectedPath = "/client/plants/" + plantId + "/buy";
        assertEquals(expectedPath, new ClientM6BuyPlantPage(driver()).getCurrentPath(),
                "Expected browser to remain on " + expectedPath);
    }

    @And("the M6 Buy page should show only the red quantity error {string}")
    public void m6BuyPageShouldShowOnlyRedQuantityError(String expectedError) {
        ClientM6BuyPlantPage buyPage = new ClientM6BuyPlantPage(driver());
        String actualError = buyPage.getQuantityErrorText();
        assertEquals(expectedError, actualError);
        String cardText = buyPage.getBuyCardText();
        assertFalse(cardText.contains("Quantity must be greater than 0"),
                "Should not also display greater-than-0 error");
        assertFalse(cardText.contains("available in stock"),
                "Should not also display stock error");
        // Verify Bootstrap danger/red validation color
        String color = buyPage.getQuantityErrorColor();
        assertNotNull(color);
        assertTrue(color.contains("220") || color.contains("234") || color.contains("176"),
                "Expected red validation error color, got: " + color);
    }

    @And("the M6 Buy page should show the quantity error {string}")
    public void m6BuyPageShouldShowQuantityError(String expectedError) {
        assertEquals(expectedError, new ClientM6BuyPlantPage(driver()).getQuantityErrorText());
    }

    @And("M6 UI confirms stock of plant {string} remained unchanged")
    public void m6UiConfirmsStockRemainedUnchanged(String plantName) {
        long plantId = dataSeeder.getPlantId(plantName);
        int currentStock = apiClient.getAdminPlantQuantity(adminToken(), plantId);
        assertEquals(context.getInitialStock().intValue(), currentStock,
                "Expected stock of '" + plantName + "' to remain " + context.getInitialStock()
                        + " but was " + currentStock);
    }

    @Then("M6 browser should open My Purchases with message {string}")
    public void m6BrowserShouldOpenMyPurchasesWithMessage(String expectedMessage) {
        ClientM6PurchasesPage purchasesPage = new ClientM6PurchasesPage(driver());
        purchasesPage.waitForUrlContains(ClientM6PurchasesPage.PATH);
        purchasesPage.waitUntilLoaded();
        assertEquals(ClientM6PurchasesPage.PATH, purchasesPage.getCurrentPath());
        assertTrue(purchasesPage.getPageAlertText().contains(expectedMessage),
                "Expected success alert '" + expectedMessage + "', got: " + purchasesPage.getPageAlertText());
    }

    @And("the newest M6 purchase row should show plant {string}, quantity {int}, unit price {string}, total price {string}, and a purchase date")
    public void newestM6PurchaseRowShouldMatch(
            String plantName, int quantity, String unitPrice, String totalPrice) {
        List<PurchaseRow> rows = new ClientM6PurchasesPage(driver()).getPurchaseRows();
        assertFalse(rows.isEmpty(), "Expected at least one purchase row on My Purchases");
        PurchaseRow newest = rows.get(0);
        context.trackCreatedSale(newest.id());
        assertEquals(plantName, newest.plantName());
        assertEquals(quantity, newest.quantity());
        assertEquals(unitPrice, newest.unitPrice());
        assertEquals(totalPrice, newest.totalPrice());
        assertFalse(newest.displayDate().isBlank(), "Purchase date should be displayed");
    }

    @And("M6 UI verifies stock of plant {string} decreased by {int} and catalog shows green {string} hiding {string}")
    public void m6UiVerifiesStockDecreasedAndCatalogBadge(
            String plantName, int delta, String expectedBadge, String hiddenQty) {
        long plantId = dataSeeder.getPlantId(plantName);
        int currentStock = apiClient.getAdminPlantQuantity(adminToken(), plantId);
        int expectedStock = context.getInitialStock() - delta;
        assertEquals(expectedStock, currentStock,
                "Expected stock of '" + plantName + "' to decrease from "
                        + context.getInitialStock() + " to " + expectedStock + " but was " + currentStock);

        ClientM6CatalogPage catalog = new ClientM6CatalogPage(driver()).open();
        CatalogCard card = catalog.findCardByPlantName(plantName);
        assertEquals(expectedBadge, card.badgeText());
        assertTrue(card.isGreenBadge(), "Expected green badge for " + plantName);
        assertFalse(card.fullText().matches("(?s).*\\b" + hiddenQty + "\\b.*"),
                "Catalog card must not expose quantity " + hiddenQty + ": " + card.fullText());
    }

    @Then("M6 My Purchases should show {string} with quantity {int}, unit price {string}, total price {string}, exclude {string}, and be ordered newest first")
    public void m6MyPurchasesShouldShowRowWithHistoricalPriceAndOrder(
            String expectedPlant, int expectedQty, String expectedUnitPrice,
            String expectedTotal, String excludedPlant) {
        List<PurchaseRow> rows = new ClientM6PurchasesPage(driver()).getPurchaseRows();
        assertFalse(rows.isEmpty(), "Expected purchase rows for logged-in client");

        boolean foundMatch = rows.stream().anyMatch(r ->
                r.plantName().equals(expectedPlant)
                        && r.quantity() == expectedQty
                        && r.unitPrice().equals(expectedUnitPrice)
                        && r.totalPrice().equals(expectedTotal));
        assertTrue(foundMatch, "Expected purchase row (" + expectedPlant + ", qty=" + expectedQty
                + ", unit=" + expectedUnitPrice + ", total=" + expectedTotal + ") in " + rows);

        boolean foundExcluded = rows.stream().anyMatch(r -> r.plantName().equals(excludedPlant));
        assertFalse(foundExcluded, "Did not expect other client's purchase '" + excludedPlant + "' in " + rows);

        // Verify newest-first ordering using ISO UTC timestamps on rows
        for (int i = 0; i < rows.size() - 1; i++) {
            String d1 = rows.get(i).isoDate();
            String d2 = rows.get(i + 1).isoDate();
            if (d1 != null && !d1.isBlank() && d2 != null && !d2.isBlank()) {
                assertFalse(Instant.parse(d1).isBefore(Instant.parse(d2)),
                        "Purchases not ordered newest first: " + d1 + " appeared before " + d2);
            }
        }
    }

    @Then("M6 My Purchases should show {string} with quantity {int}, unit price {string}, total price {string}, and exclude {string}")
    public void m6MyPurchasesShouldShowRowAndExclude(
            String expectedPlant, int expectedQty, String expectedUnitPrice,
            String expectedTotal, String excludedPlant) {
        List<PurchaseRow> rows = new ClientM6PurchasesPage(driver()).getPurchaseRows();
        assertFalse(rows.isEmpty(), "Expected purchase rows for logged-in client");

        boolean foundMatch = rows.stream().anyMatch(r ->
                r.plantName().equals(expectedPlant)
                        && r.quantity() == expectedQty
                        && r.unitPrice().equals(expectedUnitPrice)
                        && r.totalPrice().equals(expectedTotal));
        assertTrue(foundMatch, "Expected purchase row (" + expectedPlant + ", qty=" + expectedQty
                + ", unit=" + expectedUnitPrice + ", total=" + expectedTotal + ") in " + rows);

        boolean foundExcluded = rows.stream().anyMatch(r -> r.plantName().equals(excludedPlant));
        assertFalse(foundExcluded, "Did not expect '" + excludedPlant + "' in " + rows);
    }

    @Then("M6 My Purchases should display empty message {string} with no purchase rows")
    public void m6MyPurchasesShouldDisplayEmptyMessage(String expectedMessage) {
        ClientM6PurchasesPage page = new ClientM6PurchasesPage(driver());
        assertTrue(page.isEmptyStateDisplayed(), "Expected empty-state message on My Purchases");
        assertEquals(expectedMessage, page.getEmptyStateText());
        assertTrue(page.getPurchaseRows().isEmpty(), "Expected zero purchase rows");
    }

    @Then("the deleted M6 purchase should no longer appear on My Purchases")
    public void deletedM6PurchaseShouldNoLongerAppearOnMyPurchases() {
        Long deletedId = context.getTrackedPurchaseId();
        ClientM6PurchasesPage page = new ClientM6PurchasesPage(driver());
        List<PurchaseRow> rows = page.getPurchaseRows();
        boolean stillPresent = rows.stream().anyMatch(r -> r.id() == deletedId);
        assertFalse(stillPresent, "Deleted purchase id=" + deletedId + " still visible on My Purchases");
        if (rows.isEmpty()) {
            assertTrue(page.isEmptyStateDisplayed(),
                    "Expected empty state message when deleted purchase was the only purchase");
            assertEquals("You have not made any purchases yet.", page.getEmptyStateText());
        }
    }
}
