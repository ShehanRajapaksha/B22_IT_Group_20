package com.sparkz.qa_automation.steps.m1;

import com.sparkz.qa_automation.api.ApiClient;
import com.sparkz.qa_automation.api.M1TestUserSetup;
import com.sparkz.qa_automation.config.TestConfig;
import com.sparkz.qa_automation.context.TestContext;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for M1 API scenarios (M1_API_01 through M1_API_15).
 */
public class M1ApiSteps {

    @Autowired
    private TestContext context;

    @Autowired
    private ApiClient apiClient;

    @Autowired
    private M1TestUserSetup testUserSetup;

    @Given("I have a valid Admin bearer token")
    public void iHaveAValidAdminBearerToken() {
        if (context.getAdminToken() == null) {
            context.setAdminToken(apiClient.loginAsAdmin());
        }
    }

    @Given("I have a valid Client bearer token")
    public void iHaveAValidClientBearerToken() {
        if (context.getClientToken() == null) {
            context.setClientToken(apiClient.loginAsClient());
        }
    }

    @Given("the inactive test client is registered through the registration API")
    public void inactiveTestClientIsRegisteredThroughRegistrationApi() {
        String adminToken = context.getAdminToken();
        if (adminToken == null) {
            adminToken = apiClient.loginAsAdmin();
            context.setAdminToken(adminToken);
        }
        context.setInactiveClientId(testUserSetup.ensureInactiveClientRegistered(adminToken).id());
        context.setRestoreInactiveClientInAfter(true);
    }

    @And("I tamper the last 4 characters of the Admin token with {string}")
    public void iTamperTheLast4CharsOfAdminToken(String replacement) {
        String token = context.getAdminToken();
        assertNotNull(token, "Admin token must be initialized before tampering");
        assertTrue(token.length() >= 4, "Admin token too short to tamper");
        context.setTamperedToken(token.substring(0, token.length() - 4) + replacement);
    }

    @And("I note the current Admin category count")
    public void iNoteCurrentAdminCategoryCount() {
        context.setInitialCategoryCount(apiClient.getAdminCategoryCount(context.getAdminToken()));
    }

    @And("I note the current stock quantity of test plant id {int}")
    public void iNoteCurrentStockQuantityOfTestPlant(int plantId) {
        context.setInitialPlantQuantity(apiClient.getPlantQuantity(context.getAdminToken(), plantId));
    }

    @Given("I have captured the Guest response from GET {string}")
    public void iHaveCapturedGuestResponse(String path) {
        Response guestResponse = apiClient.get(path);
        assertEquals(200, guestResponse.statusCode(),
                "Expected Guest baseline GET " + path + " to return 200");
        context.setGuestBaselineResponse(guestResponse);
    }

    @And("the inactive test client is active and has an issued token verified via GET {string}")
    public void inactiveClientIsActiveWithIssuedToken(String mePath) {
        String adminToken = context.getAdminToken();
        String username = TestConfig.getInactiveClientUsername();
        long userId = testUserSetup.ensureInactiveClientActive(adminToken).id();
        context.setInactiveClientId(userId);
        context.setRestoreInactiveClientInAfter(true);

        String inactiveToken = apiClient.loginAsClient(username, TestConfig.getInactiveClientPassword());
        context.setInactiveClientToken(inactiveToken);

        Response verifyResponse = apiClient.get(mePath, inactiveToken);
        assertEquals(200, verifyResponse.statusCode(),
                "Expected newly issued token for active user '" + username + "' to succeed on " + mePath);
    }

    @And("the Admin deactivates the inactive test client via API")
    public void adminDeactivatesInactiveTestClientViaApi() {
        testUserSetup.ensureInactiveClientInactive(
                context.getAdminToken(), context.getInactiveClientId());
        context.setRestoreInactiveClientInAfter(true);
    }

    @And("the Admin reactivates the inactive test client via API")
    public void adminReactivatesInactiveTestClientViaApi() {
        testUserSetup.ensureInactiveClientActive(context.getAdminToken());
        context.setRestoreInactiveClientInAfter(true);
    }

    @When("I send a GET request to {string} without an Authorization header")
    public void iSendGetWithoutAuthHeader(String path) {
        context.setResponse(apiClient.get(path));
    }

    @When("I send a GET request to {string} with the tampered token")
    public void iSendGetWithTamperedToken(String path) {
        context.setResponse(apiClient.get(path, context.getTamperedToken()));
    }

    @When("I send a GET request to {string} with the Client token")
    public void iSendGetWithClientToken(String path) {
        context.setResponse(apiClient.get(path, context.getClientToken()));
    }

    @When("I send a GET request to {string} with the Admin token")
    public void iSendGetWithAdminToken(String path) {
        context.setResponse(apiClient.get(path, context.getAdminToken()));
    }

    @When("I send a GET request to {string} with bearer token {string}")
    public void iSendGetWithLiteralBearerToken(String path, String token) {
        context.setResponse(apiClient.get(path, token));
    }

    @When("I send a GET request to {string} with the inactive client's old token")
    public void iSendGetWithInactiveClientOldToken(String path) {
        context.setResponse(apiClient.get(path, context.getInactiveClientToken()));
    }

    @When("I send a POST request to {string} with the Client token and body:")
    public void iSendPostWithClientTokenAndBody(String path, String body) {
        context.setResponse(apiClient.post(path, body, context.getClientToken()));
    }

    @When("I send a POST request to {string} with the Admin token and body:")
    public void iSendPostWithAdminTokenAndBody(String path, String body) {
        context.setResponse(apiClient.post(path, body, context.getAdminToken()));
    }

    @Then("the response status code should be {int}")
    public void theResponseStatusCodeShouldBe(int expectedStatus) {
        assertEquals(expectedStatus, context.getResponse().statusCode(),
                "Unexpected status code. Body: " + context.getResponse().asString());
    }

    @And("the response field {string} should be true")
    public void theResponseFieldShouldBeTrue(String jsonPath) {
        assertEquals(Boolean.TRUE, context.getResponse().jsonPath().getBoolean(jsonPath),
                "Expected '" + jsonPath + "' to be true. Body: " + context.getResponse().asString());
    }

    @And("the response field {string} should be false")
    public void theResponseFieldShouldBeFalse(String jsonPath) {
        assertEquals(Boolean.FALSE, context.getResponse().jsonPath().getBoolean(jsonPath),
                "Expected '" + jsonPath + "' to be false. Body: " + context.getResponse().asString());
    }

    @And("the response field {string} should be {string}")
    public void theResponseFieldShouldBeString(String jsonPath, String expectedValue) {
        assertEquals(expectedValue, context.getResponse().jsonPath().getString(jsonPath),
                "Mismatch for JSON path '" + jsonPath + "'. Body: " + context.getResponse().asString());
    }

    @And("the response integer field {string} should be {int}")
    public void theResponseIntegerFieldShouldBe(String jsonPath, int expectedValue) {
        assertEquals(expectedValue, context.getResponse().jsonPath().getInt(jsonPath),
                "Mismatch for integer JSON path '" + jsonPath + "'. Body: " + context.getResponse().asString());
    }

    @And("the response decimal field {string} should be {string}")
    public void theResponseDecimalFieldShouldBe(String jsonPath, String expectedDecimal) {
        String actualRaw = context.getResponse().jsonPath().getString(jsonPath);
        assertNotNull(actualRaw, "Missing decimal JSON path: " + jsonPath);
        BigDecimal expected = new BigDecimal(expectedDecimal);
        BigDecimal actual = new BigDecimal(actualRaw);
        assertEquals(0, expected.compareTo(actual),
                "Mismatch for decimal JSON path '" + jsonPath + "': expected " + expectedDecimal + " but was " + actualRaw);
    }

    @And("no user list should be returned in the response data")
    public void noUserListShouldBeReturned() {
        Object data = context.getResponse().jsonPath().get("data");
        assertNull(data, "Expected no user list in response data, but got: " + data);
    }

    @And("no account data should be returned in the response data")
    public void noAccountDataShouldBeReturned() {
        Object data = context.getResponse().jsonPath().get("data");
        assertNull(data, "Expected no account data in response data, but got: " + data);
    }

    @And("the Admin category count should remain unchanged")
    public void adminCategoryCountShouldRemainUnchanged() {
        int currentCount = apiClient.getAdminCategoryCount(context.getAdminToken());
        assertEquals(context.getInitialCategoryCount().intValue(), currentCount,
                "Admin category count changed after unauthorized POST");
    }

    @And("the stock quantity of test plant id {int} should remain unchanged")
    public void stockQuantityOfTestPlantShouldRemainUnchanged(int plantId) {
        int currentQty = apiClient.getPlantQuantity(context.getAdminToken(), plantId);
        assertEquals(context.getInitialPlantQuantity().intValue(), currentQty,
                "Stock quantity changed for plant " + plantId + " after unauthorized POST");
    }

    @And("the response should contain a plant list in data")
    public void responseShouldContainPlantListInData() {
        List<?> content = context.getResponse().jsonPath().getList("data.content");
        if (content == null) {
            content = context.getResponse().jsonPath().getList("data");
        }
        assertNotNull(content, "Expected plant list in response data: " + context.getResponse().asString());
    }

    @And("the response body should match the captured Guest response")
    public void responseBodyShouldMatchCapturedGuestResponse() {
        Map<String, Object> expected = context.getGuestBaselineResponse().jsonPath().getMap("");
        Map<String, Object> actual = context.getResponse().jsonPath().getMap("");
        assertEquals(expected, actual,
                "Response with invalid token should be identical to Guest (no token) response");
    }

    @And("at least {int} plants exist via API for pagination testing")
    public void atLeastPlantsExistViaApiForPaginationTesting(int minCount) {
        apiClient.ensureMinimumPlants(context.getAdminToken(), minCount, context.getTempPlantIds());
    }

    @When("I fetch all pages of GET {string} with page size {int}")
    public void iFetchAllPagesOfGetWithPageSize(String path, int pageSize) {
        context.getCollectedPlantIds().clear();
        int page = 1;
        int totalPages = 1;
        int totalElements = 0;

        while (page <= totalPages) {
            Response resp = apiClient.get(path + "?size=" + pageSize + "&page=" + page, context.getAdminToken());
            assertEquals(200, resp.statusCode(),
                    "Expected HTTP 200 for " + path + " page " + page + ": " + resp.asString());
            if (page == 1) {
                totalPages = resp.jsonPath().getInt("data.totalPages");
                totalElements = resp.jsonPath().getInt("data.totalElements");
                context.setExpectedPlantTotal(totalElements);
            }
            List<Map<String, Object>> content = resp.jsonPath().getList("data.content");
            if (content != null) {
                for (Map<String, Object> item : content) {
                    Object id = item.get("id");
                    if (id instanceof Number num) {
                        context.getCollectedPlantIds().add(num.longValue());
                    }
                }
            }
            page++;
        }
    }

    @Then("the number of unique plant IDs returned across all pages should equal totalElements")
    public void uniquePlantIdsReturnedShouldEqualTotalElements() {
        int expected = context.getExpectedPlantTotal();
        int actual = context.getCollectedPlantIds().size();
        assertEquals(expected, actual,
                "Paging skipped or duplicated plant records: totalElements=" + expected
                        + " but unique IDs across all pages=" + actual);
    }
}
