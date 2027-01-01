package com.sparkz.qa_automation.steps.m2;

import com.sparkz.qa_automation.config.TestConfig;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

public class M2HealthSteps {
    private Response response;

    @When("I request the application health endpoint")
    public void requestApplicationHealth() {
        response = given()
                .baseUri(TestConfig.getAppBaseUrl())
                .accept("application/json")
                .get("/api/health");
    }

    @Then("the health response is successful")
    public void healthResponseIsSuccessful() {
        response.then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("message", equalTo("Application is running"));
    }

    @Then("the application and database statuses are up")
    public void applicationAndDatabaseStatusesAreUp() {
        response.then()
                .body("data.status", equalTo("UP"))
                .body("data.database", equalTo("UP"));
    }
}
