package com.sparkz.qa_automation.pages.client;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Page Object for Client login page (/client/login).
 */
public class ClientLoginPage extends BasePage {

    public static final String PATH = "/client/login";

    private static final By USERNAME_INPUT = By.cssSelector("input[name='username'], #username, input[type='text']");
    private static final By PASSWORD_INPUT = By.cssSelector("input[name='password'], #password, input[type='password']");
    private static final By LOGIN_BUTTON = By.cssSelector("button[type='submit'], input[type='submit']");
    private static final By ALERT_MESSAGE = By.cssSelector(".alert, .error-message, [role='alert'], .flash-message");

    private final ClientHeaderComponent header;

    public ClientLoginPage(WebDriver driver) {
        super(driver);
        this.header = new ClientHeaderComponent(driver);
    }

    public ClientLoginPage open() {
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

    public String getAlertOrBodyText() {
        if (isDisplayed(ALERT_MESSAGE)) {
            return getText(ALERT_MESSAGE);
        }
        return getBodyText();
    }

    public ClientHeaderComponent header() {
        return header;
    }
}
