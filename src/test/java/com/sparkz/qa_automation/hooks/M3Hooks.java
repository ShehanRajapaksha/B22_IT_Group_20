package com.sparkz.qa_automation.hooks;

import com.sparkz.qa_automation.api.M3ApiHelper;
import com.sparkz.qa_automation.api.endpoints.M3Endpoints;
import com.sparkz.qa_automation.context.M3TestContext;
import com.sparkz.qa_automation.context.M3TestContext.PlantSnapshot;
import io.cucumber.java.After;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Cleanup hooks scoped strictly to Member 3 (@M3) scenarios.
 * WebDriver lifecycle is reused from the shared Hooks class for @ui scenarios.
 */
public class M3Hooks {

    @Autowired
    private M3TestContext m3Context;

    @Autowired
    private M3ApiHelper m3Api;

    @After(value = "@M3", order = 10)
    public void cleanupMember3TestData() {
        boolean hasWork = !m3Context.getCreatedSaleIds().isEmpty()
                || !m3Context.getCreatedPlantIds().isEmpty()
                || !m3Context.getCleanupPlantNames().isEmpty()
                || !m3Context.getOriginalPlantSnapshots().isEmpty();
        if (!hasWork) {
            return;
        }

        try {
            String token = m3Context.getAdminToken() != null
                    ? m3Context.getAdminToken()
                    : m3Api.loginAsAdmin();

            for (Long saleId : m3Context.getCreatedSaleIds()) {
                try {
                    m3Api.deleteById(M3Endpoints.ADMIN_SALE_BY_ID, saleId, token);
                } catch (Exception ignored) {
                }
            }

            for (Long plantId : m3Context.getCreatedPlantIds()) {
                try {
                    m3Api.deleteById(M3Endpoints.ADMIN_PLANT_BY_ID, plantId, token);
                } catch (Exception ignored) {
                }
            }

            for (String plantName : m3Context.getCleanupPlantNames()) {
                try {
                    m3Api.deletePlantIfExistsByName(token, plantName);
                } catch (Exception ignored) {
                }
            }

            for (PlantSnapshot snapshot : m3Context.getOriginalPlantSnapshots().values()) {
                try {
                    m3Api.restorePlant(token, snapshot);
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
            // Keep cleanup best-effort so original test assertion failure is not masked.
        } finally {
            m3Context.getCreatedSaleIds().clear();
            m3Context.getCreatedPlantIds().clear();
            m3Context.getCleanupPlantNames().clear();
            m3Context.getOriginalPlantSnapshots().clear();
        }
    }
}
