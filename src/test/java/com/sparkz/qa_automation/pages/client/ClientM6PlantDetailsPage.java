package com.sparkz.qa_automation.pages.client;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Page Object for Module 6 Client Plant Details page (/client/plants/{id}).
 */
public class ClientM6PlantDetailsPage extends BasePage {

    private static final By LOADING = By.id("loading");
    private static final By DETAILS_CARD = By.cssSelector("[data-testid='plant-details']");
    private static final By PLANT_NAME = By.cssSelector("[data-testid='plant-name']");
    private static final By PLANT_CATEGORY = By.cssSelector("[data-testid='plant-category']");
    private static final By PLANT_PRICE = By.cssSelector("[data-testid='plant-price']");
    private static final By STOCK_BADGE = By.cssSelector("[data-testid='stock-badge']");
    private static final By BUY_BUTTON = By.cssSelector("[data-testid='buy-button']");
    private static final By BACK_TO_CATALOG = By.cssSelector("[data-testid='back-to-catalog']");
    private static final By NOT_FOUND_CARD = By.cssSelector("[data-testid='plant-not-found']");
    private static final By NOT_FOUND_MESSAGE = By.cssSelector("[data-testid='not-found-message']");

    public ClientM6PlantDetailsPage(WebDriver driver) {
        super(driver);
    }

    public ClientM6PlantDetailsPage open(long plantId) {
        openPath("/client/plants/" + plantId);
        waitUntilResolved();
        return this;
    }

    public void waitUntilResolved() {
        wait.until(d -> {
            var loaders = d.findElements(LOADING);
            return loaders.isEmpty() || !loaders.get(0).isDisplayed();
        });
    }

    public boolean isDetailsDisplayed() {
        return isDisplayed(DETAILS_CARD);
    }

    public boolean isNotFoundDisplayed() {
        return isDisplayed(NOT_FOUND_CARD);
    }

    public String getNotFoundMessage() {
        return getText(NOT_FOUND_MESSAGE);
    }

    public String getPlantName() {
        return getText(PLANT_NAME);
    }

    public String getCategoryPath() {
        return getText(PLANT_CATEGORY);
    }

    public String getPrice() {
        return getText(PLANT_PRICE);
    }

    public String getStockBadgeText() {
        return getText(STOCK_BADGE);
    }

    public boolean isStockBadgeGreen() {
        WebElement badge = waitVisible(STOCK_BADGE);
        String classes = badge.getAttribute("class");
        return classes != null && classes.contains("text-bg-success");
    }

    public boolean isBuyButtonDisplayed() {
        return isDisplayed(BUY_BUTTON);
    }

    public boolean isBuyButtonEnabled() {
        return waitVisible(BUY_BUTTON).isEnabled();
    }

    public boolean isPriceDisplayed() {
        return isDisplayed(PLANT_PRICE);
    }

    public boolean isStockBadgeDisplayed() {
        return isDisplayed(STOCK_BADGE);
    }

    public String getDetailsCardText() {
        return getText(DETAILS_CARD);
    }

    public void clickBackToCatalog() {
        click(BACK_TO_CATALOG);
    }
}

