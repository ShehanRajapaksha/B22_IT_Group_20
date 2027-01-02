package com.sparkz.qa_automation.config;

import org.openqa.selenium.WebDriver;

public final class M4DriverManager {

    private static WebDriver driver;

    private M4DriverManager() {
    }

    public static WebDriver getDriver() {
        if (driver == null) {
            // Same browser setup as the other members (Chrome by default, -Dbrowser=edge for Edge).
            // Edge crashes on startup when Jenkins runs as a Windows service.
            driver = DriverManager.createDriver();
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