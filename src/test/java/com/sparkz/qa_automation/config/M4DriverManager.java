package com.sparkz.qa_automation.config;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;

public final class M4DriverManager {

    private static WebDriver driver;

    private M4DriverManager() {
    }

    public static WebDriver getDriver() {
        if (driver == null) {
            EdgeOptions options = new EdgeOptions();
            options.addArguments("--window-size=1920,1080");
            // Jenkins runs as a Windows service, where Edge cannot open a visible window.
            if (TestConfig.isHeadless()) {
                options.addArguments("--headless=new");
            }
            driver = new EdgeDriver(options);
            if (!TestConfig.isHeadless()) {
                driver.manage().window().maximize();
            }
        }
        return driver;
    }

    public static void quitDriver() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }
}