package com.sparkz.qa_automation.pages.admin;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.List;

/**
 * Dedicated Page Object for Member 3 tests on Admin Plants list (/admin/plants).
 * Uses verified selectors from plants.js and ui.js without modifying M1's AdminPlantsPage.
 */
public class M3AdminPlantsPage extends BasePage {

    public static final String PATH = "/admin/plants";

    private static final By PAGE_TITLE = By.cssSelector("[data-testid='page-title']");
    private static final By ADD_PLANT_BUTTON = By.cssSelector("[data-testid='add-plant']");
    private static final By PAGE_ALERT = By.cssSelector("#page-alert .alert");
    private static final By PAGE_ALERT_TEXT = By.cssSelector("#page-alert .alert .alert-text");

    private static final By TABLE = By.cssSelector("[data-testid='plants-table']");
    private static final By TABLE_HEADERS = By.cssSelector("#plants-table thead th");
    private static final By TABLE_BODY_ROWS = By.cssSelector("#plants-body tr");
    private static final By DATA_ROWS = By.cssSelector("#plants-body tr[data-id]");
    private static final By EMPTY_ROW = By.cssSelector("[data-testid='plants-empty']");

    private static final By SEARCH_INPUT = By.cssSelector("[data-testid='plant-search']");
    private static final By CATEGORY_FILTER = By.cssSelector("[data-testid='plant-category-filter']");
    private static final By SEARCH_BUTTON = By.cssSelector("[data-testid='plant-search-button']");
    private static final By RESET_BUTTON = By.cssSelector("[data-testid='plant-reset-button']");

    private static final By LIST_SUMMARY = By.cssSelector("[data-testid='list-summary']");
    private static final By PAGINATION = By.cssSelector("[data-testid='pagination']");
    private static final By PAGINATION_BUTTONS = By.cssSelector("#pagination button");

    private static final By CONFIRM_DIALOG = By.cssSelector("[data-testid='confirm-dialog']");
    private static final By CONFIRM_OK = By.cssSelector("[data-testid='confirm-ok']");
    private static final By CONFIRM_CANCEL = By.cssSelector("[data-testid='confirm-cancel']");

    private static final By LOW_BADGE = By.cssSelector(".badge-low");
    private static final By EDIT_BUTTON = By.cssSelector(".btn-edit");
    private static final By DELETE_BUTTON = By.cssSelector(".btn-delete");

    public M3AdminPlantsPage(WebDriver driver) {
        super(driver);
    }

    public M3AdminPlantsPage open() {
        openPath(PATH);
        waitUntilLoaded();
        return this;
    }

    public void waitUntilLoaded() {
        waitVisible(TABLE);
        wait.until(d -> {
            List<WebElement> summaries = d.findElements(LIST_SUMMARY);
            boolean summaryReady = !summaries.isEmpty() && !summaries.get(0).getText().trim().isEmpty();
            boolean emptyReady = !d.findElements(EMPTY_ROW).isEmpty();
            boolean rowsReady = !d.findElements(DATA_ROWS).isEmpty();
            return (summaryReady && (rowsReady || emptyReady)) || emptyReady;
        });
    }

    public String getPageTitle() {
        return getText(PAGE_TITLE);
    }

    public List<String> getColumnHeaders() {
        waitUntilLoaded();
        return driver.findElements(TABLE_HEADERS).stream()
                .map(el -> el.getText().replaceAll("[\\u2190-\\u21FF\\s]+", " ").trim())
                .toList();
    }

    public boolean isAddPlantButtonDisplayed() {
        return isDisplayed(ADD_PLANT_BUTTON);
    }

    public void clickAddPlant() {
        click(ADD_PLANT_BUTTON);
        waitForUrlContains(M3AdminPlantFormPage.ADD_PATH);
    }

    public boolean isPaginationDisplayed() {
        return !driver.findElements(PAGINATION_BUTTONS).isEmpty() && isDisplayed(PAGINATION);
    }

    public String getSummaryText() {
        return waitVisible(LIST_SUMMARY).getText().trim();
    }

    public int getDataRowCount() {
        waitUntilLoaded();
        return driver.findElements(DATA_ROWS).size();
    }

    public List<PlantRow> getVisibleRows() {
        waitUntilLoaded();
        return wait.ignoring(StaleElementReferenceException.class).until(d ->
                d.findElements(DATA_ROWS).stream().map(this::readRow).toList());
    }

    public boolean allVisibleRowsHaveEditAndDelete() {
        waitUntilLoaded();
        List<WebElement> rows = driver.findElements(DATA_ROWS);
        if (rows.isEmpty()) {
            return false;
        }
        return rows.stream().allMatch(row ->
                !row.findElements(EDIT_BUTTON).isEmpty() && !row.findElements(DELETE_BUTTON).isEmpty());
    }

    public void searchByName(String term) {
        waitUntilLoaded();
        List<WebElement> previous = driver.findElements(TABLE_BODY_ROWS);
        WebElement input = waitVisible(SEARCH_INPUT);
        input.clear();
        if (term != null && !term.isEmpty()) {
            input.sendKeys(term);
        }
        click(SEARCH_BUTTON);
        waitForTableReload(previous);
    }

    public void resetFilters() {
        waitUntilLoaded();
        List<WebElement> previous = driver.findElements(TABLE_BODY_ROWS);
        click(RESET_BUTTON);
        waitForTableReload(previous);
    }

    public void waitForCategoriesLoaded() {
        wait.until(d -> {
            List<WebElement> selects = d.findElements(CATEGORY_FILTER);
            if (selects.isEmpty()) {
                return false;
            }
            return new Select(selects.get(0)).getOptions().size() > 1;
        });
    }

    public void selectCategoryFilterByValue(long categoryId) {
        waitForCategoriesLoaded();
        List<WebElement> previous = driver.findElements(TABLE_BODY_ROWS);
        Select select = new Select(waitVisible(CATEGORY_FILTER));
        select.selectByValue(String.valueOf(categoryId));
        waitForTableReload(previous);
    }

    public void selectCategoryFilterByText(String optionText) {
        waitForCategoriesLoaded();
        List<WebElement> previous = driver.findElements(TABLE_BODY_ROWS);
        Select select = new Select(waitVisible(CATEGORY_FILTER));
        select.selectByVisibleText(optionText);
        waitForTableReload(previous);
    }

    public String getEmptyMessage() {
        return waitVisible(EMPTY_ROW).getText().trim();
    }

    public PlantRow findRowByExactName(String plantName) {
        searchByName(plantName);
        return getVisibleRows().stream()
                .filter(row -> row.name().equalsIgnoreCase(plantName))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Plant not found in table after search: " + plantName));
    }

    public boolean isPlantListed(String plantName) {
        searchByName(plantName);
        return getVisibleRows().stream().anyMatch(row -> row.name().equalsIgnoreCase(plantName));
    }

    public void clickEditForPlant(String plantName) {
        searchByName(plantName);
        WebElement row = waitVisible(rowByExactName(plantName));
        WebElement editBtn = row.findElement(EDIT_BUTTON);
        scrollIntoView(editBtn);
        editBtn.click();
        waitForUrlContains("/admin/plants/edit/");
    }

    public void clickDeleteForPlant(String plantName) {
        searchByName(plantName);
        WebElement row = waitVisible(rowByExactName(plantName));
        WebElement deleteBtn = row.findElement(DELETE_BUTTON);
        scrollIntoView(deleteBtn);
        deleteBtn.click();
        waitVisible(CONFIRM_DIALOG);
    }

    public void cancelDelete() {
        waitClickable(CONFIRM_CANCEL).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(CONFIRM_DIALOG));
    }

    public void confirmDelete() {
        List<WebElement> previous = driver.findElements(TABLE_BODY_ROWS);
        waitClickable(CONFIRM_OK).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(CONFIRM_DIALOG));
        waitForAlertVisible();
        waitForTableReload(previous);
    }

    public String waitForAlertVisible() {
        waitVisible(PAGE_ALERT);
        return waitVisible(PAGE_ALERT_TEXT).getText().trim();
    }

    public String getAlertType() {
        WebElement alert = waitVisible(PAGE_ALERT);
        String type = alert.getAttribute("data-type");
        return type != null ? type.trim() : "";
    }

    public String getAlertText() {
        return waitVisible(PAGE_ALERT_TEXT).getText().trim();
    }

    private void waitForTableReload(List<WebElement> previousRows) {
        if (!previousRows.isEmpty()) {
            WebElement firstPrev = previousRows.get(0);
            try {
                wait.until(ExpectedConditions.stalenessOf(firstPrev));
            } catch (Exception ignored) {
                // If table refreshed instantaneously, fall through to waitUntilLoaded().
            }
        }
        waitUntilLoaded();
    }

    private By rowByExactName(String plantName) {
        return By.xpath("//tbody[@id='plants-body']//tr[@data-id][.//td[contains(@class,'plant-name') and normalize-space()='"
                + plantName + "']]");
    }

    private PlantRow readRow(WebElement row) {
        long id = Long.parseLong(row.getAttribute("data-id"));
        String name = row.findElement(By.cssSelector(".plant-name")).getText().trim();
        String subCategory = row.findElement(By.cssSelector(".category-sub")).getText().trim();
        List<WebElement> parentEls = row.findElements(By.cssSelector(".category-main"));
        String parentCategory = parentEls.isEmpty() ? "" : parentEls.get(0).getText().trim();
        String price = row.findElement(By.cssSelector(".plant-price")).getText().trim();
        String quantityText = row.findElement(By.cssSelector(".quantity-value")).getText().trim();
        int quantity = Integer.parseInt(quantityText.replace(",", ""));
        boolean hasLowBadge = !row.findElements(LOW_BADGE).isEmpty();
        return new PlantRow(id, name, subCategory, parentCategory, price, quantity, hasLowBadge);
    }

    public record PlantRow(
            long id,
            String name,
            String subCategory,
            String parentCategory,
            String price,
            int quantity,
            boolean hasLowBadge) {
    }
}
