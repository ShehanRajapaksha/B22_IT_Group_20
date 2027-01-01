package com.sparkz.qa_automation.steps.m4;

import com.sparkz.qa_automation.api.ApiClient;
import com.sparkz.qa_automation.api.endpoints.M1Endpoints;
import com.sparkz.qa_automation.config.M4DriverManager;
import com.sparkz.qa_automation.config.TestConfig;
import com.sparkz.qa_automation.pages.client.ClientLoginPage;
import com.sparkz.qa_automation.pages.client.ClientM6BuyPlantPage;
import com.sparkz.qa_automation.pages.client.ClientM6PurchasesPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class M4Member4BugSteps {

    private static final ZoneId SRI_LANKA_ZONE = ZoneId.of("Asia/Colombo");
    private static final DateTimeFormatter PURCHASE_DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM uuuu, HH:mm", Locale.ENGLISH)
                    .withZone(SRI_LANKA_ZONE);
    private static final Pattern MONEY_PATTERN =
            Pattern.compile("(\\d[\\d,]*\\.\\d{2})");

    private final ApiClient apiClient = new ApiClient();

    private String clientToken;
    private ClientM6PurchasesPage purchasesPage;
    private ClientM6BuyPlantPage buyPlantPage;

    @Given("the Member 4 client is logged in")
    public void theMemberFourClientIsLoggedIn() {
        clientToken = apiClient.loginAsClient();

        ClientLoginPage loginPage = new ClientLoginPage(driver()).open();
        loginPage.login(TestConfig.getClientUsername(), TestConfig.getClientPassword());
        loginPage.waitForUrlNotContains(ClientLoginPage.PATH);
        assertFalse(loginPage.getCurrentPath().startsWith(ClientLoginPage.PATH),
                "Expected client login to succeed");
    }

    @When("the client opens My Purchases")
    public void theClientOpensMyPurchases() {
        purchasesPage = new ClientM6PurchasesPage(driver()).open();
    }

    @Then("a purchase date should be displayed in Sri Lanka time")
    public void aPurchaseDateShouldBeDisplayedInSriLankaTime() {
        Response response = apiClient.get(
                M1Endpoints.CLIENT_PURCHASES + "?page=1&size=10",
                clientToken);
        assertEquals(200, response.statusCode(),
                "Could not retrieve the client's purchases");

        List<Map<String, Object>> purchases =
                response.jsonPath().getList("data.content");
        assertNotNull(purchases, "Purchase list was missing from the API response");
        assertFalse(purchases.isEmpty(),
                "The client account must have a purchase to verify its displayed date");

        Map<String, Object> purchase = purchases.get(0);
        long purchaseId = Long.parseLong(String.valueOf(purchase.get("id")));
        Instant purchaseInstant = Instant.parse(
                String.valueOf(purchase.get("purchaseDate")));
        String expectedDate = PURCHASE_DATE_FORMAT.format(purchaseInstant);
        String actualDate = purchasesPage.getPurchaseRows().stream()
                .filter(row -> row.id() == purchaseId)
                .map(ClientM6PurchasesPage.PurchaseRow::displayDate)
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Purchase was not rendered on My Purchases: " + purchaseId));

        assertEquals(expectedDate, actualDate,
                "My Purchases must display the purchase date in Sri Lanka time");
    }

    @When("the client opens Buy Plant for {string}")
    public void theClientOpensBuyPlantFor(String plantName) {
        Response response = apiClient.get(
                M1Endpoints.CLIENT_PUBLIC_PLANTS + "?page=1&size=100");
        assertEquals(200, response.statusCode(),
                "Could not retrieve the public plant catalog");

        List<Map<String, Object>> plants =
                response.jsonPath().getList("data.content");
        assertNotNull(plants, "Plant catalog was missing from the API response");

        Map<String, Object> plant = plants.stream()
                .filter(candidate -> plantName.equalsIgnoreCase(
                        String.valueOf(candidate.get("name"))))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Plant not found in the catalog: " + plantName));

        long plantId = Long.parseLong(String.valueOf(plant.get("id")));
        buyPlantPage = new ClientM6BuyPlantPage(driver()).open(plantId);

        assertMoneyEquals("45.00", buyPlantPage.getUnitPrice(),
                "The reported orange plant should have a unit price of 45.00");
    }

    @Then("Buy Plant totals should match the unit price for quantities 9, 12, and 14")
    public void buyPlantTotalsShouldMatchForReportedQuantities() {
        assertAll("Buy Plant quantity totals",
                () -> assertBuyPlantTotalForQuantity("405.00", 9),
                () -> assertBuyPlantTotalForQuantity("540.00", 12),
                () -> assertBuyPlantTotalForQuantity("630.00", 14));
    }

    private void assertBuyPlantTotalForQuantity(String expectedTotal, int quantity) {
        buyPlantPage.setQuantity(String.valueOf(quantity));
        assertMoneyEquals(expectedTotal, buyPlantPage.getTotalPrice(),
                "Incorrect Buy Plant total for quantity " + quantity);
    }

    private WebDriver driver() {
        return M4DriverManager.getDriver();
    }

    private static void assertMoneyEquals(
            String expected, String actualText, String message) {
        Matcher matcher = MONEY_PATTERN.matcher(actualText);
        assertTrue(matcher.find(), "Could not read a monetary value from: " + actualText);
        assertEquals(0, new BigDecimal(expected).compareTo(
                        new BigDecimal(matcher.group(1).replace(",", ""))),
                message);
    }
}
