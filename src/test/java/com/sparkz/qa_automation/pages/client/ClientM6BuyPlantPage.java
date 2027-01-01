package com.sparkz.qa_automation.pages.client;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Page Object for Module 6 Client Buy Plant page (/client/plants/{id}/buy).
 */
public class ClientM6BuyPlantPage extends BasePage {

    private static final By LOADING = By.id("loading");
    private static final By BUY_CARD = By.cssSelector("[data-testid='buy-card']");
    private static final By PLANT_NAME = By.cssSelector("[data-testid='buy-plant-name']");
    private static final By OUT_OF_STOCK_MESSAGE = By.cssSelector("[data-testid='out-of-stock-message']");
    private static final By UNIT_PRICE = By.cssSelector("[data-testid='buy-unit-price']");
    private static final By AVAILABLE_STOCK = By.cssSelector("[data-testid='buy-available-stock']");
    private static final By QUANTITY_INPUT = By.cssSelector("[data-testid='buy-quantity']");
    private static final By QUANTITY_ERROR = By.cssSelector("[data-testid='buy-quantity-error']");
    private static final By TOTAL_PRICE = By.cssSelector("[data-testid='buy-total-price']");
    private static final By CONFIRM_PURCHASE = By.cssSelector("[data-testid='confirm-purchase']");

    public ClientM6BuyPlantPage(WebDriver driver) {
        super(driver);
    }

    public ClientM6BuyPlantPage open(long plantId) {
        openPath("/client/plants/" + plantId + "/buy");
        waitUntilLoaded();
        return this;
    }

    public void waitUntilLoaded() {
        wait.until(d -> {
            var loaders = d.findElements(LOADING);
            return (loaders.isEmpty() || !loaders.get(0).isDisplayed())
                    && isDisplayed(BUY_CARD);
        });
    }

    public String getPlantName() {
        return getText(PLANT_NAME);
    }

    public String getUnitPrice() {
        return getText(UNIT_PRICE);
    }

    public String getAvailableStock() {
        return getText(AVAILABLE_STOCK);
    }

    public String getQuantityValue() {
        return waitVisible(QUANTITY_INPUT).getAttribute("value");
    }

    public String getTotalPrice() {
        return getText(TOTAL_PRICE);
    }

    public void setQuantity(String quantity) {
        WebElement input = waitVisible(QUANTITY_INPUT);
        input.click();
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        input.sendKeys(Keys.chord(Keys.COMMAND, "a"));
        input.clear();
        input.sendKeys(quantity);
    }

    public void clickConfirmPurchase() {
        click(CONFIRM_PURCHASE);
    }

    public boolean isConfirmPurchaseEnabled() {
        return waitVisible(CONFIRM_PURCHASE).isEnabled();
    }

    public boolean isOutOfStockBannerDisplayed() {
        return isDisplayed(OUT_OF_STOCK_MESSAGE);
    }

    public String getOutOfStockBannerText() {
        return getText(OUT_OF_STOCK_MESSAGE);
    }

    public String getQuantityErrorText() {
        return waitVisible(QUANTITY_ERROR).getText().trim();
    }

    public String getQuantityErrorColor() {
        return waitVisible(QUANTITY_ERROR).getCssValue("color");
    }

    public String getBuyCardText() {
        return getText(BUY_CARD);
    }
}

