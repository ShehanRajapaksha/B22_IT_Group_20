package com.sparkz.qa_automation.hooks;

import com.sparkz.qa_automation.api.ApiClient;
import com.sparkz.qa_automation.api.M1DataSeeder;
import com.sparkz.qa_automation.api.endpoints.M1Endpoints;
import com.sparkz.qa_automation.config.DriverManager;
import com.sparkz.qa_automation.config.TestConfig;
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

    @Before(value = "@M1", order = 0)
    public void ensureM1BaselineData() {
        m1DataSeeder.ensureSeeded();
    }

    @Before(value = "@M1_API_15 or @M1_UI_14", order = 1)
    public void ensureInactiveClientStateForDashboardCounts() {
        m1DataSeeder.ensureInactiveClientDeactivated();
    }

    @Before("@M1 and @ui")
    public void setUpUi() {
        WebDriver driver = DriverManager.getDriver();
        driver.manage().deleteAllCookies();
    }

    @After("@M1 and @ui")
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
        if (context.isReactivateInactiveClientInAfter() && context.getInactiveClientId() != null) {
            try {
                if (TestConfig.isM1AutoSeedEnabled()) {
                    // Keep the dedicated M1 inactive client in its baseline INACTIVE state.
                    m1DataSeeder.ensureInactiveClientDeactivated();
                } else {
                    String adminToken = context.getAdminToken() != null
                            ? context.getAdminToken()
                            : apiClient.loginAsAdmin();
                    apiClient.activateUser(adminToken, context.getInactiveClientId());
                }
            } catch (Exception ignored) {
                // Keep cleanup best-effort so original test assertion failure is not masked.
            } finally {
                context.setReactivateInactiveClientInAfter(false);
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
