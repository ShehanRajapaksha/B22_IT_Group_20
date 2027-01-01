package com.sparkz.qa_automation.pages.client;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Page Object for Buy Plant page (/client/plants/{id}/buy).
 */
public class ClientBuyPlantPage extends BasePage {

    private static final By CONFIRM_PURCHASE_BUTTON = By.xpath("//button[contains(normalize-space(),'Confirm Purchase')]");
    private static final By BUY_FORM = By.xpath("//form[.//button[contains(normalize-space(),'Confirm Purchase')]]");

    public ClientBuyPlantPage(WebDriver driver) {
        super(driver);
    }

    public ClientBuyPlantPage open(long plantId) {
        openPath("/client/plants/" + plantId + "/buy");
        return this;
    }

    public boolean isBuyPlantFormDisplayed() {
        return isDisplayed(BUY_FORM) || isDisplayed(CONFIRM_PURCHASE_BUTTON);
    }
}
