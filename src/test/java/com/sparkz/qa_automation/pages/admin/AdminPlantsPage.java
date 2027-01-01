package com.sparkz.qa_automation.pages.admin;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Page Object for Admin Plants list (/admin/plants).
 */
public class AdminPlantsPage extends BasePage {

    public static final String PATH = "/admin/plants";

    private static final By SUMMARY_TEXT = By.cssSelector("#list-summary, [data-testid='list-summary'], .pagination-info, .total-count, [data-testid='total-plants']");
    private static final By TABLE_ROWS = By.cssSelector("table tbody tr");
    private static final By DATA_ROWS = By.cssSelector("table tbody tr[data-id]");
    private static final By SEARCH_INPUT = By.cssSelector("#search, [data-testid='plant-search']");
    private static final By SEARCH_BUTTON = By.cssSelector("#filter-form button[type='submit'], [data-testid='plant-search-button']");
    private static final By NEXT_BUTTON = By.cssSelector("#pagination button[aria-label='Next page']");
    private static final By LOW_BADGE = By.cssSelector(".badge-low");

    public AdminPlantsPage(WebDriver driver) {
        super(driver);
    }

    public AdminPlantsPage open() {
        openPath(PATH);
        return this;
    }

    public int getTotalPlantsCount() {
        return resolveListTotal(SUMMARY_TEXT, TABLE_ROWS);
    }

    public Set<Long> collectAllPlantIdsAcrossPages() {
        waitForSummaryLoaded();
        Set<Long> uniqueIds = new LinkedHashSet<>();

        while (true) {
            List<WebElement> rows = driver.findElements(DATA_ROWS);
            String firstIdBefore = rows.isEmpty() ? "" : String.valueOf(rows.get(0).getAttribute("data-id"));
            for (WebElement row : rows) {
                String idAttr = row.getAttribute("data-id");
                if (idAttr != null && !idAttr.isBlank()) {
                    uniqueIds.add(Long.parseLong(idAttr.trim()));
                }
            }

            List<WebElement> nextButtons = driver.findElements(NEXT_BUTTON);
            if (nextButtons.isEmpty() || !nextButtons.get(0).isEnabled()) {
                break;
            }
            WebElement next = nextButtons.get(0);
            scrollIntoView(next);
            next.click();

            // Wait for the table page transition to finish rendering new rows.
            String prevFirst = firstIdBefore;
            wait.until(d -> {
                try {
                    List<WebElement> current = d.findElements(DATA_ROWS);
                    if (current.isEmpty()) {
                        return false;
                    }
                    String currentFirst = String.valueOf(current.get(0).getAttribute("data-id"));
                    return !currentFirst.equals(prevFirst);
                } catch (StaleElementReferenceException ignored) {
                    return false;
                }
            });
        }
        return uniqueIds;
    }

    public boolean hasLowStockBadgeForPlant(String plantName) {
        waitForSummaryLoaded();
        type(SEARCH_INPUT, plantName);
        click(SEARCH_BUTTON);

        By targetRow = By.xpath("//table//tbody//tr[.//td[contains(@class,'plant-name') and normalize-space()='" + plantName + "']]");
        WebElement row = waitVisible(targetRow);
        return !row.findElements(LOW_BADGE).isEmpty();
    }

    private void waitForSummaryLoaded() {
        wait.until(d -> {
            for (WebElement el : d.findElements(SUMMARY_TEXT)) {
                if (el.isDisplayed() && !el.getText().trim().isEmpty()) {
                    return true;
                }
            }
            return false;
        });
    }
}
