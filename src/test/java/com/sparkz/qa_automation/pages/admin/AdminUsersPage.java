package com.sparkz.qa_automation.pages.admin;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.Alert;
import org.openqa.selenium.By;
import org.openqa.selenium.NoAlertPresentException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * Page Object for Admin User Management (/admin/users).
 */
public class AdminUsersPage extends BasePage {

    public static final String PATH = "/admin/users";

    private static final By USER_TABLE = By.cssSelector("table tbody");
    private static final By TABLE_ROWS = By.cssSelector("table tbody tr");
    private static final By SUMMARY_TEXT = By.cssSelector("#list-summary, [data-testid='list-summary'], .pagination-info, .total-count, [data-testid='total-users']");
    private static final By SEARCH_INPUT = By.cssSelector("[data-testid='user-search'], #search");
    private static final By SEARCH_BUTTON = By.cssSelector("[data-testid='user-search-button'], #filter-form button[type='submit']");
    private static final By CONFIRM_OK_BUTTON = By.cssSelector("[data-testid='confirm-ok']");
    private static final By PAGE_ALERT = By.cssSelector("[data-testid='page-alert'], #page-alert");

    public AdminUsersPage(WebDriver driver) {
        super(driver);
    }

    public AdminUsersPage open() {
        openPath(PATH);
        return this;
    }

    public boolean isUserListDisplayed() {
        return isDisplayed(USER_TABLE);
    }

    public int getTotalUsersCount() {
        return resolveListTotal(SUMMARY_TEXT, TABLE_ROWS);
    }

    public void deactivateUserByUsername(String username) {
        clickRowAction(username, "Deactivate", true);
    }

    public void activateUserByUsername(String username) {
        clickRowAction(username, "Activate", false);
    }

    private void searchUser(String username) {
        // Wait for the initial users table fetch to complete before filtering.
        waitVisible(SEARCH_INPUT);
        type(SEARCH_INPUT, username);
        click(SEARCH_BUTTON);
    }

    private void clickRowAction(String username, String buttonText, boolean expectConfirmationModal) {
        searchUser(username);
        By rowButton = By.xpath("//table//tbody//tr[.//*[normalize-space()='" + username + "']]"
                + "//button[contains(normalize-space(),'" + buttonText + "')]");
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                WebElement button = wait.until(ExpectedConditions.elementToBeClickable(rowButton));
                scrollIntoView(button);
                button.click();
                break;
            } catch (StaleElementReferenceException exception) {
                if (attempt == 1) {
                    throw exception;
                }
            }
        }

        if (expectConfirmationModal) {
            if (isDisplayed(CONFIRM_OK_BUTTON) || waitForConfirmOrAlert()) {
                WebElement okButton = waitClickable(CONFIRM_OK_BUTTON);
                okButton.click();
            }
            // Wait until the deactivation API call completes and updates the UI.
            wait.until(d -> {
                for (WebElement alert : d.findElements(PAGE_ALERT)) {
                    if (alert.isDisplayed() && alert.getText().toLowerCase().contains("deactivated")) {
                        return true;
                    }
                }
                return false;
            });
        } else {
            acceptAlertIfPresent();
        }
    }

    private boolean waitForConfirmOrAlert() {
        try {
            wait.until(d -> isDisplayed(CONFIRM_OK_BUTTON) || hasNativeAlert());
        } catch (Exception ignored) {
            return false;
        }
        if (hasNativeAlert()) {
            acceptAlertIfPresent();
            return false;
        }
        return isDisplayed(CONFIRM_OK_BUTTON);
    }

    private boolean hasNativeAlert() {
        try {
            driver.switchTo().alert();
            return true;
        } catch (NoAlertPresentException ignored) {
            return false;
        }
    }

    private void acceptAlertIfPresent() {
        try {
            Alert alert = driver.switchTo().alert();
            alert.accept();
        } catch (NoAlertPresentException ignored) {
        }
    }
}
