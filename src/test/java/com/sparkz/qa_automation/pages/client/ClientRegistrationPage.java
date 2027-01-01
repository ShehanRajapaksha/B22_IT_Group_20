package com.sparkz.qa_automation.pages.client;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * Page Object for Client registration (/client/register).
 */
public class ClientRegistrationPage extends BasePage {

    public static final String PATH = "/client/register";

    private static final By FULL_NAME_INPUT = By.cssSelector("input[name='fullName'], #fullName");
    private static final By EMAIL_INPUT = By.cssSelector("input[name='email'], #email");
    private static final By USERNAME_INPUT = By.cssSelector("input[name='username'], #username");
    private static final By PASSWORD_INPUT = By.cssSelector("input[name='password'], #password");
    private static final By CONFIRM_PASSWORD_INPUT =
            By.cssSelector("input[name='confirmPassword'], #confirmPassword");
    private static final By REGISTER_BUTTON = By.xpath(
            "//button[@type='submit' and normalize-space()='Register']"
                    + " | //input[@type='submit' and @value='Register']");

    public ClientRegistrationPage(WebDriver driver) {
        super(driver);
    }

    public ClientRegistrationPage open() {
        openPath(PATH);
        waitVisible(FULL_NAME_INPUT);
        return this;
    }

    public boolean isRegistrationFormDisplayed() {
        return isDisplayed(FULL_NAME_INPUT)
                && isDisplayed(EMAIL_INPUT)
                && isDisplayed(USERNAME_INPUT)
                && isDisplayed(PASSWORD_INPUT)
                && isDisplayed(CONFIRM_PASSWORD_INPUT);
    }

    public void enterDetails(String fullName, String email, String username, String password,
                             String confirmPassword) {
        type(FULL_NAME_INPUT, fullName);
        type(EMAIL_INPUT, email);
        type(USERNAME_INPUT, username);
        type(PASSWORD_INPUT, password);
        type(CONFIRM_PASSWORD_INPUT, confirmPassword);
    }

    public void submit() {
        click(REGISTER_BUTTON);
    }

    public String getPageText() {
        return getBodyText();
    }

    public String waitForText(String expectedText) {
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("body"), expectedText));
        return getBodyText();
    }

    public String getFieldValue(String fieldName) {
        By locator = switch (fieldName) {
            case "fullName" -> FULL_NAME_INPUT;
            case "email" -> EMAIL_INPUT;
            case "username" -> USERNAME_INPUT;
            case "password" -> PASSWORD_INPUT;
            case "confirmPassword" -> CONFIRM_PASSWORD_INPUT;
            default -> throw new IllegalArgumentException("Unknown registration field: " + fieldName);
        };
        return waitVisible(locator).getAttribute("value");
    }
}
