package com.sparkz.qa_automation.pages.client;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Shared Client App navigation header component.
 */
public class ClientHeaderComponent extends BasePage {

    private static final By LOGIN_LINK = By.xpath("//header//a[normalize-space()='Login'] | //nav//a[normalize-space()='Login']");
    private static final By REGISTER_LINK = By.xpath("//header//a[normalize-space()='Register'] | //nav//a[normalize-space()='Register']");
    private static final By MY_PURCHASES_LINK = By.xpath("//header//a[contains(normalize-space(),'My Purchases')] | //nav//a[contains(normalize-space(),'My Purchases')]");
    private static final By LOGOUT_LINK = By.xpath("//header//*[self::a or self::button][normalize-space()='Logout'] | //nav//*[self::a or self::button][normalize-space()='Logout']");

    public ClientHeaderComponent(WebDriver driver) {
        super(driver);
    }

    public boolean isLoginLinkDisplayed() {
        return isDisplayed(LOGIN_LINK);
    }

    public boolean isRegisterLinkDisplayed() {
        return isDisplayed(REGISTER_LINK);
    }

    public boolean isMyPurchasesLinkDisplayed() {
        return isDisplayed(MY_PURCHASES_LINK);
    }

    public boolean isLogoutDisplayed() {
        return isDisplayed(LOGOUT_LINK);
    }

    public boolean isUsernameDisplayed(String username) {
        By usernameLocator = By.xpath("//header//*[contains(normalize-space(),'" + username + "')] | //nav//*[contains(normalize-space(),'" + username + "')]");
        return isDisplayed(usernameLocator);
    }

    public void clickMyPurchases() {
        click(MY_PURCHASES_LINK);
    }
}
