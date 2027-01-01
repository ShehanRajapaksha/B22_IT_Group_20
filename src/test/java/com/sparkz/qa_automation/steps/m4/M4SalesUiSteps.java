
package com.sparkz.qa_automation.steps.m4;

import com.sparkz.qa_automation.api.M4SalesApiClient;
import com.sparkz.qa_automation.config.TestConfig;
import com.sparkz.qa_automation.config.M4DriverManager;
import com.sparkz.qa_automation.pages.admin.M4AdminSalesPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static com.sparkz.qa_automation.pages.admin.M4AdminSalesPage.SALE_ROWS;

public class M4SalesUiSteps {

    private WebDriver driver;
    private WebDriverWait wait;
    private M4AdminSalesPage salesPage;

    private List<Map<String, Object>> apiSales = new ArrayList<>();

    private int testPlantId;
    private int originalStock;
    private int testQuantity = 2;

    private int createdSaleId;
    private int deletedSaleId;

    private String testPlantName;

    private LocalDate selectedDateFrom;
    private LocalDate selectedDateTo;

    private Set<Integer> existingSaleIds = new HashSet<>();

    // =========================================================
    // LOGIN
    // =========================================================

    @Given("I am logged in as an admin")
    public void loginAsAdmin() {

        driver = M4DriverManager.getDriver();

        wait = new WebDriverWait(
                driver,
                Duration.ofSeconds(15)
        );

        salesPage = new M4AdminSalesPage(driver, wait);
        salesPage.login(TestConfig.getAdminUsername(), TestConfig.getAdminPassword());

        assertFalse(
                driver.getCurrentUrl().contains("/admin/login"),
                "Admin login failed."
        );
    }

    // =========================================================
    // COMMON METHODS
    // =========================================================

    @When("I open the sales management page")
    public void openSalesManagementPage() {

        goToSalesPage();

        apiSales = M4SalesApiClient.getFirstPageSales();

        waitForApiRows(apiSales);
    }

    private void goToSalesPage() {

        salesPage.open();
        waitForSalesToLoad();
    }

    private void waitForSalesToLoad() {

        salesPage.waitForSalesToLoad();
    }

    private List<WebElement> saleRows() {
        return salesPage.getSaleRows();
    }

    private String cellText(
            WebElement row,
            String cssClass) {

        return row.findElement(
                By.cssSelector(cssClass)
        ).getText().trim();
    }

    private BigDecimal money(String value) {

        return new BigDecimal(
                value.replace(",", "")
                        .replace("Rs.", "")
                        .replace("LKR", "")
                        .trim()
        ).setScale(2, RoundingMode.HALF_UP);
    }

    private int number(Object value) {

        return Integer.parseInt(
                String.valueOf(value)
        );
    }

    private int rowId(WebElement row) {

        return Integer.parseInt(
                row.getAttribute("data-id")
        );
    }

    private void clickSearch() {

        salesPage.clickSearch();

        waitForSalesToLoad();
    }

    // Wait until the UI rows match the API results.
    // This handles asynchronous frontend loading.

    private void waitForApiRows(
            List<Map<String, Object>> expectedSales) {

        wait.until(d -> {

            List<WebElement> rows =
                    d.findElements(SALE_ROWS);

            if (expectedSales.isEmpty()) {

                boolean emptyMessageVisible =
                        !d.findElements(
                                By.cssSelector(
                                        "[data-testid='sales-empty']"
                                )
                        ).isEmpty();

                return rows.isEmpty()
                        && emptyMessageVisible;
            }

            if (rows.size() != expectedSales.size()) {
                return false;
            }

            for (int i = 0; i < rows.size(); i++) {

                int uiId = rowId(rows.get(i));

                int apiId = number(
                        expectedSales.get(i).get("id")
                );

                if (uiId != apiId) {
                    return false;
                }
            }

            return true;
        });
    }

    // Search button step used by multiple scenarios.

    @When("I click the Search button")
    public void clickSearchButton() {

        clickSearch();
    }

    private void enterDate(
        String id,
        String date) {

    WebElement field = driver.findElement(
            By.id(id)
    );

    ((JavascriptExecutor) driver).executeScript(
            "const input = arguments[0];" +
            "const value = arguments[1];" +
            "input.value = value;" +
            "input.dispatchEvent(new Event('input', { bubbles: true }));" +
            "input.dispatchEvent(new Event('change', { bubbles: true }));",
            field,
            date
    );
}

    private LocalDate sriLankaDate(Object isoValue) {

        return Instant.parse(
                String.valueOf(isoValue)
        ).atZone(
                ZoneId.of("Asia/Colombo")
        ).toLocalDate();
    }

    private void openSellPageInternal() {

        salesPage.openSellForm();
    }

    private void selectPlant(int plantId) {

        salesPage.selectPlant(plantId);
    }

    private void enterQuantity(int quantity) {

        salesPage.enterQuantity(quantity);
    }

    private void submitSale() {

        salesPage.submitSale();
    }

    private void rememberExistingSaleIds() {

        existingSaleIds.clear();

        for (Map<String, Object> sale :
                M4SalesApiClient.getAllSales()) {

            existingSaleIds.add(
                    number(sale.get("id"))
            );
        }
    }

    private Map<String, Object> findNewSale(
            int quantity) {

        return M4SalesApiClient.getAllSales()
                .stream()
                .filter(s ->
                        !existingSaleIds.contains(
                                number(s.get("id"))
                        )
                )
                .filter(s ->
                        String.valueOf(
                                s.get("plantName")
                        ).equals(testPlantName)
                )
                .filter(s ->
                        number(s.get("quantity")) == quantity
                )
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError(
                                "Newly created sale was not found in the API."
                        )
                );
    }

    private Map<String, Object> chooseAvailablePlant(
            int minimumStock) {

        List<Map<String, Object>> plants =
                M4SalesApiClient.getInStockPlants();

        assertFalse(
                plants.isEmpty(),
                "No in-stock plants are available."
        );

        Map<String, Object> selectedPlant = plants.stream()
                .filter(p ->
                        number(p.get("quantity")) >= minimumStock
                )
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError(
                                "No plant has the required minimum stock: "
                                        + minimumStock
                        )
                );

        testPlantId = number(
                selectedPlant.get("id")
        );

        testPlantName = String.valueOf(
                selectedPlant.get("name")
        );

        originalStock = number(
                selectedPlant.get("quantity")
        );

        return selectedPlant;
    }

    // =========================================================
    // M4_UI_01 - TABLE COLUMNS
    // =========================================================

    @Then("the sales table should display the correct columns")
    public void verifySalesTableColumns() {

        Set<String> headers = new HashSet<>();

        for (WebElement header :
                driver.findElements(
                        By.cssSelector("#sales-table thead th")
                )) {

            headers.add(
                    header.getText()
                            .trim()
                            .toLowerCase()
            );
        }

        assertTrue(headers.contains("plant"));
        assertTrue(headers.contains("quantity"));
        assertTrue(headers.contains("total price"));
        assertTrue(headers.contains("sold date"));
        assertTrue(headers.contains("customer"));
        assertTrue(headers.contains("actions"));
    }

    @Then("the first page should display 10 sales records")
    public void verifyFirstPageSalesCount() {

        assertEquals(
                10,
                saleRows().size(),
                "First page should contain 10 sale records."
        );

        assertEquals(
                10,
                apiSales.size(),
                "API should return 10 records on the first page."
        );
    }

    @Then("the sales records should display Admin and Client customer values")
    public void verifyCustomerValues() {

        Set<String> types = new HashSet<>();

        List<WebElement> rows = saleRows();

        assertEquals(
                apiSales.size(),
                rows.size()
        );

        for (int i = 0; i < rows.size(); i++) {

            String uiCustomer = cellText(
                    rows.get(i),
                    ".sale-customer"
            );

            String apiCustomer = String.valueOf(
                    apiSales.get(i).get("customer")
            ).trim();

            String type = String.valueOf(
                    apiSales.get(i).get("customerType")
            ).toUpperCase();

            assertEquals(
                    apiCustomer,
                    uiCustomer,
                    "Customer value does not match API."
            );

            types.add(type);
        }

        assertTrue(
                types.contains("ADMIN"),
                "Admin sales were not found on the first page."
        );

        assertTrue(
                types.contains("CLIENT"),
                "Client sales were not found on the first page."
        );
    }

    @Then("the sales records should display correct total prices")
    public void verifyTotalPrices() {

        List<WebElement> rows = saleRows();

        for (int i = 0; i < rows.size(); i++) {

            Map<String, Object> sale = apiSales.get(i);

            BigDecimal unitPrice = money(
                    String.valueOf(sale.get("unitPrice"))
            );

            BigDecimal quantity = new BigDecimal(
                    String.valueOf(sale.get("quantity"))
            );

            BigDecimal expected = unitPrice
                    .multiply(quantity)
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal apiTotal = money(
                    String.valueOf(sale.get("totalPrice"))
            );

            BigDecimal uiTotal = money(
                    cellText(rows.get(i), ".sale-total")
            );

            assertEquals(
                    0,
                    expected.compareTo(apiTotal),
                    "API total price calculation is incorrect."
            );

            assertEquals(
                    0,
                    apiTotal.compareTo(uiTotal),
                    "UI total price does not match API."
            );
        }
    }

    // =========================================================
    // M4_UI_02 - ADMIN FILTER
    // =========================================================

    @When("I select Admin from the customer type filter")
    public void selectAdminFilter() {

        salesPage.selectCustomerType("Admin");

        wait.until(
                d -> d.getCurrentUrl().contains("customerType=ADMIN")
        );

        apiSales = M4SalesApiClient.getSalesByCustomerType(
                "ADMIN"
        );

        waitForApiRows(apiSales);
    }

    @Then("only Admin sales records should be displayed")
    public void verifyAdminFilter() {

        List<WebElement> rows = saleRows();

        assertEquals(
                apiSales.size(),
                rows.size()
        );

        for (WebElement row : rows) {

            assertEquals(
                    "Admin",
                    cellText(row, ".sale-customer")
            );
        }
    }

    // =========================================================
    // M4_UI_03 - CLIENT FILTER
    // =========================================================

    @When("I select Client from the customer type filter")
    public void selectClientFilter() {

        salesPage.selectCustomerType("Client");

        wait.until(
                d -> d.getCurrentUrl().contains("customerType=CLIENT")
        );

        apiSales = M4SalesApiClient.getSalesByCustomerType(
                "CLIENT"
        );

        waitForApiRows(apiSales);
    }

    @Then("only Client sales records should be displayed")
    public void verifyClientFilter() {

        List<WebElement> rows = saleRows();

        assertEquals(
                apiSales.size(),
                rows.size()
        );

        for (WebElement row : rows) {

            assertNotEquals(
                    "Admin",
                    cellText(row, ".sale-customer")
            );
        }
    }

    // =========================================================
    // M4_UI_04 - SEARCH
    // =========================================================

    @When("I enter {string} in the sales search box")
    public void enterSearchText(String text) {

        salesPage.enterSearch(text);
    }

    @Then("only Admin sales should be displayed in search results")
    public void verifyAdminSearch() {

        apiSales = M4SalesApiClient.getSalesBySearch(
                "admin"
        );

        waitForApiRows(apiSales);

        List<WebElement> rows = saleRows();

        assertEquals(
                apiSales.size(),
                rows.size()
        );

        for (WebElement row : rows) {

            assertEquals(
                    "Admin",
                    cellText(row, ".sale-customer")
            );
        }
    }

    @Then("the Aloe Vera search results should match the API")
    public void verifyAloeSearch() {

        apiSales = M4SalesApiClient.getSalesBySearch(
                "aloe"
        );

        waitForApiRows(apiSales);

        List<WebElement> rows = saleRows();

        assertEquals(
                apiSales.size(),
                rows.size()
        );

        if (apiSales.isEmpty()) {

            assertTrue(
                    driver.getPageSource().contains("No sales found"),
                    "No sales found message was not displayed."
            );

            return;
        }

        for (int i = 0; i < rows.size(); i++) {

            String uiPlant = cellText(
                    rows.get(i),
                    ".sale-plant"
            );

            String apiPlant = String.valueOf(
                    apiSales.get(i).get("plantName")
            );

            assertTrue(
                    uiPlant.toLowerCase().contains("aloe"),
                    "Search result does not contain Aloe."
            );

            assertEquals(
                    apiPlant,
                    uiPlant
            );
        }
    }

    // =========================================================
    // M4_UI_05 - DATE RANGE
    // =========================================================

    @When("I apply a date range containing the existing sales")
    public void applyExistingSalesDateRange() {

        List<Map<String, Object>> allSales =
                M4SalesApiClient.getAllSales();

        assertFalse(
                allSales.isEmpty(),
                "Date-range test requires existing sales."
        );

        List<LocalDate> dates = new ArrayList<>();

        for (Map<String, Object> sale : allSales) {

            dates.add(
                    sriLankaDate(sale.get("soldDate"))
            );
        }

        selectedDateFrom = dates.stream()
                .min(Comparator.naturalOrder())
                .orElseThrow();

        selectedDateTo = dates.stream()
                .max(Comparator.naturalOrder())
                .orElseThrow();

        enterDate(
                "soldFrom",
                selectedDateFrom.toString()
        );

        enterDate(
                "soldTo",
                selectedDateTo.toString()
        );

        assertEquals(
                selectedDateFrom.toString(),
                driver.findElement(By.id("soldFrom"))
                        .getAttribute("value"),
                "Sold from date was not entered correctly."
        );

        assertEquals(
                selectedDateTo.toString(),
                driver.findElement(By.id("soldTo"))
                        .getAttribute("value"),
                "Sold to date was not entered correctly."
        );

        // Get the expected filtered records from the API.
        apiSales = M4SalesApiClient.getSales(
                Map.of(
                        "soldFrom", selectedDateFrom.toString(),
                        "soldTo", selectedDateTo.toString(),
                        "page", 1,
                        "size", 10
                )
        );

        // Submit the UI filter.
        clickSearch();

        // Wait for the asynchronous UI response.
        waitForApiRows(apiSales);
    }

    @Then("the displayed sales should match the selected date range")
    public void verifyDateRangeResults() {

        waitForApiRows(apiSales);

        List<WebElement> rows = saleRows();

        assertEquals(
                apiSales.size(),
                rows.size(),
                "Date-filtered UI records do not match API."
        );

        for (int i = 0; i < rows.size(); i++) {

            int uiId = rowId(rows.get(i));

            int apiId = number(
                    apiSales.get(i).get("id")
            );

            assertEquals(
                    apiId,
                    uiId,
                    "Date-filtered sale does not match API."
            );

            String dateTitle = rows.get(i)
                    .findElement(By.cssSelector(".sale-date"))
                    .getAttribute("title");

            assertFalse(
                    dateTitle == null || dateTitle.isBlank(),
                    "Sale date title is missing."
            );

            LocalDate saleDate = sriLankaDate(dateTitle);

            assertFalse(
                    saleDate.isBefore(selectedDateFrom),
                    "Sale date is before the selected start date."
            );

            assertFalse(
                    saleDate.isAfter(selectedDateTo),
                    "Sale date is after the selected end date."
            );
        }
    }

    // =========================================================
    // M4_UI_06 - INVALID DATE RANGE
    // =========================================================

    @When("I enter an invalid sales date range")
    public void enterInvalidDateRange() {

        enterDate(
                "soldFrom",
                "2026-11-21"
        );

        enterDate(
                "soldTo",
                "2026-11-01"
        );
    }

    @Then("the invalid date range error should be displayed")
    public void verifyInvalidDateRangeError() {

        String error = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("soldTo-error")
                )
        ).getText();

        assertTrue(
                error.contains("Sold to")
                        && error.contains("Sold from"),
                "Unexpected date validation message: " + error
        );
    }

    // =========================================================
    // M4_UI_07 - SORTING
    // =========================================================

    @Then("the sales should initially be sorted by sold date descending")
    public void verifyDefaultSort() {

        WebElement header = driver.findElement(
                By.cssSelector("th[data-sort='soldDate']")
        );

        assertEquals(
                "descending",
                header.getAttribute("aria-sort")
        );

        verifyActualSort(
                "soldDate",
                "descending"
        );
    }

    private void clickSort(String column) {

        WebElement sortButton = wait.until(
                ExpectedConditions.elementToBeClickable(
                        By.cssSelector(
                                "th[data-sort='" + column + "'] .sort-link"
                        )
                )
        );

        sortButton.click();

        waitForSalesToLoad();
    }

    private void verifySortDirection(
            String column,
            String direction) {

        String actual = driver.findElement(
                By.cssSelector(
                        "th[data-sort='" + column + "']"
                )
        ).getAttribute("aria-sort");

        assertEquals(
                direction,
                actual,
                "Incorrect sorting direction for " + column
        );

        verifyActualSort(
                column,
                direction
        );
    }

    private void verifyActualSort(
            String column,
            String direction) {

        List<WebElement> rows = saleRows();

        if (rows.size() < 2) {
            return;
        }

        for (int i = 0; i < rows.size() - 1; i++) {

            WebElement first = rows.get(i);
            WebElement second = rows.get(i + 1);

            int comparison = compareRows(
                    first,
                    second,
                    column
            );

            if (direction.equals("ascending")) {

                assertTrue(
                        comparison <= 0,
                        "Rows are not sorted ascending by " + column
                );

            } else {

                assertTrue(
                        comparison >= 0,
                        "Rows are not sorted descending by " + column
                );
            }
        }
    }

    private int compareRows(
            WebElement first,
            WebElement second,
            String column) {

        switch (column) {

            case "plantName":

                return cellText(first, ".sale-plant")
                        .compareToIgnoreCase(
                                cellText(second, ".sale-plant")
                        );

            case "quantity":

                return Integer.compare(
                        Integer.parseInt(
                                cellText(first, ".sale-quantity")
                        ),
                        Integer.parseInt(
                                cellText(second, ".sale-quantity")
                        )
                );

            case "totalPrice":

                return money(
                        cellText(first, ".sale-total")
                ).compareTo(
                        money(
                                cellText(second, ".sale-total")
                        )
                );

            case "soldDate":

                String firstDate = first.findElement(
                        By.cssSelector(".sale-date")
                ).getAttribute("title");

                String secondDate = second.findElement(
                        By.cssSelector(".sale-date")
                ).getAttribute("title");

                return Instant.parse(firstDate)
                        .compareTo(
                                Instant.parse(secondDate)
                        );

            default:

                throw new IllegalArgumentException(
                        "Unsupported sort column: " + column
                );
        }
    }

    @When("I sort the sales by plant name")
    public void sortByPlantName() {
        clickSort("plantName");
    }

    @Then("the sales should be sorted by plant name ascending")
    public void verifyPlantAscending() {
        verifySortDirection("plantName", "ascending");
    }

    @When("I reverse the plant name sorting")
    public void reversePlantSorting() {
        clickSort("plantName");
    }

    @Then("the sales should be sorted by plant name descending")
    public void verifyPlantDescending() {
        verifySortDirection("plantName", "descending");
    }

    @When("I sort the sales by quantity")
    public void sortByQuantity() {
        clickSort("quantity");
    }

    @Then("the sales should be sorted by quantity ascending")
    public void verifyQuantityAscending() {
        verifySortDirection("quantity", "ascending");
    }

    @When("I sort the sales by total price")
    public void sortByTotalPrice() {
        clickSort("totalPrice");
    }

    @Then("the sales should be sorted by total price ascending")
    public void verifyTotalAscending() {
        verifySortDirection("totalPrice", "ascending");
    }

    @When("I sort the sales by sold date")
    public void sortBySoldDate() {
        clickSort("soldDate");
    }

    @Then("the sales should be sorted by sold date ascending")
    public void verifyDateAscending() {
        verifySortDirection("soldDate", "ascending");
    }

    // =========================================================
    // M4_UI_08 - PAGINATION
    // =========================================================

    @Then("sales pagination should display the correct records")
    public void verifyPagination() {

        List<Map<String, Object>> allSales =
                M4SalesApiClient.getAllSales();

        int total = allSales.size();

        if (total <= 10) {

            assertEquals(
                    total,
                    saleRows().size(),
                    "Displayed record count is incorrect."
            );

            return;
        }

        assertEquals(
                10,
                saleRows().size(),
                "First page should contain 10 records."
        );

        // Remember first-page IDs.
        Set<Integer> firstPageIds = new HashSet<>();

        for (WebElement row : saleRows()) {
            firstPageIds.add(rowId(row));
        }

        // Find page 2.
        WebElement pageTwo = wait.until(
                ExpectedConditions.presenceOfElementLocated(
                        By.xpath(
                                "//button[contains(@class,'page-link')"
                                        + " and normalize-space()='2']"
                        )
                )
        );

        // Scroll page 2 into the visible area.
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center'});",
                pageTwo
        );

        wait.until(
                ExpectedConditions.elementToBeClickable(pageTwo)
        );

        // Click using JavaScript to avoid click interception.
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].click();",
                pageTwo
        );

        wait.until(
                ExpectedConditions.textToBePresentInElementLocated(
                        By.cssSelector("#pagination .active"),
                        "2"
                )
        );

        int expectedSecondPage = Math.min(
                total - 10,
                10
        );

        // Wait for the second page records to load.
        wait.until(d -> {

            List<WebElement> rows =
                    d.findElements(SALE_ROWS);

            if (rows.size() != expectedSecondPage) {
                return false;
            }

            if (rows.isEmpty()) {
                return false;
            }

            return !firstPageIds.contains(
                    rowId(rows.get(0))
            );
        });

        assertEquals(
                expectedSecondPage,
                saleRows().size(),
                "Second page record count is incorrect."
        );
    }

    // =========================================================
    // M4_UI_09 - EMPTY SEARCH
    // =========================================================

    @When("I search for a value that does not exist")
    public void searchNonExistingValue() {
        salesPage.enterSearch("NonExistingQuery123");

        clickSearch();
    }

    @Then("the no sales found message should be displayed")
    public void verifyNoSalesFound() {

        wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector(
                                "[data-testid='sales-empty']"
                        )
                )
        );

        assertTrue(
                saleRows().isEmpty()
        );

        assertEquals(
                "No sales found",
                driver.findElement(
                        By.cssSelector(
                                "[data-testid='sales-empty']"
                        )
                ).getText().trim()
        );
    }

    // =========================================================
    // M4_UI_10 - SELL PLANT NAVIGATION
    // =========================================================

    @When("I click the Sell Plant button")
    public void clickSellPlant() {

        driver.findElement(
                By.cssSelector(
                        "[data-testid='sell-plant']"
                )
        ).click();

        wait.until(
                ExpectedConditions.urlContains(
                        "/admin/sales/new"
                )
        );
    }

    @Then("the Sell Plant form should be displayed")
    public void verifySellPlantForm() {

        assertTrue(
                driver.getCurrentUrl().contains(
                        "/admin/sales/new"
                )
        );

        assertTrue(salesPage.isSellFormDisplayed());
        assertTrue(salesPage.isPlantSelectDisplayed());
        assertTrue(salesPage.isQuantityInputDisplayed());
        assertTrue(salesPage.isSellButtonDisplayed());
    }

    // =========================================================
    // M4_UI_11 - IN-STOCK DROPDOWN
    // =========================================================

    @When("I open the Sell Plant page")
    public void openSellPlantPage() {

        openSellPageInternal();
    }

    @Then("the plant dropdown should contain only in-stock plants")
    public void verifyPlantDropdown() {

        List<Map<String, Object>> plants =
                M4SalesApiClient.getInStockPlants();

        List<WebElement> options = salesPage.getPlantOptions();

        assertEquals(
                plants.size() + 1,
                options.size(),
                "Dropdown should contain the placeholder and all in-stock plants."
        );

        for (Map<String, Object> plant : plants) {

            String id = String.valueOf(
                    plant.get("id")
            );

            String name = String.valueOf(
                    plant.get("name")
            );

            String stock = String.valueOf(
                    plant.get("quantity")
            );

            WebElement option = options.stream()
                    .filter(o ->
                            o.getAttribute("value").equals(id)
                    )
                    .findFirst()
                    .orElseThrow(() ->
                            new AssertionError(
                                    "In-stock plant missing: " + name
                            )
                    );

            assertTrue(
                    option.getText().contains(name)
            );

            assertTrue(
                    option.getText().contains(
                            "Stock: " + stock
                    )
            );
        }
    }

    // =========================================================
    // M4_UI_12 - VALID SALE AND STOCK REDUCTION
    // =========================================================

    @When("I create a valid sale for an in-stock plant")
    public void createValidSale() {

        openSellPageInternal();

        // Keep at least one item in stock after selling.
        chooseAvailablePlant(testQuantity + 1);

        rememberExistingSaleIds();

        selectPlant(testPlantId);

        enterQuantity(testQuantity);

        submitSale();

        wait.until(
                ExpectedConditions.urlContains("/admin/sales")
        );

        waitForSalesToLoad();

        apiSales = M4SalesApiClient.getFirstPageSales();

        waitForApiRows(apiSales);
    }

    @Then("the sale should be saved successfully")
    public void verifySaleSaved() {

        assertTrue(
                driver.getCurrentUrl().contains("/admin/sales")
        );

        Map<String, Object> matchingSale =
                findNewSale(testQuantity);

        createdSaleId = number(
                matchingSale.get("id")
        );

        assertTrue(
                createdSaleId > 0,
                "Created sale ID is invalid."
        );
    }

    @Then("the plant stock should decrease by the sold quantity")
    public void verifyStockReduced() {

        int currentStock = M4SalesApiClient.getStock(
                testPlantId
        );

        assertEquals(
                originalStock - testQuantity,
                currentStock,
                "Plant stock was not reduced correctly."
        );

        // Delete the test sale to restore the original stock.
        M4SalesApiClient.deleteSale(
                createdSaleId
        );
    }

    // =========================================================
    // M4_UI_13 - QUANTITY ABOVE STOCK
    // =========================================================

    @When("I submit a sale quantity greater than available stock")
    public void submitQuantityAboveStock() {

        openSellPageInternal();

        chooseAvailablePlant(1);

        selectPlant(testPlantId);

        enterQuantity(
                originalStock + 1
        );

        submitSale();
    }

    @Then("the insufficient stock validation should be displayed")
    public void verifyInsufficientStockError() {

        String error = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("quantity-error")
                )
        ).getText();

        assertTrue(
                error.contains(
                        "Only " + originalStock + " items available"
                ),
                "Unexpected stock validation: " + error
        );
    }

    @Then("the plant stock should remain unchanged")
    public void verifyStockUnchanged() {

        assertEquals(
                originalStock,
                M4SalesApiClient.getStock(testPlantId),
                "Stock changed after an invalid sale."
        );
    }

    // =========================================================
    // M4_UI_14 - REQUIRED FIELDS
    // =========================================================

    @When("I submit the Sell Plant form without entering values")
    public void submitEmptySellForm() {

        openSellPageInternal();

        submitSale();
    }

    @Then("the plant and quantity required errors should be displayed")
    public void verifyRequiredErrors() {

        String plantError = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("plantId-error")
                )
        ).getText();

        String quantityError = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("quantity-error")
                )
        ).getText();

        assertEquals(
                "Plant is required",
                plantError
        );

        assertEquals(
                "Quantity is required",
                quantityError
        );
    }

    // =========================================================
    // M4_UI_15 - DELETE CONFIRMATION
    // =========================================================

    @When("I create a sale for the deletion test")
    public void createSaleForDeletion() {

        openSellPageInternal();

        // Keep at least one item in stock after selling one.
        chooseAvailablePlant(2);

        rememberExistingSaleIds();

        selectPlant(testPlantId);

        enterQuantity(1);

        submitSale();

        wait.until(
                ExpectedConditions.urlContains("/admin/sales")
        );

        waitForSalesToLoad();

        Map<String, Object> sale = findNewSale(1);

        deletedSaleId = number(
                sale.get("id")
        );

        assertTrue(
                deletedSaleId > 0,
                "Deletion test sale ID is invalid."
        );
    }

    private void openDeleteDialog() {

        goToSalesPage();

        WebElement row = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector(
                                "tr[data-id='" + deletedSaleId + "']"
                        )
                )
        );

        row.findElement(
                By.cssSelector(".btn-delete")
        ).click();

        wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("confirm-dialog")
                )
        );
    }

    @When("I cancel the sale deletion confirmation")
    public void cancelSaleDeletion() {

        openDeleteDialog();

        driver.findElement(
                By.cssSelector(
                        "[data-testid='confirm-cancel']"
                )
        ).click();

        wait.until(
                ExpectedConditions.invisibilityOfElementLocated(
                        By.id("confirm-dialog")
                )
        );
    }

    @Then("the sale should still exist")
    public void verifySaleStillExists() {

        boolean exists = M4SalesApiClient.getAllSales()
                .stream()
                .anyMatch(s ->
                        number(s.get("id")) == deletedSaleId
                );

        assertTrue(
                exists,
                "Sale was deleted even though deletion was cancelled."
        );
    }

    @When("I confirm the sale deletion")
    public void confirmSaleDeletion() {

        openDeleteDialog();

        driver.findElement(
                By.cssSelector(
                        "[data-testid='confirm-ok']"
                )
        ).click();

        wait.until(
                ExpectedConditions.invisibilityOfElementLocated(
                        By.id("confirm-dialog")
                )
        );

        waitForSalesToLoad();
    }

    @Then("the sale should be deleted and stock restored")
    public void verifySaleDeletedAndStockRestored() {

        boolean exists = M4SalesApiClient.getAllSales()
                .stream()
                .anyMatch(s ->
                        number(s.get("id")) == deletedSaleId
                );

        assertFalse(
                exists,
                "Sale still exists after confirmation."
        );

        assertEquals(
                originalStock,
                M4SalesApiClient.getStock(testPlantId),
                "Stock was not restored after deleting the sale."
        );
    }
}
