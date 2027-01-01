package com.sparkz.qa_automation.context;

import io.cucumber.spring.ScenarioScope;
import io.restassured.response.Response;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Scenario-scoped state container for Module 6 (M6) API and UI tests.
 */
@Component
@ScenarioScope
public class M6TestContext {

    private String adminToken;
    private String clientToken;
    private String buyer2Token;

    private Response response;
    private Response secondaryResponse;
    private final Map<String, Response> namedResponses = new HashMap<>();

    private Integer initialStock;
    private Long trackedPlantId;
    private Long trackedPurchaseId;
    private final List<Long> createdSaleIds = new ArrayList<>();
    private boolean restoreBaselinePlantsAfterScenario;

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

    public String getBuyer2Token() {
        return buyer2Token;
    }

    public void setBuyer2Token(String buyer2Token) {
        this.buyer2Token = buyer2Token;
    }

    public Response getResponse() {
        return response;
    }

    public void setResponse(Response response) {
        this.response = response;
    }

    public Response getSecondaryResponse() {
        return secondaryResponse;
    }

    public void setSecondaryResponse(Response secondaryResponse) {
        this.secondaryResponse = secondaryResponse;
    }

    public Map<String, Response> getNamedResponses() {
        return namedResponses;
    }

    public Integer getInitialStock() {
        return initialStock;
    }

    public void setInitialStock(Integer initialStock) {
        this.initialStock = initialStock;
    }

    public Long getTrackedPlantId() {
        return trackedPlantId;
    }

    public void setTrackedPlantId(Long trackedPlantId) {
        this.trackedPlantId = trackedPlantId;
    }

    public Long getTrackedPurchaseId() {
        return trackedPurchaseId;
    }

    public void setTrackedPurchaseId(Long trackedPurchaseId) {
        this.trackedPurchaseId = trackedPurchaseId;
    }

    public List<Long> getCreatedSaleIds() {
        return createdSaleIds;
    }

    public void trackCreatedSale(Long saleId) {
        if (saleId != null && !createdSaleIds.contains(saleId)) {
            createdSaleIds.add(saleId);
        }
    }

    public boolean isRestoreBaselinePlantsAfterScenario() {
        return restoreBaselinePlantsAfterScenario;
    }

    public void setRestoreBaselinePlantsAfterScenario(boolean restoreBaselinePlantsAfterScenario) {
        this.restoreBaselinePlantsAfterScenario = restoreBaselinePlantsAfterScenario;
    }
}

