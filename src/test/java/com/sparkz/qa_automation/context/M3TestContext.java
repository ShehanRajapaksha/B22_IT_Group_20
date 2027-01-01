package com.sparkz.qa_automation.context;

import io.cucumber.spring.ScenarioScope;
import io.restassured.response.Response;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Scenario-scoped context dedicated to Member 3 (Admin Plant Management) scenarios.
 * Kept separate from M1's TestContext so branches merge cleanly with zero conflicts.
 */
@Component
@ScenarioScope
public class M3TestContext {

    private String adminToken;
    private Response response;
    private Response followUpResponse;

    private Long mainCategoryId;
    private Long subCategoryId;
    private Long secondSubCategoryId;
    private Long targetPlantId;
    private String targetPlantName;
    private Integer initialPlantCount;

    private final List<Long> createdPlantIds = new ArrayList<>();
    private final List<String> cleanupPlantNames = new ArrayList<>();
    private final List<Long> createdSaleIds = new ArrayList<>();
    private final Map<Long, PlantSnapshot> originalPlantSnapshots = new LinkedHashMap<>();

    private String originalPriceText;
    private String originalQuantityText;
    private String originalCategoryValue;

    public String getAdminToken() {
        return adminToken;
    }

    public void setAdminToken(String adminToken) {
        this.adminToken = adminToken;
    }

    public Response getResponse() {
        return response;
    }

    public void setResponse(Response response) {
        this.response = response;
    }

    public Response getFollowUpResponse() {
        return followUpResponse;
    }

    public void setFollowUpResponse(Response followUpResponse) {
        this.followUpResponse = followUpResponse;
    }

    public Long getMainCategoryId() {
        return mainCategoryId;
    }

    public void setMainCategoryId(Long mainCategoryId) {
        this.mainCategoryId = mainCategoryId;
    }

    public Long getSubCategoryId() {
        return subCategoryId;
    }

    public void setSubCategoryId(Long subCategoryId) {
        this.subCategoryId = subCategoryId;
    }

    public Long getSecondSubCategoryId() {
        return secondSubCategoryId;
    }

    public void setSecondSubCategoryId(Long secondSubCategoryId) {
        this.secondSubCategoryId = secondSubCategoryId;
    }

    public Long getTargetPlantId() {
        return targetPlantId;
    }

    public void setTargetPlantId(Long targetPlantId) {
        this.targetPlantId = targetPlantId;
    }

    public String getTargetPlantName() {
        return targetPlantName;
    }

    public void setTargetPlantName(String targetPlantName) {
        this.targetPlantName = targetPlantName;
    }

    public Integer getInitialPlantCount() {
        return initialPlantCount;
    }

    public void setInitialPlantCount(Integer initialPlantCount) {
        this.initialPlantCount = initialPlantCount;
    }

    public List<Long> getCreatedPlantIds() {
        return createdPlantIds;
    }

    public List<String> getCleanupPlantNames() {
        return cleanupPlantNames;
    }

    public List<Long> getCreatedSaleIds() {
        return createdSaleIds;
    }

    public Map<Long, PlantSnapshot> getOriginalPlantSnapshots() {
        return originalPlantSnapshots;
    }

    public String getOriginalPriceText() {
        return originalPriceText;
    }

    public void setOriginalPriceText(String originalPriceText) {
        this.originalPriceText = originalPriceText;
    }

    public String getOriginalQuantityText() {
        return originalQuantityText;
    }

    public void setOriginalQuantityText(String originalQuantityText) {
        this.originalQuantityText = originalQuantityText;
    }

    public String getOriginalCategoryValue() {
        return originalCategoryValue;
    }

    public void setOriginalCategoryValue(String originalCategoryValue) {
        this.originalCategoryValue = originalCategoryValue;
    }

    public record PlantSnapshot(long id, String name, long categoryId, BigDecimal price, int quantity) {
    }
}
