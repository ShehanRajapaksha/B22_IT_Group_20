package com.sparkz.qa_automation.pages.admin;

import com.sparkz.qa_automation.config.TestConfig;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.util.List;

public final class M4AdminSalesPage {

    public static final String LOGIN_PATH = "/admin/login";
    public static final String SALES_PATH = "/admin/sales";
    public static final String SELL_PATH = "/admin/sales/new";

    private static final By USERNAME = By.id("username");
    private static final By PASSWORD = By.id("password");
    private static final By LOGIN_BUTTON = By.xpath("//button[normalize-space()='Login']");
    private static final By SALES_TABLE = By.id("sales-table");
    private static final By SALES_BODY = By.id("sales-body");
    public static final By SALE_ROWS = By.cssSelector("#sales-body tr[data-id]");
    private static final By CUSTOMER_TYPE = By.id("customerType");
    private static final By SEARCH_INPUT = By.id("search");
    private static final By SEARCH_BUTTON = By.cssSelector("[data-testid='sale-search-button']");
    private static final By PLANT_SELECT = By.id("plantId");
    private static final By QUANTITY_INPUT = By.id("quantity");
    private static final By SELL_FORM = By.id("sell-form");
    private static final By SELL_BUTTON = By.id("sell-button");

    private final WebDriver driver;
    private final WebDriverWait wait;

    public M4AdminSalesPage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    public void login(String username, String password) {
        openPath(LOGIN_PATH);
        wait.until(ExpectedConditions.visibilityOfElementLocated(USERNAME)).sendKeys(username);
        driver.findElement(PASSWORD).sendKeys(password);
        driver.findElement(LOGIN_BUTTON).click();
        wait.until(ExpectedConditions.not(
                ExpectedConditions.urlContains(LOGIN_PATH)
        ));
    }

    public void open() {
        openPath(SALES_PATH);
    }

    public void openSellForm() {
        openPath(SELL_PATH);
        wait.until(ExpectedConditions.visibilityOfElementLocated(SELL_FORM));
        wait.until(ExpectedConditions.visibilityOfElementLocated(PLANT_SELECT));
    }

    public void waitForSalesToLoad() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(SALES_TABLE));
        wait.until(d -> d.findElement(SALES_BODY).isDisplayed());
    }

    public List<WebElement> getSaleRows() {
        return driver.findElements(SALE_ROWS);
    }

    public void selectCustomerType(String customerType) {
        new Select(driver.findElement(CUSTOMER_TYPE)).selectByVisibleText(customerType);
    }

    public List<WebElement> getPlantOptions() {
        return new Select(driver.findElement(PLANT_SELECT)).getOptions();
    }

    public boolean isSellFormDisplayed() {
        return driver.findElement(SELL_FORM).isDisplayed();
    }

    public boolean isPlantSelectDisplayed() {
        return driver.findElement(PLANT_SELECT).isDisplayed();
    }

    public boolean isQuantityInputDisplayed() {
        return driver.findElement(QUANTITY_INPUT).isDisplayed();
    }

    public boolean isSellButtonDisplayed() {
        return driver.findElement(SELL_BUTTON).isDisplayed();
    }

    public void enterSearch(String searchText) {
        WebElement search = driver.findElement(SEARCH_INPUT);
        search.clear();
        search.sendKeys(searchText);
    }

    public void clickSearch() {
        driver.findElement(SEARCH_BUTTON).click();
    }

    public void selectPlant(int plantId) {
        new Select(driver.findElement(PLANT_SELECT)).selectByValue(String.valueOf(plantId));
    }

    public void enterQuantity(int quantity) {
        WebElement input = driver.findElement(QUANTITY_INPUT);
        input.clear();
        input.sendKeys(String.valueOf(quantity));
    }

    public void submitSale() {
        driver.findElement(SELL_BUTTON).click();
    }

    private void openPath(String path) {
        driver.get(TestConfig.getBaseUrl() + path);
    }
}
