package com.sparkz.qa_automation.steps.m5;

import com.sparkz.qa_automation.api.ApiClient;
import com.sparkz.qa_automation.api.endpoints.M1Endpoints;
import com.sparkz.qa_automation.context.TestContext;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Request helpers for Member 05 Client registration API scenarios.
 */
public class M5ApiSteps {

    @Autowired
    private TestContext context;

    @Autowired
    private ApiClient apiClient;

    @Given("I have prepared unique Client registration data")
    public void prepareUniqueClientRegistrationData() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        context.setRegistrationUsername("m5api_" + suffix);
        context.setRegistrationEmail("m5api_" + suffix + "@test.com");
        context.setRegistrationPassword("Secret@123");
    }

    @When("I submit the prepared Client registration data")
    public void submitPreparedClientRegistrationData() {
        Map<String, Object> body = preparedBody();
        context.setResponse(apiClient.post(M1Endpoints.CLIENT_REGISTER, body, null));
    }

    @When("I submit the prepared Client registration data with role {string}")
    public void submitPreparedClientRegistrationDataWithRole(String role) {
        Map<String, Object> body = preparedBody();
        body.put("role", role);
        context.setResponse(apiClient.post(M1Endpoints.CLIENT_REGISTER, body, null));
    }

    @When("I submit this Client registration JSON:")
    public void submitClientRegistrationJson(String body) {
        context.setResponse(apiClient.post(M1Endpoints.CLIENT_REGISTER, body, null));
    }

    @When("I submit the prepared Client registration data with surrounding spaces")
    public void submitPreparedClientRegistrationDataWithSurroundingSpaces() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", "  Kamal Silva  ");
        body.put("email", "  " + context.getRegistrationEmail() + "  ");
        body.put("username", "  " + context.getRegistrationUsername() + "  ");
        body.put("password", context.getRegistrationPassword());
        body.put("confirmPassword", context.getRegistrationPassword());
        context.setResponse(apiClient.post(M1Endpoints.CLIENT_REGISTER, body, null));
    }

    @When("I submit the prepared Client registration data with a non-breaking-space-only full name")
    public void submitPreparedClientRegistrationDataWithNonBreakingSpaceOnlyFullName() {
        Map<String, Object> body = preparedBody();
        body.put("fullName", "\u00A0\u00A0\u00A0");
        context.setResponse(apiClient.post(M1Endpoints.CLIENT_REGISTER, body, null));
    }

    @When("I log in with the prepared Client registration credentials")
    public void logInWithPreparedClientRegistrationCredentials() {
        Response response = apiClient.post(M1Endpoints.CLIENT_LOGIN,
                Map.of("username", context.getRegistrationUsername(),
                        "password", context.getRegistrationPassword()), null);
        context.setResponse(response);
    }

    @When("I submit the prepared Client registration data with the XMLHttpRequest header")
    public void submitPreparedClientRegistrationWithXhrHeader() {
        Response response = io.restassured.RestAssured.given()
                .spec(apiClient.baseRequest())
                .header("X-Requested-With", "XMLHttpRequest")
                .body(preparedBody())
                .when()
                .post(M1Endpoints.CLIENT_REGISTER);
        context.setResponse(response);
    }

    @When("I verify the prepared registration response has no password or token")
    public void verifyPreparedRegistrationResponseHasNoCredentials() {
        Map<String, Object> data = context.getResponse().jsonPath().getMap("data");
        assertNotNull(data, "Expected registration response data");
        assertFalse(data.containsKey("password"), "Registration response must not expose a password");
        assertFalse(data.containsKey("token"), "Registration must not log the Client in");
    }

    @Then("the response field {string} should be present")
    public void responseFieldShouldBePresent(String jsonPath) {
        Object value = context.getResponse().jsonPath().get(jsonPath);
        assertNotNull(value, "Expected response field '" + jsonPath + "' to be present");
    }

    @Then("the response field {string} should be absent")
    public void responseFieldShouldBeAbsent(String jsonPath) {
        Object value = context.getResponse().jsonPath().get(jsonPath);
        assertNull(value, "Expected response field '" + jsonPath + "' to be absent");
    }

    @Then("the response field {string} should equal the prepared registration email")
    public void responseFieldShouldEqualPreparedRegistrationEmail(String jsonPath) {
        assertEquals(context.getRegistrationEmail(), context.getResponse().jsonPath().getString(jsonPath),
                "Registration email was not trimmed and preserved");
    }

    @Then("the response field {string} should equal the prepared registration username")
    public void responseFieldShouldEqualPreparedRegistrationUsername(String jsonPath) {
        assertEquals(context.getRegistrationUsername(), context.getResponse().jsonPath().getString(jsonPath),
                "Registration username was not trimmed and preserved");
    }

    private Map<String, Object> preparedBody() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", "Nimal Perera");
        body.put("email", context.getRegistrationEmail());
        body.put("username", context.getRegistrationUsername());
        body.put("password", context.getRegistrationPassword());
        body.put("confirmPassword", context.getRegistrationPassword());
        return body;
    }
}
