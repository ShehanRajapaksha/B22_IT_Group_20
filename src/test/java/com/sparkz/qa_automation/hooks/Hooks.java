package com.sparkz.qa_automation.hooks;

import com.sparkz.qa_automation.api.ApiClient;
import com.sparkz.qa_automation.api.M1DataSeeder;
import com.sparkz.qa_automation.api.M1TestUserSetup;
import com.sparkz.qa_automation.api.endpoints.M1Endpoints;
import com.sparkz.qa_automation.config.DriverManager;
import com.sparkz.qa_automation.context.TestContext;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.restassured.RestAssured;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Cucumber lifecycle hooks for M1 data seeding, WebDriver management,
 * failure screenshots, and test-user state restoration.
 */
public class Hooks {

    @Autowired
    private TestContext context;

    @Autowired
    private ApiClient apiClient;

    @Autowired
    private M1DataSeeder m1DataSeeder;

    @Autowired
    private M1TestUserSetup testUserSetup;

    @Before(value = "@M1", order = 0)
    public void ensureM1BaselineData() {
        m1DataSeeder.ensureSeeded();
    }

    @Before("@ui")
    public void setUpUi() {
        WebDriver driver = DriverManager.getDriver();
        driver.manage().deleteAllCookies();
    }

    @After("@ui")
    public void tearDownUi(Scenario scenario) {
        try {
            if (scenario.isFailed() && DriverManager.hasDriver()) {
                WebDriver driver = DriverManager.getDriver();
                if (driver instanceof TakesScreenshot ts) {
                    byte[] screenshot = ts.getScreenshotAs(OutputType.BYTES);
                    scenario.attach(screenshot, "image/png", scenario.getName());
                }
            }
        } finally {
            DriverManager.quitSilently(context.getSecondaryDriver());
            context.setSecondaryDriver(null);
            DriverManager.quitDriver();
        }
    }

    @After(order = 1)
    public void restoreTestUserState() {
        if (context.isRestoreInactiveClientInAfter() && context.getInactiveClientId() != null) {
            try {
                String adminToken = context.getAdminToken() != null
                        ? context.getAdminToken()
                        : apiClient.loginAsAdmin();
                testUserSetup.ensureInactiveClientInactive(adminToken, context.getInactiveClientId());
            } catch (Exception ignored) {
                // Keep cleanup best-effort so original test assertion failure is not masked.
            } finally {
                context.setRestoreInactiveClientInAfter(false);
            }
        }
    }

    @After(order = 2)
    public void cleanupTempPlants() {
        if (context.getTempPlantIds().isEmpty()) {
            return;
        }
        try {
            String adminToken = context.getAdminToken() != null
                    ? context.getAdminToken()
                    : apiClient.loginAsAdmin();
            for (Long plantId : context.getTempPlantIds()) {
                RestAssured.given()
                        .spec(apiClient.authorizedRequest(adminToken))
                        .pathParam("id", plantId)
                        .when()
                        .delete(M1Endpoints.ADMIN_PLANT_BY_ID);
            }
        } catch (Exception ignored) {
            // Keep cleanup best-effort so original test assertion failure is not masked.
        } finally {
            context.getTempPlantIds().clear();
        }
    }
}
