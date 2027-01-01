package com.sparkz.qa_automation.pages.admin;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Page Object for Admin Sales list (/admin/sales).
 */
public class AdminSalesPage extends BasePage {

    public static final String PATH = "/admin/sales";

    private static final By SUMMARY_TEXT = By.cssSelector("#list-summary, [data-testid='list-summary'], .pagination-info, .total-count, [data-testid='total-sales']");
    private static final By TABLE_ROWS = By.cssSelector("table tbody tr");

    public AdminSalesPage(WebDriver driver) {
        super(driver);
    }

    public AdminSalesPage open() {
        openPath(PATH);
        return this;
    }

    public int getTotalSalesCount() {
        return resolveListTotal(SUMMARY_TEXT, TABLE_ROWS);
    }
}
