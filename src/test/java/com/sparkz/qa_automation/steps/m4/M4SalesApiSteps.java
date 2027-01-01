
package com.sparkz.qa_automation.steps.m4;

import com.sparkz.qa_automation.config.TestConfig;
import com.sparkz.qa_automation.api.endpoints.M4SalesEndpoints;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;
import io.restassured.RestAssured;
import io.restassured.response.Response;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

public class M4SalesApiSteps {

    private String token;
    private Response response;
    private int temporarySaleId;
    private int expectedPlantId;

    private static final String BASE_URL = TestConfig.getBaseUrl();

    private static final ZoneId SRI_LANKA_ZONE =
            ZoneId.of("Asia/Colombo");

    // --------------------------------------------------
    // AUTHENTICATION
    // --------------------------------------------------

    @Given("I am authenticated as an admin")
    public void authenticateAsAdmin() {

        RestAssured.baseURI = BASE_URL;

        Response loginResponse =
                given()
                        .contentType("application/json")
                        .body(Map.of(
                                "username", TestConfig.getAdminUsername(),
                                "password", TestConfig.getAdminPassword()
                        ))
                .when()
                        .post(M4SalesEndpoints.ADMIN_LOGIN);

        assertEquals(200, loginResponse.statusCode());
        assertTrue(loginResponse.jsonPath().getBoolean("success"));

        token = loginResponse.jsonPath().getString("data.token");

        assertNotNull(token);
        assertFalse(token.isBlank());
    }

    // --------------------------------------------------
    // API 01 - DEFAULT SALES
    // --------------------------------------------------

    @When("I request the first page of admin sales with default parameters")
    public void requestDefaultSales() {

        response =
                given()
                        .header("Authorization", "Bearer " + token)
                .when()
                        .get(M4SalesEndpoints.ADMIN_SALES);
    }

    @Then("the sales response should satisfy the default pagination and sorting requirements")
    public void verifyDefaultSalesResponse() {

        assertEquals(200, response.statusCode());
        assertTrue(response.jsonPath().getBoolean("success"));

        assertEquals(1, response.jsonPath().getInt("data.page"));
        assertEquals(10, response.jsonPath().getInt("data.size"));

        int totalElements =
                response.jsonPath().getInt("data.totalElements");

        assertTrue(totalElements >= 11,
                "At least 11 sales records are required");

        List<Map<String, Object>> sales =
                response.jsonPath().getList("data.content");

        assertEquals(10, sales.size());

        for (Map<String, Object> sale : sales) {

            assertNotNull(sale.get("plantName"));
            assertNotNull(sale.get("quantity"));
            assertNotNull(sale.get("totalPrice"));
            assertNotNull(sale.get("customer"));

            String soldDate = sale.get("soldDate").toString();

            assertTrue(soldDate.endsWith("Z"),
                    "API date should be in UTC format");

            Instant.parse(soldDate);
        }

        for (int i = 0; i < sales.size() - 1; i++) {

            Instant current = Instant.parse(
                    sales.get(i).get("soldDate").toString());

            Instant next = Instant.parse(
                    sales.get(i + 1).get("soldDate").toString());

            assertFalse(current.isBefore(next),
                    "Sales should be sorted newest first");
        }

        System.out.println("M4_API_01 passed.");
    }

    // --------------------------------------------------
    // API 02 AND 03 - CUSTOMER TYPE FILTER
    // --------------------------------------------------

    @When("I request admin sales with customer type {string}")
    public void requestSalesByCustomerType(String customerType) {

        response =
                given()
                        .header("Authorization", "Bearer " + token)
                        .queryParam("customerType", customerType)
                .when()
                        .get(M4SalesEndpoints.ADMIN_SALES);
    }

    @Then("all returned sales should have customer type {string}")
    public void verifyCustomerType(String expectedType) {

        assertEquals(200, response.statusCode());
        assertTrue(response.jsonPath().getBoolean("success"));

        List<Map<String, Object>> sales =
                response.jsonPath().getList("data.content");

        assertFalse(sales.isEmpty(),
                "Expected at least one matching sale");

        for (Map<String, Object> sale : sales) {

            assertEquals(
                    expectedType,
                    sale.get("customerType").toString()
            );
        }

        System.out.println("Verified customer type: " + expectedType);
        System.out.println("Matching records: " + sales.size());
    }

    // --------------------------------------------------
    // API 04 AND 05 - SEARCH
    // --------------------------------------------------

    @When("I search admin sales for {string}")
    public void searchAdminSales(String searchTerm) {

        response =
                given()
                        .header("Authorization", "Bearer " + token)
                        .queryParam("search", searchTerm)
                .when()
                        .get(M4SalesEndpoints.ADMIN_SALES);
    }

    @Then("all returned sales should contain plant name {string}")
    public void verifyPlantNameSearch(String expectedPlantName) {

        assertEquals(200, response.statusCode());
        assertTrue(response.jsonPath().getBoolean("success"));

        List<Map<String, Object>> sales =
                response.jsonPath().getList("data.content");

        assertFalse(sales.isEmpty(),
                "Expected matching plant sales");

        for (Map<String, Object> sale : sales) {

            assertTrue(
                    sale.get("plantName").toString()
                            .toLowerCase()
                            .contains(expectedPlantName.toLowerCase()),
                    "Plant name should contain " + expectedPlantName
            );
        }

        System.out.println("Plant search verified: " + expectedPlantName);
    }

    // --------------------------------------------------
    // API 06 - DATE FILTER
    // --------------------------------------------------

    @When("I request sales from {string} to {string}")
    public void requestSalesByDateRange(String from, String to) {

        Response allSalesResponse =
                given()
                        .header("Authorization", "Bearer " + token)
                        .queryParam("size", 100)
                .when()
                        .get(M4SalesEndpoints.ADMIN_SALES);

        assertEquals(200, allSalesResponse.statusCode(),
                "Could not retrieve sales for date investigation");

        List<Map<String, Object>> allSales =
                allSalesResponse.jsonPath().getList("data.content");

        System.out.println("\nAvailable Sri Lanka sales dates:");

        for (Map<String, Object> sale : allSales) {

            Instant instant = Instant.parse(
                    sale.get("soldDate").toString());

            LocalDate date =
                    instant.atZone(SRI_LANKA_ZONE).toLocalDate();

            System.out.println(date + " - " + sale.get("plantName"));
        }

        response =
                given()
                        .header("Authorization", "Bearer " + token)
                        .queryParam("soldFrom", from)
                        .queryParam("soldTo", to)
                .when()
                        .get(M4SalesEndpoints.ADMIN_SALES);
    }

    @Then("all returned sales should belong to the Sri Lanka date {string}")
    public void verifySriLankaDate(String expectedDate) {

        assertEquals(200, response.statusCode());
        assertTrue(response.jsonPath().getBoolean("success"));

        List<Map<String, Object>> sales =
                response.jsonPath().getList("data.content");

        assertFalse(sales.isEmpty(),
                "Date filter should return matching sales");

        LocalDate expected = LocalDate.parse(expectedDate);

        for (Map<String, Object> sale : sales) {

            Instant instant = Instant.parse(
                    sale.get("soldDate").toString());

            LocalDate sriLankaDate =
                    instant.atZone(SRI_LANKA_ZONE).toLocalDate();

            assertEquals(expected, sriLankaDate,
                    "Sale should belong to the requested Sri Lanka date");
        }

        System.out.println("Sri Lanka date filter verified.");
        System.out.println("Matching records: " + sales.size());
    }

    // --------------------------------------------------
    // API 07 - REVERSED DATE RANGE
    // --------------------------------------------------

    @Then("the API should reject the request with status {int} and message {string}")
    public void verifyErrorResponse(int expectedStatus, String expectedMessage) {

        assertEquals(expectedStatus, response.statusCode());
        assertFalse(response.jsonPath().getBoolean("success"));

        assertEquals(
                expectedMessage,
                response.jsonPath().getString("message")
        );
    }

    // --------------------------------------------------
    // API 08 - SORT BY TOTAL PRICE
    // --------------------------------------------------

    @When("I request sales sorted by total price descending")
    public void requestSalesByTotalPrice() {

        response =
                given()
                        .header("Authorization", "Bearer " + token)
                        .queryParam("sortBy", "totalPrice")
                        .queryParam("sortDir", "desc")
                        .queryParam("size", 100)
                .when()
                        .get(M4SalesEndpoints.ADMIN_SALES);
    }

    @Then("the sales should be sorted by total price descending")
    public void verifyTotalPriceSorting() {

        assertEquals(200, response.statusCode());

        List<Map<String, Object>> sales =
                response.jsonPath().getList("data.content");

        for (int i = 0; i < sales.size() - 1; i++) {

            double current = Double.parseDouble(
                    sales.get(i).get("totalPrice").toString());

            double next = Double.parseDouble(
                    sales.get(i + 1).get("totalPrice").toString());

            assertTrue(current >= next,
                    "Total price should be sorted descending");
        }

        System.out.println("Total price descending sort verified.");
    }

    // --------------------------------------------------
    // API 09 - ALLOWED SORT FIELDS
    // --------------------------------------------------

    @When("I request sales using every supported sort field")
    public void requestEverySupportedSortField() {

        String[] sortFields = {
                "soldDate",
                "plantName",
                "quantity",
                "totalPrice"
        };

        for (String field : sortFields) {

            response =
                    given()
                            .header("Authorization", "Bearer " + token)
                            .queryParam("sortBy", field)
                            .queryParam("sortDir", "asc")
                    .when()
                            .get(M4SalesEndpoints.ADMIN_SALES);

            assertEquals(200, response.statusCode(),
                    "Sort field should be accepted: " + field);

            assertTrue(response.jsonPath().getBoolean("success"));

            System.out.println("Accepted sort field: " + field);
        }
    }

    @Then("every sort field request should be successful")
    public void verifyEverySortFieldRequest() {

        assertEquals(200, response.statusCode());
        assertTrue(response.jsonPath().getBoolean("success"));
    }

    // --------------------------------------------------
    // API 10 - INVALID PAGE
    // --------------------------------------------------

    @When("I request admin sales with page number {int}")
    public void requestSalesWithInvalidPage(int page) {

        response =
                given()
                        .header("Authorization", "Bearer " + token)
                        .queryParam("page", page)
                .when()
                        .get(M4SalesEndpoints.ADMIN_SALES);
    }

    // --------------------------------------------------
    // API 11 - INVALID PAGE SIZE
    // --------------------------------------------------

    @When("I request admin sales with page size {int}")
    public void requestSalesWithInvalidSize(int size) {

        response =
                given()
                        .header("Authorization", "Bearer " + token)
                        .queryParam("size", size)
                .when()
                        .get(M4SalesEndpoints.ADMIN_SALES);
    }

    // --------------------------------------------------
    // API 12 - CREATE SALE
    // --------------------------------------------------

    @When("I create a temporary sale using plant ID {int} and quantity {int}")
    public void createTemporarySale(int plantId, int quantity) {

        temporarySaleId = 0;
        expectedPlantId = plantId;

        response =
                given()
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .body("""
                                {
                                  "plantId": %d,
                                  "quantity": %d
                                }
                                """.formatted(plantId, quantity))
                .when()
                        .post(M4SalesEndpoints.ADMIN_SALES);

        System.out.println("\nAPI 12 status: " + response.statusCode());
        System.out.println("API 12 response: " + response.asString());

        if (response.statusCode() == 201) {
            temporarySaleId =
                    response.jsonPath().getInt("data.id");
        }
    }

    @Then("the sale should be created successfully and its details should be correct")
    public void verifyCreatedSale() {

        try {

            assertEquals(201, response.statusCode());
            assertTrue(response.jsonPath().getBoolean("success"));

            assertTrue(temporarySaleId > 0,
                    "Created sale should have a valid ID");

            assertEquals(
                    expectedPlantId,
                    response.jsonPath().getInt("data.plantId")
            );

            assertEquals(1, response.jsonPath().getInt("data.quantity"));

            assertEquals(
                    "Admin",
                    response.jsonPath().getString("data.customer")
            );

            double unitPrice =
                    response.jsonPath().getDouble("data.unitPrice");

            double totalPrice =
                    response.jsonPath().getDouble("data.totalPrice");

            assertEquals(unitPrice, totalPrice, 0.01);

            System.out.println("M4_API_12 sale created successfully.");

        } finally {

            if (temporarySaleId > 0) {
                deleteSaleForCleanup(temporarySaleId);
                temporarySaleId = 0;
            }
        }
    }

    // --------------------------------------------------
    // API 13 - OUT OF STOCK
    // --------------------------------------------------

    @When("I try to sell plant ID {int} with quantity {int}")
    public void tryToSellOutOfStockPlant(int plantId, int quantity) {

        response =
                given()
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .body("""
                                {
                                  "plantId": %d,
                                  "quantity": %d
                                }
                                """.formatted(plantId, quantity))
                .when()
                        .post(M4SalesEndpoints.ADMIN_SALES);

        System.out.println("\nAPI 13 status: " + response.statusCode());
        System.out.println("API 13 response: " + response.asString());
    }

    @Then("the API should reject the sale because the plant is out of stock")
    public void verifyOutOfStockError() {

        assertEquals(409, response.statusCode());
        assertFalse(response.jsonPath().getBoolean("success"));

        assertEquals(
                "This plant is out of stock",
                response.jsonPath().getString("message")
        );

        System.out.println("Out-of-stock validation verified.");
    }

    // --------------------------------------------------
    // API 14 - NONEXISTENT PLANT
    // --------------------------------------------------

    @When("I try to sell nonexistent plant ID {int}")
    public void tryToSellNonexistentPlant(int plantId) {

        response =
                given()
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .body("""
                                {
                                  "plantId": %d,
                                  "quantity": 1
                                }
                                """.formatted(plantId))
                .when()
                        .post(M4SalesEndpoints.ADMIN_SALES);

        System.out.println("\nAPI 14 status: " + response.statusCode());
        System.out.println("API 14 response: " + response.asString());
    }

    @Then("the API should reject the sale because the plant was not found")
    public void verifyPlantNotFound() {

        assertEquals(400, response.statusCode());
        assertFalse(response.jsonPath().getBoolean("success"));

        String responseBody = response.asString();

        assertTrue(
                responseBody.toLowerCase().contains("plant not found"),
                "Response should indicate that the plant was not found"
        );

        System.out.println("Nonexistent plant validation verified.");
    }

    // --------------------------------------------------
    // API 15 - DELETE TEMPORARY SALE
    // --------------------------------------------------

    @When("I create and delete a temporary sale")
    public void createAndDeleteTemporarySale() {

        temporarySaleId = 0;

        Response createResponse =
                given()
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .body("""
                                {
                                  "plantId": 11,
                                  "quantity": 1
                                }
                                """)
                .when()
                        .post(M4SalesEndpoints.ADMIN_SALES);

        System.out.println("\nAPI 15 create status: "
                + createResponse.statusCode());

        System.out.println("API 15 create response: "
                + createResponse.asString());

        assertEquals(201, createResponse.statusCode(),
                "Temporary sale creation failed: "
                        + createResponse.asString());

        temporarySaleId =
                createResponse.jsonPath().getInt("data.id");

        assertTrue(temporarySaleId > 0);

        response =
                given()
                        .header("Authorization", "Bearer " + token)
                        .pathParam("id", temporarySaleId)
                .when()
                        .delete(M4SalesEndpoints.ADMIN_SALE_BY_ID);

        System.out.println("API 15 delete status: "
                + response.statusCode());

        System.out.println("API 15 delete response: "
                + response.asString());
    }

    @Then("the temporary sale should be deleted successfully")
    public void verifyTemporarySaleDeleted() {

        assertEquals(200, response.statusCode());
        assertTrue(response.jsonPath().getBoolean("success"));

        assertEquals(
                "Sale deleted successfully",
                response.jsonPath().getString("message")
        );

        temporarySaleId = 0;

        System.out.println("M4_API_15 temporary sale deleted successfully.");
    }

    // --------------------------------------------------
    // CLEANUP HELPER
    // --------------------------------------------------

    private void deleteSaleForCleanup(int saleId) {

        Response cleanupResponse =
                given()
                        .header("Authorization", "Bearer " + token)
                        .pathParam("id", saleId)
                .when()
                        .delete(M4SalesEndpoints.ADMIN_SALE_BY_ID);

        assertEquals(200, cleanupResponse.statusCode(),
                "Temporary test sale cleanup should succeed");
    }
}
