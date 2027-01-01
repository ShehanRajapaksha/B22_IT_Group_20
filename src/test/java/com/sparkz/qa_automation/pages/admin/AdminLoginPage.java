package com.sparkz.qa_automation.pages.admin;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Page Object for Admin login page (/admin/login).
 * Locators use semantic fallbacks; verify against the live DOM if app markup differs.
 */
public class AdminLoginPage extends BasePage {

    public static final String PATH = "/admin/login";

    private static final By USERNAME_INPUT = By.cssSelector("input[name='username'], #username, input[type='text']");
    private static final By PASSWORD_INPUT = By.cssSelector("input[name='password'], #password, input[type='password']");
    private static final By LOGIN_BUTTON = By.cssSelector("button[type='submit'], input[type='submit']");

    public AdminLoginPage(WebDriver driver) {
        super(driver);
    }

    public AdminLoginPage open() {
        openPath(PATH);
        return this;
    }

    public boolean isAtLoginPage() {
        return getCurrentPath().startsWith(PATH)
                && isDisplayed(USERNAME_INPUT)
                && isDisplayed(PASSWORD_INPUT);
    }

    public void login(String username, String password) {
        type(USERNAME_INPUT, username);
        type(PASSWORD_INPUT, password);
        click(LOGIN_BUTTON);
    }
}
