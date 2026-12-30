# Member 2 demonstration

1. Open the [official combined report](Evidence/Test-Reports/Overall/cucumber-report.html) locally. Show the 30 original passes and zero skips. Find both example IDs in the [workbook mapping](docs/category-management-traceability.csv).
2. For **M2_API_14**, follow the [scenario](src/test/resources/features/category-api.feature) into [rejectDeletingParent](src/test/java/lk/ac/mrt/itqa/categoryautomation/steps/CategoryApiSteps.java). Explain the HTTP 409 response and how the test verifies that the parent and both children remain.
3. For **M2_UI_14**, follow the [scenario](src/test/resources/features/category-ui.feature) into [deleteUnused](src/test/java/lk/ac/mrt/itqa/categoryautomation/steps/CategoryUiSteps.java). Show the [Selenium dialog controls](src/test/java/lk/ac/mrt/itqa/categoryautomation/pages/CategoryPage.java) and the API checks after Cancel and Delete.
4. Explain how the [isolated database workflow](README.md) preserves the source and restores the 13-category baseline between scenarios. Use the combined command there for a live demonstration.
5. Open the [separate regression report](Evidence/Known-Defects/cucumber-report.html). Match each failure to the recorded behaviour below.

| ID | Expected | Observed |
| --- | --- | --- |
| CAT-BUG-01 | Invalid URL page size falls back to ten rows | Size 101 triggered an error alert |
| CAT-BUG-02 | Back restores the previous search | Back opened Sales |
| CAT-BUG-03 | An API page beyond the end returns HTTP 200 with empty content | Page 2147483647 returned HTTP 500 |
| CAT-BUG-04 | Reset clears the search input | Indoor remained in the field |
