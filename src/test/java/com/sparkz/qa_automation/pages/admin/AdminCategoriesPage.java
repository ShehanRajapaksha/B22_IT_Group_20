package com.sparkz.qa_automation.pages.admin;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Page Object for Admin Categories list (/admin/categories) and Add Category form (/admin/categories/add).
 */
public class AdminCategoriesPage extends BasePage {

    public static final String LIST_PATH = "/admin/categories";
    public static final String ADD_PATH = "/admin/categories/add";

    private static final By ADD_CATEGORY_FORM = By.xpath("//form[.//input[@name='name'] or .//*[contains(normalize-space(),'Add Category')]] | //h1[contains(normalize-space(),'Add Category')]");
    private static final By SUMMARY_TEXT = By.cssSelector("#list-summary, [data-testid='list-summary'], .pagination-info, .total-count, [data-testid='total-categories']");
    private static final By TABLE_ROWS = By.cssSelector("table tbody tr");

    public AdminCategoriesPage(WebDriver driver) {
        super(driver);
    }

    public AdminCategoriesPage openList() {
        openPath(LIST_PATH);
        return this;
    }

    public AdminCategoriesPage openAddForm() {
        openPath(ADD_PATH);
        return this;
    }

    public boolean isAddCategoryFormDisplayed() {
        return isDisplayed(ADD_CATEGORY_FORM);
    }

    public int getTotalCategoriesCount() {
        return resolveListTotal(SUMMARY_TEXT, TABLE_ROWS);
    }
}
