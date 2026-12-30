package lk.ac.mrt.itqa.categoryautomation.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.net.URI;
import java.time.Duration;
import java.util.List;

import static lk.ac.mrt.itqa.categoryautomation.support.AdminApi.BASE_URL;
import static lk.ac.mrt.itqa.categoryautomation.support.AdminApi.credential;

public final class CategoryPage {
    public static final String LIST = "/admin/categories";
    private static final By BODY_ROWS = By.cssSelector("#categories-body tr");
    private static final By ALERT = By.cssSelector("#page-alert .alert");
    private final WebDriver driver;
    private final WebDriverWait wait;

    public CategoryPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(8));
    }

    public void login() {
        driver.get(BASE_URL + "/admin/login");
        visible("login-username").sendKeys(credential("ADMIN_USERNAME"));
        visible("login-password").sendKeys(credential("ADMIN_PASSWORD"));
        click("login-submit");
        wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("/admin/login")));
    }

    public void open(String suffix) {
        driver.get(BASE_URL + LIST + suffix);
        ready();
    }

    public void visitSales() {
        driver.get(BASE_URL + "/admin/sales");
        wait.until(ExpectedConditions.urlContains("/admin/sales"));
    }

    public void back() {
        driver.navigate().back();
    }

    public String address() {
        return driver.getCurrentUrl();
    }

    public String path() {
        return URI.create(address()).getPath();
    }

    public void search(String value) {
        changeList(() -> {
            WebElement input = visible("category-search");
            input.clear();
            input.sendKeys(value);
            click("category-search-button");
        });
    }

    public void reset() {
        changeList(() -> click("category-reset-button"));
    }

    public String searchText() {
        return visible("category-search").getDomProperty("value");
    }

    public void awaitSearchResult(String search, List<Row> expected) {
        wait.ignoring(StaleElementReferenceException.class)
                .until(browser -> search.equals(searchText()) && expected.equals(rows()));
    }

    public void filterParent(long parent) {
        changeList(() -> new Select(visible("category-parent-filter")).selectByValue(Long.toString(parent)));
    }

    public void sortParent() {
        By sortButton = By.cssSelector("th[data-sort='parent'] button");
        changeList(() -> wait.until(ExpectedConditions.elementToBeClickable(sortButton)).click());
    }

    public void page(int number) {
        changeList(() -> wait.until(ExpectedConditions.elementToBeClickable(By.xpath(
                "//*[@id='pagination']//button[normalize-space()='" + number + "']"))).click());
    }

    public List<Row> rows() {
        return driver.findElements(By.cssSelector("#categories-body tr[data-id]")).stream()
                .map(row -> {
                    String parent = row.findElement(By.cssSelector(".category-parent")).getText();
                    return new Row(Long.parseLong(row.getDomAttribute("data-id")),
                            row.findElement(By.cssSelector(".category-name")).getText(),
                            "\u2014".equals(parent) ? null : parent);
                }).toList();
    }

    public String emptyText() {
        return visible("categories-empty").getText();
    }

    public void form(Long id) {
        driver.get(BASE_URL + LIST + (id == null ? "/add" : "/edit/" + id));
        visible("category-name");
    }

    public void save(String name, Long parent) {
        WebElement input = visible("category-name");
        input.clear();
        if (!name.isEmpty()) {
            input.sendKeys(name);
        }
        new Select(visible("category-parent")).selectByValue(parent == null ? "" : parent.toString());
        click("category-save");
    }

    public List<String> parentOptions() {
        return new Select(visible("category-parent")).getOptions().stream().map(WebElement::getText).toList();
    }

    public String fieldError(String field) {
        return visible("category-" + field + "-error").getText();
    }

    public String alert(String severity) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("#page-alert .alert-" + severity))).getText();
    }

    public boolean hasAlert() {
        return !driver.findElements(ALERT).isEmpty();
    }

    public String requestDelete(long id) {
        By delete = By.cssSelector("#categories-body tr[data-id='" + id + "'] .btn-delete");
        wait.until(ExpectedConditions.elementToBeClickable(delete)).click();
        return visible("confirm-message").getText();
    }

    public void respondToDelete(boolean confirm) {
        if (confirm) {
            changeList(() -> click("confirm-ok"));
        } else {
            click("confirm-cancel");
        }
        wait.until(ExpectedConditions.invisibilityOfElementLocated(testId("confirm-dialog")));
    }

    private void ready() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(BODY_ROWS));
    }

    private void changeList(Runnable action) {
        WebElement previous = wait.until(ExpectedConditions.presenceOfElementLocated(BODY_ROWS));
        action.run();
        wait.until(ExpectedConditions.stalenessOf(previous));
        ready();
    }

    private WebElement visible(String id) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(testId(id)));
    }

    private void click(String id) {
        wait.until(ExpectedConditions.elementToBeClickable(testId(id))).click();
    }

    private static By testId(String id) {
        return By.cssSelector("[data-testid='" + id + "']");
    }

    public record Row(long id, String name, String parent) {}
}
