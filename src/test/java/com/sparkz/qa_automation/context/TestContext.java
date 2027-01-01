package com.sparkz.qa_automation.context;

import io.cucumber.spring.ScenarioScope;
import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Scenario-scoped context shared across Cucumber hooks and step definition classes.
 */
@Component
@ScenarioScope
public class TestContext {

    private String adminToken;
    private String clientToken;
    private String inactiveClientToken;
    private String tamperedToken;
    private String registrationUsername;
    private String registrationEmail;
    private String registrationPassword;

    private Response response;
    private Response guestBaselineResponse;

    private Integer initialCategoryCount;
    private Integer initialPlantQuantity;
    private Long inactiveClientId;
    private boolean reactivateInactiveClientInAfter;

    private final Map<String, Integer> dashboardCounts = new HashMap<>();
    private final Map<String, Integer> listPageCounts = new HashMap<>();
    private final List<Long> tempPlantIds = new ArrayList<>();
    private final Set<Long> collectedPlantIds = new LinkedHashSet<>();
    private Integer expectedPlantTotal;

    private WebDriver secondaryDriver;

    public String getAdminToken() {
        return adminToken;
    }

    public void setAdminToken(String adminToken) {
        this.adminToken = adminToken;
    }

    public String getClientToken() {
        return clientToken;
    }

    public void setClientToken(String clientToken) {
        this.clientToken = clientToken;
    }

    public String getInactiveClientToken() {
        return inactiveClientToken;
    }

    public void setInactiveClientToken(String inactiveClientToken) {
        this.inactiveClientToken = inactiveClientToken;
    }

    public String getTamperedToken() {
        return tamperedToken;
    }

    public void setTamperedToken(String tamperedToken) {
        this.tamperedToken = tamperedToken;
    }

    public String getRegistrationUsername() {
        return registrationUsername;
    }

    public void setRegistrationUsername(String registrationUsername) {
        this.registrationUsername = registrationUsername;
    }

    public String getRegistrationEmail() {
        return registrationEmail;
    }

    public void setRegistrationEmail(String registrationEmail) {
        this.registrationEmail = registrationEmail;
    }

    public String getRegistrationPassword() {
        return registrationPassword;
    }

    public void setRegistrationPassword(String registrationPassword) {
        this.registrationPassword = registrationPassword;
    }

    public Response getResponse() {
        return response;
    }

    public void setResponse(Response response) {
        this.response = response;
    }

    public Response getGuestBaselineResponse() {
        return guestBaselineResponse;
    }

    public void setGuestBaselineResponse(Response guestBaselineResponse) {
        this.guestBaselineResponse = guestBaselineResponse;
    }

    public Integer getInitialCategoryCount() {
        return initialCategoryCount;
    }

    public void setInitialCategoryCount(Integer initialCategoryCount) {
        this.initialCategoryCount = initialCategoryCount;
    }

    public Integer getInitialPlantQuantity() {
        return initialPlantQuantity;
    }

    public void setInitialPlantQuantity(Integer initialPlantQuantity) {
        this.initialPlantQuantity = initialPlantQuantity;
    }

    public Long getInactiveClientId() {
        return inactiveClientId;
    }

    public void setInactiveClientId(Long inactiveClientId) {
        this.inactiveClientId = inactiveClientId;
    }

    public boolean isReactivateInactiveClientInAfter() {
        return reactivateInactiveClientInAfter;
    }

    public void setReactivateInactiveClientInAfter(boolean reactivateInactiveClientInAfter) {
        this.reactivateInactiveClientInAfter = reactivateInactiveClientInAfter;
    }

    public Map<String, Integer> getDashboardCounts() {
        return dashboardCounts;
    }

    public Map<String, Integer> getListPageCounts() {
        return listPageCounts;
    }

    public WebDriver getSecondaryDriver() {
        return secondaryDriver;
    }

    public void setSecondaryDriver(WebDriver secondaryDriver) {
        this.secondaryDriver = secondaryDriver;
    }

    public List<Long> getTempPlantIds() {
        return tempPlantIds;
    }

    public Set<Long> getCollectedPlantIds() {
        return collectedPlantIds;
    }

    public Integer getExpectedPlantTotal() {
        return expectedPlantTotal;
    }

    public void setExpectedPlantTotal(Integer expectedPlantTotal) {
        this.expectedPlantTotal = expectedPlantTotal;
    }
}
