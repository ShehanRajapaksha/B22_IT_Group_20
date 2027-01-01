package com.sparkz.qa_automation.pages.client;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Page Object for Module 6 Client Plant Catalog (/client/plants).
 */
public class ClientM6CatalogPage extends BasePage {

    public static final String PATH = "/client/plants";

    private static final By SEARCH_INPUT = By.cssSelector("[data-testid='catalog-search']");
    private static final By SEARCH_BUTTON = By.cssSelector("[data-testid='catalog-search-button']");
    private static final By RESET_BUTTON = By.cssSelector("[data-testid='catalog-reset-button']");
    private static final By CATEGORY_FILTER = By.cssSelector("[data-testid='catalog-category-filter']");
    private static final By PLANT_GRID = By.cssSelector("[data-testid='plant-grid']");
    private static final By PLANT_CARDS = By.cssSelector(".plant-card");
    private static final By EMPTY_STATE = By.cssSelector("[data-testid='catalog-empty']");
    private static final By NEXT_PAGE_BUTTON = By.cssSelector("#pagination button[aria-label='Next'], #pagination a[aria-label='Next']");

    public ClientM6CatalogPage(WebDriver driver) {
        super(driver);
    }

    public ClientM6CatalogPage open() {
        openPath(PATH);
        waitUntilLoaded();
        return this;
    }

    public void waitUntilLoaded() {
        wait.until(d -> {
            List<WebElement> cards = d.findElements(PLANT_CARDS);
            if (!cards.isEmpty()) {
                return true;
            }
            List<WebElement> empty = d.findElements(EMPTY_STATE);
            return !empty.isEmpty() && empty.get(0).isDisplayed();
        });
    }

    public void waitUntilCategoriesLoaded() {
        wait.until(d -> !d.findElements(By.cssSelector("[data-testid='catalog-category-filter'] optgroup")).isEmpty());
    }

    public List<CatalogCard> getVisibleCards() {
        waitUntilLoaded();
        List<WebElement> elements = driver.findElements(PLANT_CARDS);
        List<CatalogCard> cards = new ArrayList<>();
        for (WebElement card : elements) {
            cards.add(toCard(card));
        }
        return cards;
    }

    public CatalogCard findCardByPlantName(String plantName) {
        waitUntilLoaded();
        while (true) {
            for (WebElement card : driver.findElements(PLANT_CARDS)) {
                String name = card.findElement(By.cssSelector(".plant-name")).getText().trim();
                if (name.equalsIgnoreCase(plantName)) {
                    return toCard(card);
                }
            }
            List<WebElement> nextButtons = driver.findElements(NEXT_PAGE_BUTTON);
            if (nextButtons.isEmpty() || !nextButtons.get(0).isEnabled()) {
                break;
            }
            WebElement firstChild = getFirstGridChild();
            nextButtons.get(0).click();
            waitForGridReload(firstChild);
        }
        throw new IllegalStateException("Plant card not found in catalog: " + plantName);
    }

    public void clickBuyOnPlant(String plantName) {
        waitUntilLoaded();
        while (true) {
            for (WebElement card : driver.findElements(PLANT_CARDS)) {
                String name = card.findElement(By.cssSelector(".plant-name")).getText().trim();
                if (name.equalsIgnoreCase(plantName)) {
                    WebElement buyButton = card.findElement(By.cssSelector(".btn-buy"));
                    scrollIntoView(buyButton);
                    buyButton.click();
                    return;
                }
            }
            List<WebElement> nextButtons = driver.findElements(NEXT_PAGE_BUTTON);
            if (nextButtons.isEmpty() || !nextButtons.get(0).isEnabled()) {
                break;
            }
            WebElement firstChild = getFirstGridChild();
            nextButtons.get(0).click();
            waitForGridReload(firstChild);
        }
        throw new IllegalStateException("Buy button not found for plant: " + plantName);
    }

    public void searchByName(String query) {
        WebElement previousChild = getFirstGridChild();
        type(SEARCH_INPUT, query);
        click(SEARCH_BUTTON);
        waitForGridReload(previousChild);
    }

    public void clearAndSearch(String query) {
        WebElement previousChild = getFirstGridChild();
        WebElement input = waitVisible(SEARCH_INPUT);
        input.clear();
        input.sendKeys(query);
        click(SEARCH_BUTTON);
        waitForGridReload(previousChild);
    }

    public void resetFilters() {
        WebElement previousChild = getFirstGridChild();
        click(RESET_BUTTON);
        waitForGridReload(previousChild);
    }

    public Map<String, List<String>> getCategoryFilterGroups() {
        waitUntilCategoriesLoaded();
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (WebElement group : driver.findElements(By.cssSelector("[data-testid='catalog-category-filter'] optgroup"))) {
            String label = group.getAttribute("label");
            List<String> options = new ArrayList<>();
            for (WebElement opt : group.findElements(By.tagName("option"))) {
                options.add(opt.getText().trim());
            }
            groups.put(label, options);
        }
        return groups;
    }

    public void selectCategoryById(long categoryId) {
        waitUntilCategoriesLoaded();
        WebElement previousChild = getFirstGridChild();
        Select select = new Select(waitVisible(CATEGORY_FILTER));
        select.selectByValue(String.valueOf(categoryId));
        waitForGridReload(previousChild);
    }

    public boolean isEmptyStateDisplayed() {
        return isDisplayed(EMPTY_STATE);
    }

    private WebElement getFirstGridChild() {
        List<WebElement> children = driver.findElements(By.cssSelector("[data-testid='plant-grid'] > *"));
        return children.isEmpty() ? null : children.get(0);
    }

    private void waitForGridReload(WebElement previousChild) {
        if (previousChild != null) {
            wait.until(ExpectedConditions.stalenessOf(previousChild));
        }
        waitUntilLoaded();
    }

    private CatalogCard toCard(WebElement card) {
        String name = card.findElement(By.cssSelector(".plant-name")).getText().trim();
        String category = card.findElement(By.cssSelector(".plant-category")).getText().trim();
        String price = card.findElement(By.cssSelector(".plant-price")).getText().trim();
        WebElement badge = card.findElement(By.cssSelector(".stock-badge"));
        String badgeText = badge.getText().trim();
        String badgeClasses = badge.getAttribute("class");
        String badgeBgColor = badge.getCssValue("background-color");
        WebElement buyBtn = card.findElement(By.cssSelector(".btn-buy"));
        boolean buyEnabled = buyBtn.isEnabled();
        String cardText = card.getText();
        return new CatalogCard(name, category, price, badgeText, badgeClasses, badgeBgColor, buyEnabled, cardText);
    }

    public record CatalogCard(
            String name,
            String category,
            String price,
            String badgeText,
            String badgeClasses,
            String badgeBgColor,
            boolean buyEnabled,
            String fullText
    ) {
        public boolean isRedBadge() {
            return badgeClasses != null && badgeClasses.contains("text-bg-danger");
        }

        public boolean isOrangeBadge() {
            return badgeClasses != null && badgeClasses.contains("badge-orange");
        }

        public boolean isGreenBadge() {
            return badgeClasses != null && badgeClasses.contains("text-bg-success");
        }
    }
}

