package com.sparkz.qa_automation.pages.admin;

import com.sparkz.qa_automation.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Page Object for Admin Dashboard (/admin/dashboard).
 * Covers summary cards (Categories, Plants, Sales, Client Users) and active nav highlighting.
 */
public class AdminDashboardPage extends BasePage {

    public static final String PATH = "/admin/dashboard";

    private static final By DASHBOARD_HEADING = By.xpath("//h1[contains(normalize-space(),'Dashboard')] | //h2[contains(normalize-space(),'Dashboard')]");
    private static final By CATEGORIES_CARD = By.xpath("//*[contains(@class,'card') and .//*[contains(normalize-space(),'Categories')]]");
    private static final By PLANTS_CARD = By.xpath("//*[contains(@class,'card') and .//*[contains(normalize-space(),'Plants')]]");
    private static final By SALES_CARD = By.xpath("//*[contains(@class,'card') and .//*[contains(normalize-space(),'Sales')]]");
    private static final By USERS_CARD = By.xpath("//*[contains(@class,'card') and .//*[contains(normalize-space(),'Client Users') or contains(normalize-space(),'Users')]]");

    private static final By NAV_DASHBOARD = By.xpath("//nav//a[contains(normalize-space(),'Dashboard')] | //aside//a[contains(normalize-space(),'Dashboard')]");
    private static final By NAV_PLANTS = By.xpath("//nav//a[contains(normalize-space(),'Plants')] | //aside//a[contains(normalize-space(),'Plants')]");
    private static final By NAV_CATEGORIES = By.xpath("//nav//a[contains(normalize-space(),'Categories')] | //aside//a[contains(normalize-space(),'Categories')]");
    private static final By NAV_SALES = By.xpath("//nav//a[contains(normalize-space(),'Sales')] | //aside//a[contains(normalize-space(),'Sales')]");
    private static final By NAV_USERS = By.xpath("//nav//a[contains(normalize-space(),'Users')] | //aside//a[contains(normalize-space(),'Users')]");
    private static final By VIEW_USERS_LINK = By.cssSelector("[data-testid='dashboard-link-users']");

    public AdminDashboardPage(WebDriver driver) {
        super(driver);
    }

    public AdminDashboardPage open() {
        openPath(PATH);
        return this;
    }

    public boolean isDashboardContentDisplayed() {
        return isDisplayed(DASHBOARD_HEADING)
                || isDisplayed(CATEGORIES_CARD)
                || isDisplayed(PLANTS_CARD)
                || isDisplayed(SALES_CARD);
    }

    public String getCategoriesCardText() {
        return getText(CATEGORIES_CARD);
    }

    public String getPlantsCardText() {
        return getText(PLANTS_CARD);
    }

    public String getSalesCardText() {
        return getText(SALES_CARD);
    }

    public String getUsersCardText() {
        return getText(USERS_CARD);
    }

    public int getTotalPlantsCount() {
        return extractLabeledInt(getPlantsCardText(), "(?i)(?:total(?:\\s+plants)?|plants)\\s*:?\\s*(\\d+)");
    }

    public int getLowStockPlantsCount() {
        return extractLabeledInt(getPlantsCardText(), "(?i)low\\s*stock\\s*:?\\s*(\\d+)");
    }

    public int getTotalSalesCount() {
        return extractLabeledInt(getSalesCardText(), "(?i)(?:total(?:\\s+sales)?|sales)\\s*:?\\s*(\\d+)");
    }

    public String getTotalRevenueFormatted() {
        return extractDecimalTwoPlaces(getSalesCardText());
    }

    public int getMainCategoriesCount() {
        return extractLabeledInt(getCategoriesCardText(), "(?i)main(?:\\s+categories)?\\s*:?\\s*(\\d+)");
    }

    public int getSubCategoriesCount() {
        return extractLabeledInt(getCategoriesCardText(), "(?i)sub[-\\s]?categories\\s*:?\\s*(\\d+)");
    }

    public int getTotalCategoriesCount() {
        return getMainCategoriesCount() + getSubCategoriesCount();
    }

    public int getTotalClientUsersCount() {
        return extractLabeledInt(getUsersCardText(), "(?i)total\\s*:?\\s*(\\d+)");
    }

    public int getActiveClientUsersCount() {
        return extractLabeledInt(getUsersCardText(), "(?i)active\\s*:?\\s*(\\d+)");
    }

    public int getInactiveClientUsersCount() {
        return extractLabeledInt(getUsersCardText(), "(?i)inactive\\s*:?\\s*(\\d+)");
    }

    public void clickNavDashboard() {
        click(NAV_DASHBOARD);
    }

    public void clickNavPlants() {
        click(NAV_PLANTS);
    }

    public void clickNavCategories() {
        click(NAV_CATEGORIES);
    }

    public void clickNavSales() {
        click(NAV_SALES);
    }

    public void clickNavUsers() {
        click(NAV_USERS);
    }

    public void clickViewUsersLink() {
        click(VIEW_USERS_LINK);
    }

    public boolean isNavItemActive(String itemName) {
        By navLocator = By.xpath("//nav//a[contains(normalize-space(),'" + itemName + "')] | //aside//a[contains(normalize-space(),'" + itemName + "')]");
        WebElement link = waitVisible(navLocator);
        String classes = String.valueOf(link.getAttribute("class")).toLowerCase();
        String ariaCurrent = String.valueOf(link.getAttribute("aria-current")).toLowerCase();
        if (classes.contains("active") || classes.contains("selected") || classes.contains("current")
                || "page".equals(ariaCurrent) || "true".equals(ariaCurrent)) {
            return true;
        }
        // Fallback: check parent <li> element
        WebElement parent = link.findElement(By.xpath(".."));
        String parentClasses = String.valueOf(parent.getAttribute("class")).toLowerCase();
        return parentClasses.contains("active") || parentClasses.contains("selected") || parentClasses.contains("current");
    }

    private int extractLabeledInt(String text, String regex) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(regex).matcher(text.replace(",", ""));
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return extractFirstInt(text);
    }
}
