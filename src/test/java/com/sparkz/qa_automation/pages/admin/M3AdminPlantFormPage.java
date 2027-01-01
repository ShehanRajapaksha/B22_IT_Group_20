package com.sparkz.qa_automation.pages.admin;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.List;

/**
 * Dedicated Page Object for Admin Add/Edit Plant pages (/admin/plants/add and /admin/plants/edit/{id}).
 */
public class M3AdminPlantFormPage extends BasePage {

    public static final String ADD_PATH = "/admin/plants/add";
    public static final String EDIT_PATH_PREFIX = "/admin/plants/edit/";

    private static final By FORM_CARD = By.id("form-card");
    private static final By NAME_INPUT = By.cssSelector("[data-testid='plant-name']");
    private static final By CATEGORY_SELECT = By.cssSelector("[data-testid='plant-category']");
    private static final By PRICE_INPUT = By.cssSelector("[data-testid='plant-price']");
    private static final By QUANTITY_INPUT = By.cssSelector("[data-testid='plant-quantity']");
    private static final By SAVE_BUTTON = By.cssSelector("[data-testid='plant-save']");
    private static final By CANCEL_LINK = By.cssSelector("[data-testid='plant-cancel']");

    private static final By NAME_ERROR = By.cssSelector("[data-testid='plant-name-error']");
    private static final By CATEGORY_ERROR = By.cssSelector("[data-testid='plant-category-error']");
    private static final By PRICE_ERROR = By.cssSelector("[data-testid='plant-price-error']");
    private static final By QUANTITY_ERROR = By.cssSelector("[data-testid='plant-quantity-error']");
    private static final By PAGE_ALERT_TEXT = By.cssSelector("#page-alert .alert .alert-text");

    public M3AdminPlantFormPage(WebDriver driver) {
        super(driver);
    }

    public M3AdminPlantFormPage openAdd() {
        openPath(ADD_PATH);
        waitUntilReady();
        return this;
    }

    public M3AdminPlantFormPage openEdit(long plantId) {
        openPath(EDIT_PATH_PREFIX + plantId);
        waitUntilReady();
        return this;
    }

    public void waitUntilReady() {
        wait.until(d -> {
            List<WebElement> cards = d.findElements(FORM_CARD);
            return !cards.isEmpty() && !String.valueOf(cards.get(0).getAttribute("class")).contains("d-none");
        });
        waitVisible(NAME_INPUT);
    }

    public void setName(String name) {
        WebElement input = waitVisible(NAME_INPUT);
        input.clear();
        if (name != null && !name.isEmpty()) {
            input.sendKeys(name);
        }
    }

    public void setPrice(String price) {
        WebElement input = waitVisible(PRICE_INPUT);
        input.clear();
        if (price != null && !price.isEmpty()) {
            input.sendKeys(price);
        }
    }

    public void setQuantity(String quantity) {
        WebElement input = waitVisible(QUANTITY_INPUT);
        input.clear();
        if (quantity != null && !quantity.isEmpty()) {
            input.sendKeys(quantity);
        }
    }

    public void selectCategoryByValue(long categoryId) {
        new Select(waitVisible(CATEGORY_SELECT)).selectByValue(String.valueOf(categoryId));
    }

    public void selectCategoryByText(String categoryName) {
        new Select(waitVisible(CATEGORY_SELECT)).selectByVisibleText(categoryName);
    }

    public List<String> getSelectableCategoryNames() {
        Select select = new Select(waitVisible(CATEGORY_SELECT));
        return select.getOptions().stream()
                .filter(opt -> {
                    String value = opt.getAttribute("value");
                    return value != null && !value.isBlank();
                })
                .map(opt -> opt.getText().trim())
                .toList();
    }

    public List<Long> getSelectableCategoryIds() {
        Select select = new Select(waitVisible(CATEGORY_SELECT));
        return select.getOptions().stream()
                .map(opt -> opt.getAttribute("value"))
                .filter(val -> val != null && !val.isBlank())
                .map(Long::parseLong)
                .toList();
    }

    public String getNameValue() {
        return waitVisible(NAME_INPUT).getDomProperty("value");
    }

    public String getPriceValue() {
        return waitVisible(PRICE_INPUT).getDomProperty("value");
    }

    public String getQuantityValue() {
        return waitVisible(QUANTITY_INPUT).getDomProperty("value");
    }

    public String getSelectedCategoryValue() {
        return new Select(waitVisible(CATEGORY_SELECT)).getFirstSelectedOption().getAttribute("value");
    }

    public void clickSave() {
        click(SAVE_BUTTON);
    }

    public void waitForPathExactly(String expectedPath) {
        wait.until(d -> expectedPath.equals(getCurrentPath()));
    }

    public void waitForSaveOutcome(String listPath) {
        wait.ignoring(org.openqa.selenium.StaleElementReferenceException.class).until(d ->
                listPath.equals(getCurrentPath())
                        || isFieldErrorDisplayed("price")
                        || isFieldErrorDisplayed("name")
                        || isFieldErrorDisplayed("quantity")
                        || isFieldErrorDisplayed("category")
                        || isDisplayed(PAGE_ALERT_TEXT));
    }

    public void clickCancel() {
        click(CANCEL_LINK);
    }

    public String getFieldError(String field) {
        By locator = switch (field.toLowerCase()) {
            case "name" -> NAME_ERROR;
            case "category", "categoryid" -> CATEGORY_ERROR;
            case "price" -> PRICE_ERROR;
            case "quantity" -> QUANTITY_ERROR;
            default -> throw new IllegalArgumentException("Unknown plant form field: " + field);
        };
        return waitVisible(locator).getText().trim();
    }

    public boolean isFieldErrorDisplayed(String field) {
        By locator = switch (field.toLowerCase()) {
            case "name" -> NAME_ERROR;
            case "category", "categoryid" -> CATEGORY_ERROR;
            case "price" -> PRICE_ERROR;
            case "quantity" -> QUANTITY_ERROR;
            default -> throw new IllegalArgumentException("Unknown plant form field: " + field);
        };
        return isDisplayed(locator) && !driver.findElement(locator).getText().trim().isEmpty();
    }

    public String getPageAlertText() {
        return waitVisible(PAGE_ALERT_TEXT).getText().trim();
    }

    public void fillForm(String name, String categoryText, String price, String quantity) {
        setName(name);
        if (categoryText != null && !categoryText.isBlank()) {
            selectCategoryByText(categoryText);
        }
        setPrice(price);
        setQuantity(quantity);
    }

    public void fillFormWithCategoryId(String name, Long categoryId, String price, String quantity) {
        setName(name);
        if (categoryId != null) {
            selectCategoryByValue(categoryId);
        }
        setPrice(price);
        setQuantity(quantity);
    }
}
