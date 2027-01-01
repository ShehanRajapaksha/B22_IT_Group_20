package com.sparkz.qa_automation.hooks;

import com.sparkz.qa_automation.config.M4DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.Before;

public class M4Hooks {

    @Before("@M4 and @ui")
    public void setUp() {
        M4DriverManager.getDriver();
        System.out.println("Microsoft Edge opened successfully.");
    }

    @After("@M4 and @ui")
    public void tearDown() {
        M4DriverManager.quitDriver();
        System.out.println("Microsoft Edge closed successfully.");
    }
}
