package com.sparkz.qa_automation.runners;

import com.sparkz.qa_automation.api.M4SalesApiClient;
import org.junit.jupiter.api.Test;

public class M4SalesDateFilterDiagnosticTest {

    @Test
    void diagnoseSalesDateFilter() {

        M4SalesApiClient.debugDateFilter(
                "2026-12-13",
                "2026-12-13"
        );
    }
}