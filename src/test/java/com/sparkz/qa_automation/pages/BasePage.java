package com.sparkz.qa_automation.pages;

import com.sparkz.qa_automation.config.TestConfig;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Base class for all Selenium Page Objects with explicit waits and common utilities.
 */
public abstract class BasePage {

    private static final Pattern INTEGER_PATTERN = Pattern.compile("(\\d+)");
    private static final Pattern DECIMAL_PATTERN = Pattern.compile("(\\d+\\.\\d{2})");

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(TestConfig.getTimeoutSeconds()));
    }

    public void openPath(String path) {
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        driver.get(TestConfig.getBaseUrl() + normalizedPath);
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }

    public String getCurrentPath() {
        String url = driver.getCurrentUrl();
        String baseUrl = TestConfig.getBaseUrl();
        if (url != null && url.startsWith(baseUrl)) {
            String path = url.substring(baseUrl.length());
            int queryIndex = path.indexOf('?');
            return queryIndex >= 0 ? path.substring(0, queryIndex) : path;
        }
        return url;
    }

    public void waitForUrlContains(String pathFragment) {
        wait.until(ExpectedConditions.urlContains(pathFragment));
    }

    public void waitForUrlNotContains(String pathFragment) {
        wait.until(d -> {
            String currentUrl = d.getCurrentUrl();
            return currentUrl != null && !currentUrl.contains(pathFragment);
        });
    }

    protected WebElement waitVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected WebElement waitClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    protected void type(By locator, String text) {
        WebElement element = waitVisible(locator);
        element.clear();
        element.sendKeys(text);
    }

    protected void click(By locator) {
        waitClickable(locator).click();
    }

    protected boolean isDisplayed(By locator) {
        List<WebElement> elements = driver.findElements(locator);
        return elements.stream().anyMatch(WebElement::isDisplayed);
    }

    protected String getText(By locator) {
        return waitVisible(locator).getText().trim();
    }

    protected String getBodyText() {
        return waitVisible(By.tagName("body")).getText();
    }

    protected int extractFirstInt(String text) {
        Matcher matcher = INTEGER_PATTERN.matcher(text.replace(",", ""));
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        throw new IllegalStateException("No integer found in text: " + text);
    }

    protected String extractDecimalTwoPlaces(String text) {
        Matcher matcher = DECIMAL_PATTERN.matcher(text.replace(",", ""));
        if (matcher.find()) {
            return matcher.group(1);
        }
        throw new IllegalStateException("No two-decimal monetary value found in text: " + text);
    }

    protected String getCssProperty(WebElement element, String property) {
        return element.getCssValue(property);
    }

    protected void scrollIntoView(WebElement element) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", element);
    }

    /**
     * Reads a table/list total from either a visible pagination summary (e.g., "Showing 1–10 of 14 plants",
     * "Total: 4") or by counting rendered table body rows when no summary counter is present.
     * Waits briefly for async table content / summary text to load before reading.
     */
    protected int resolveListTotal(By summaryLocator, By rowLocator) {
        wait.until(d -> {
            for (WebElement summary : d.findElements(summaryLocator)) {
                if (summary.isDisplayed() && !summary.getText().trim().isEmpty()) {
                    return true;
                }
            }
            List<WebElement> rows = d.findElements(rowLocator);
            if (!rows.isEmpty()) {
                String rowText = rows.get(0).getText().trim().toLowerCase();
                return !rowText.isEmpty() && !rowText.contains("loading");
            }
            return false;
        });

        List<WebElement> summaries = driver.findElements(summaryLocator);
        for (WebElement summary : summaries) {
            if (summary.isDisplayed()) {
                String text = summary.getText().replace(",", "");
                Matcher ofMatcher = Pattern.compile("(?i)(?:total|of)\\s*:?\\s*(\\d+)").matcher(text);
                if (ofMatcher.find()) {
                    return Integer.parseInt(ofMatcher.group(1));
                }
            }
        }
        List<WebElement> rows = driver.findElements(rowLocator);
        if (rows.size() == 1) {
            WebElement row = rows.get(0);
            String rowText = row.getText().trim().toLowerCase();
            boolean hasEmptyTestId = !row.findElements(By.cssSelector("[data-testid$='-empty']")).isEmpty();
            if (hasEmptyTestId || rowText.matches("no .+ found\\.?")) {
                return 0;
            }
        }
        return rows.size();
    }
}
