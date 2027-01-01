package com.sparkz.qa_automation.pages.client;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.List;

/**
 * Page Object for Module 6 Client My Purchases page (/client/purchases).
 */
public class ClientM6PurchasesPage extends BasePage {

    public static final String PATH = "/client/purchases";

    private static final By PAGE_ALERT = By.cssSelector("[data-testid='page-alert']");
    private static final By TABLE_BODY = By.id("purchases-body");
    private static final By PURCHASE_ROWS = By.cssSelector("#purchases-body tr[data-id]");
    private static final By EMPTY_STATE = By.cssSelector("[data-testid='purchases-empty']");

    public ClientM6PurchasesPage(WebDriver driver) {
        super(driver);
    }

    public ClientM6PurchasesPage open() {
        openPath(PATH);
        waitUntilLoaded();
        return this;
    }

    public void reload() {
        driver.navigate().refresh();
        waitUntilLoaded();
    }

    public void waitUntilLoaded() {
        wait.until(d -> {
            List<WebElement> rows = d.findElements(PURCHASE_ROWS);
            if (!rows.isEmpty()) {
                return true;
            }
            List<WebElement> empty = d.findElements(EMPTY_STATE);
            if (!empty.isEmpty() && empty.get(0).isDisplayed()) {
                return true;
            }
            List<WebElement> body = d.findElements(TABLE_BODY);
            if (!body.isEmpty()) {
                String text = body.get(0).getText().trim().toLowerCase();
                return !text.isEmpty() && !text.contains("loading");
            }
            return false;
        });
    }

    public String getPageAlertText() {
        return waitVisible(PAGE_ALERT).getText().trim();
    }

    public boolean isEmptyStateDisplayed() {
        return isDisplayed(EMPTY_STATE);
    }

    public String getEmptyStateText() {
        return getText(EMPTY_STATE);
    }

    public List<PurchaseRow> getPurchaseRows() {
        waitUntilLoaded();
        List<PurchaseRow> rows = new ArrayList<>();
        for (WebElement tr : driver.findElements(PURCHASE_ROWS)) {
            long id = Long.parseLong(tr.getAttribute("data-id"));
            String plant = tr.findElement(By.cssSelector(".purchase-plant")).getText().trim();
            int quantity = Integer.parseInt(tr.findElement(By.cssSelector(".purchase-quantity")).getText().trim().replace(",", ""));
            String unitPrice = tr.findElement(By.cssSelector(".purchase-unit-price")).getText().trim();
            String totalPrice = tr.findElement(By.cssSelector(".purchase-total")).getText().trim();
            WebElement dateCell = tr.findElement(By.cssSelector(".purchase-date"));
            String displayDate = dateCell.getText().trim();
            String isoDate = dateCell.getAttribute("title");
            rows.add(new PurchaseRow(id, plant, quantity, unitPrice, totalPrice, displayDate, isoDate));
        }
        return rows;
    }

    public record PurchaseRow(
            long id,
            String plantName,
            int quantity,
            String unitPrice,
            String totalPrice,
            String displayDate,
            String isoDate
    ) {
    }
}

