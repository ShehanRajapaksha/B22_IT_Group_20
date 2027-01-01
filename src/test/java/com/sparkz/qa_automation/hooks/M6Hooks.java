package com.sparkz.qa_automation.hooks;

import com.sparkz.qa_automation.api.M6ApiClient;
import com.sparkz.qa_automation.api.M6DataSeeder;
import com.sparkz.qa_automation.context.M6TestContext;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Cucumber lifecycle hooks scoped strictly to @M6 scenarios for data seeding,
 * purchase cleanup, and baseline plant price/stock restoration.
 */
public class M6Hooks {

    @Autowired
    private M6TestContext context;

    @Autowired
    private M6ApiClient apiClient;

    @Autowired
    private M6DataSeeder m6DataSeeder;

    @Before(value = "@M6", order = 0)
    public void ensureM6BaselineData() {
        m6DataSeeder.ensureSeeded();
        m6DataSeeder.restoreBaselinePlants();
    }

    @After(value = "@M6", order = 1)
    public void cleanupM6ScenarioArtifacts() {
        try {
            if (!context.getCreatedSaleIds().isEmpty()) {
                String adminToken = context.getAdminToken() != null
                        ? context.getAdminToken()
                        : apiClient.loginAsAdmin();
                for (Long saleId : context.getCreatedSaleIds()) {
                    try {
                        apiClient.deleteAdminSale(adminToken, saleId);
                    } catch (Exception ignored) {
                        // Best-effort cleanup if the scenario already deleted the sale.
                    }
                }
            }
            if (context.isRestoreBaselinePlantsAfterScenario() || !context.getCreatedSaleIds().isEmpty()) {
                m6DataSeeder.restoreBaselinePlants();
            }
        } catch (Exception ignored) {
            // Keep cleanup best-effort so assertion failures are never masked.
        } finally {
            context.getCreatedSaleIds().clear();
            context.setRestoreBaselinePlantsAfterScenario(false);
        }
    }
}

