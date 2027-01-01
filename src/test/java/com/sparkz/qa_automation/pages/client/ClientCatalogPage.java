package com.sparkz.qa_automation.pages.client;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Page Object for Client Plant Catalog (/client/plants) and Plant Details (/client/plants/{id}).
 */
public class ClientCatalogPage extends BasePage {

    public static final String CATALOG_PATH = "/client/plants";

    private static final By PLANT_LINKS = By.cssSelector("a[href*='/client/plants/']");
    private static final By BACK_TO_CATALOG_LINK = By.xpath("//a[contains(normalize-space(),'Back to Catalog')]");

    private final ClientHeaderComponent header;

    public ClientCatalogPage(WebDriver driver) {
        super(driver);
        this.header = new ClientHeaderComponent(driver);
    }

    public ClientCatalogPage openCatalog() {
        openPath(CATALOG_PATH);
        return this;
    }

    public boolean isCatalogLoaded() {
        return getCurrentPath().startsWith(CATALOG_PATH) && isDisplayed(PLANT_LINKS);
    }

    public void openFirstPlantDetails() {
        var links = driver.findElements(PLANT_LINKS).stream()
                .filter(e -> {
                    String href = e.getAttribute("href");
                    return href != null && href.matches(".*/client/plants/\\d+$");
                })
                .toList();
        if (links.isEmpty()) {
            throw new IllegalStateException("No plant detail link found on catalog page: " + getCurrentUrl());
        }
        links.get(0).click();
    }

    public boolean isPlantDetailsLoaded() {
        return getCurrentPath().matches("^/client/plants/\\d+$")
                || isDisplayed(BACK_TO_CATALOG_LINK);
    }

    public ClientHeaderComponent header() {
        return header;
    }
}
