package com.sparkz.qa_automation.pages.client;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Page Object for Client My Purchases page (/client/purchases).
 */
public class ClientPurchasesPage extends BasePage {

    public static final String PATH = "/client/purchases";

    private static final By PURCHASES_TABLE = By.cssSelector("table tbody");
    private static final By PURCHASES_HEADING = By.xpath("//h1[contains(normalize-space(),'My Purchases')] | //h2[contains(normalize-space(),'My Purchases')]");

    private final ClientHeaderComponent header;

    public ClientPurchasesPage(WebDriver driver) {
        super(driver);
        this.header = new ClientHeaderComponent(driver);
    }

    public ClientPurchasesPage open() {
        openPath(PATH);
        return this;
    }

    public boolean arePurchasesDisplayed() {
        return isDisplayed(PURCHASES_TABLE) || isDisplayed(PURCHASES_HEADING);
    }

    public ClientHeaderComponent header() {
        return header;
    }
}
