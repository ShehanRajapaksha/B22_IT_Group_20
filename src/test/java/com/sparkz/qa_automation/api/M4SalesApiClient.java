
package com.sparkz.qa_automation.api;

import com.sparkz.qa_automation.config.TestConfig;
import com.sparkz.qa_automation.api.endpoints.M4SalesEndpoints;
import io.restassured.response.Response;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;

public class M4SalesApiClient {

    private static final String BASE_URL = TestConfig.getBaseUrl();

    private static String token;

    // =========================================================
    // ADMIN LOGIN
    // =========================================================

    private static void loginAsAdmin() {

        Response response = given()
                .contentType("application/json")
                .body(Map.of(
                        "username", TestConfig.getAdminUsername(),
                        "password", TestConfig.getAdminPassword()
                ))
                .post(BASE_URL + M4SalesEndpoints.ADMIN_LOGIN);

        response.then().statusCode(200);

        token = response.jsonPath().getString("data.token");

        if (token == null || token.isBlank()) {
            throw new AssertionError(
                    "Admin API token was not received."
            );
        }
    }

    private static void ensureLogin() {

        if (token == null || token.isBlank()) {
            loginAsAdmin();
        }
    }

    // =========================================================
    // AUTHENTICATED REQUEST
    // =========================================================

    private static Response authenticatedGet(String path) {

        ensureLogin();

        return given()
                .header("Authorization", "Bearer " + token)
                .get(BASE_URL + path);
    }

    // =========================================================
    // GET SALES
    // =========================================================

    public static List<Map<String, Object>> getSales(
            Map<String, Object> parameters) {

        ensureLogin();

        Response response = given()
                .header("Authorization", "Bearer " + token)
                .queryParams(parameters)
                .get(BASE_URL + M4SalesEndpoints.ADMIN_SALES);

        response.then().statusCode(200);

        List<Map<String, Object>> result =
                response.jsonPath().getList("data.content");

        return result == null ? new ArrayList<>() : result;
    }

    // =========================================================
    // GET FIRST PAGE
    // =========================================================

    public static List<Map<String, Object>> getFirstPageSales() {

        Map<String, Object> params = new HashMap<>();

        params.put("page", 1);
        params.put("size", 10);

        return getSales(params);
    }

    // =========================================================
    // FILTER BY CUSTOMER TYPE
    // =========================================================

    public static List<Map<String, Object>> getSalesByCustomerType(
            String customerType) {

        Map<String, Object> params = new HashMap<>();

        params.put("customerType", customerType);
        params.put("page", 1);
        params.put("size", 10);

        return getSales(params);
    }

    // =========================================================
    // SEARCH SALES
    // =========================================================

    public static List<Map<String, Object>> getSalesBySearch(
            String searchText) {

        Map<String, Object> params = new HashMap<>();

        params.put("search", searchText);
        params.put("page", 1);
        params.put("size", 10);

        return getSales(params);
    }

    // =========================================================
    // GET ALL SALES
    // =========================================================

    public static List<Map<String, Object>> getAllSales() {

        List<Map<String, Object>> all = new ArrayList<>();

        int page = 1;
        int totalPages;

        do {

            ensureLogin();

            Response response = given()
                    .header("Authorization", "Bearer " + token)
                    .queryParam("page", page)
                    .queryParam("size", 100)
                    .get(BASE_URL + M4SalesEndpoints.ADMIN_SALES);

            response.then().statusCode(200);

            List<Map<String, Object>> content =
                    response.jsonPath().getList("data.content");

            if (content != null) {
                all.addAll(content);
            }

            Integer pages =
                    response.jsonPath().getInt("data.totalPages");

            totalPages = pages == null || pages < 1 ? 1 : pages;

            page++;

        } while (page <= totalPages);

        return all;
    }

    // =========================================================
    // GET IN-STOCK PLANTS
    // =========================================================

    public static List<Map<String, Object>> getInStockPlants() {

        Response response =
                authenticatedGet(M4SalesEndpoints.ADMIN_IN_STOCK_PLANTS);

        response.then().statusCode(200);

        List<Map<String, Object>> plants =
                response.jsonPath().getList("data");

        return plants == null ? new ArrayList<>() : plants;
    }

    // =========================================================
    // GET PLANT BY ID
    // =========================================================

    public static Map<String, Object> getPlantById(int plantId) {

        for (Map<String, Object> plant : getInStockPlants()) {

            if (String.valueOf(plant.get("id"))
                    .equals(String.valueOf(plantId))) {

                return plant;
            }
        }

        throw new AssertionError(
                "Plant not found in the in-stock endpoint: " + plantId
        );
    }

    // =========================================================
    // CREATE SALE
    // =========================================================

    public static Map<String, Object> createSale(
            int plantId,
            int quantity) {

        ensureLogin();

        Response response = given()
                .header("Authorization", "Bearer " + token)
                .contentType("application/json")
                .body(
                        "{\"plantId\":" + plantId
                                + ",\"quantity\":" + quantity + "}"
                )
                .post(BASE_URL + M4SalesEndpoints.ADMIN_SALES);

        if (response.statusCode() != 200
                && response.statusCode() != 201) {

            throw new AssertionError(
                    "Sale creation failed. HTTP status: "
                            + response.statusCode()
                            + " Response: " + response.asString()
            );
        }

        Map<String, Object> sale =
                response.jsonPath().getMap("data");

        if (sale == null) {
            throw new AssertionError(
                    "Sale was not returned by the API."
            );
        }

        return sale;
    }

    // =========================================================
    // DELETE SALE
    // =========================================================

    public static void deleteSale(int saleId) {

        ensureLogin();

        Response response = given()
                .header("Authorization", "Bearer " + token)
                .pathParam("id", saleId)
                .delete(BASE_URL + M4SalesEndpoints.ADMIN_SALE_BY_ID);

        if (response.statusCode() != 200
                && response.statusCode() != 204) {

            throw new AssertionError(
                    "Sale deletion failed. HTTP status: "
                            + response.statusCode()
                            + " Response: " + response.asString()
            );
        }
    }

    // =========================================================
    // GET STOCK
    // =========================================================

    public static int getStock(int plantId) {

        Map<String, Object> plant = getPlantById(plantId);

        return Integer.parseInt(
                String.valueOf(plant.get("quantity"))
        );
    }

    // =========================================================
    // DATE FILTER DIAGNOSTIC
    // =========================================================

    public static void debugDateFilter(
            String soldFrom,
            String soldTo) {

        ensureLogin();

        Response allResponse = given()
                .header("Authorization", "Bearer " + token)
                .queryParam("page", 1)
                .queryParam("size", 100)
                .get(BASE_URL + M4SalesEndpoints.ADMIN_SALES);

        allResponse.then().statusCode(200);

        Response filteredResponse = given()
                .header("Authorization", "Bearer " + token)
                .queryParam("soldFrom", soldFrom)
                .queryParam("soldTo", soldTo)
                .queryParam("page", 1)
                .queryParam("size", 100)
                .get(BASE_URL + M4SalesEndpoints.ADMIN_SALES);

        filteredResponse.then().statusCode(200);

        List<Map<String, Object>> allSales =
                allResponse.jsonPath().getList("data.content");

        List<Map<String, Object>> filteredSales =
                filteredResponse.jsonPath().getList("data.content");

        Integer allTotal =
                allResponse.jsonPath().getInt("data.totalElements");

        Integer filteredTotal =
                filteredResponse.jsonPath().getInt("data.totalElements");

        System.out.println("\n========== DATE FILTER DIAGNOSTIC ==========");

        System.out.println("Date range: "
                + soldFrom + " to " + soldTo);

        System.out.println("\nALL SALES");

        System.out.println("Total elements: " + allTotal);

        System.out.println("Returned records: "
                + (allSales == null ? 0 : allSales.size()));

        System.out.println("\nFILTERED SALES");

        System.out.println("Total elements: " + filteredTotal);

        System.out.println("Returned records: "
                + (filteredSales == null ? 0 : filteredSales.size()));

        System.out.println("\nFILTERED SALE DETAILS");

        if (filteredSales != null) {

            for (Map<String, Object> sale : filteredSales) {

                System.out.println(
                        "ID: " + sale.get("id")
                                + " | Sold date: " + sale.get("soldDate")
                                + " | Plant: " + sale.get("plantName")
                );
            }
        }

        System.out.println("============================================\n");
    }

    // =========================================================
    // BASE URL
    // =========================================================

    public static String getBaseUrl() {
        return BASE_URL;
    }
}
