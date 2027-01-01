package com.sparkz.qa_automation.steps.m4;

import com.sparkz.qa_automation.config.TestConfig;
import com.sparkz.qa_automation.config.M4DriverManager;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import org.openqa.selenium.WebDriver;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class M4AdminLoginSteps {

    private WebDriver driver;

    @Given("I open the admin login page")
    public void openAdminLoginPage() {
        driver = M4DriverManager.getDriver();
        driver.get(TestConfig.getBaseUrl() + "/admin/login");
    }

    @Then("the admin login page should be displayed") 
    public void verifyAdminLoginPage() {
        assertTrue(
            driver.getCurrentUrl().contains("/admin/login"),
            "Admin login page was not displayed."
        );

        System.out.println("Admin login page displayed successfully.");
    }
}