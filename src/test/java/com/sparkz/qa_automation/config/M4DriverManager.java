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
            driver = new EdgeDriver(new EdgeOptions());
            driver.manage().window().maximize();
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