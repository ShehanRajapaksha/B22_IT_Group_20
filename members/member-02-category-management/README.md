# Admin Category Management

University of Moratuwa · IS4600 IT Quality Assurance · Group 20, Member 2  
Thabrew K.S.D. (225131M)

This independent Maven project uses Cucumber for scenarios, Selenium for browser actions, REST Assured for API checks and fixtures, and JUnit 4 with Maven Surefire for execution.

## Verified original cases

| Suite | Passed | Failed | Skipped | Official reports |
| --- | ---: | ---: | ---: | --- |
| Combined | 30 | 0 | 0 | [HTML](Evidence/Test-Reports/Overall/cucumber-report.html) · [JSON](Evidence/Test-Reports/Overall/cucumber.json) · [XML](Evidence/Test-Reports/Overall/cucumber.xml) |
| API | 15 | 0 | 0 | [HTML](Evidence/Test-Reports/API/cucumber-report.html) · [JSON](Evidence/Test-Reports/API/cucumber.json) · [XML](Evidence/Test-Reports/API/cucumber.xml) |
| UI | 15 | 0 | 0 | [HTML](Evidence/Test-Reports/UI/cucumber-report.html) · [JSON](Evidence/Test-Reports/UI/cucumber.json) · [XML](Evidence/Test-Reports/UI/cucumber.xml) |

The combined and split runs cover the same 30 cases. Open downloaded HTML files locally. The [traceability CSV](docs/category-management-traceability.csv) records the steps, data and expected results from the [original workbook](https://docs.google.com/spreadsheets/d/1wBmvjITK7HLF1UbFmyDYYtV0I1gSFdpS/edit?gid=1630367113). Expectations follow QA Training App SRS v2.2.

| [API scenarios](src/test/resources/features/category-api.feature) | Behaviour | [UI scenarios](src/test/resources/features/category-ui.feature) | Behaviour |
| --- | --- | --- | --- |
| M2_API_01 | Default pagination and ID order | M2_UI_01 | Two pages in ID order |
| M2_API_02 | Trim the name before validation | M2_UI_02 | Mixed-case partial search |
| M2_API_03 | Same name under different parents | M2_UI_03 | Filter by parent |
| M2_API_04 | Reject missing parent ID | M2_UI_04 | Sort by parent in both directions |
| M2_API_05 | Reject self-parenting | M2_UI_05 | Empty search message |
| M2_API_06 | Create a three-character name | M2_UI_06 | Trim a new root name |
| M2_API_07 | Create a child category | M2_UI_07 | Add a child under Indoor |
| M2_API_08 | Reject omitted name | M2_UI_08 | Required name error |
| M2_API_09 | Reject two-character name | M2_UI_09 | Reject eleven-character name |
| M2_API_10 | Block promotion of a child with plants | M2_UI_10 | Reject case-insensitive duplicate |
| M2_API_11 | Reject same-parent duplicate ignoring case | M2_UI_11 | Exclude self and children from parent options |
| M2_API_12 | Reject a third level | M2_UI_12 | Rename the same record |
| M2_API_13 | Block moving a root with children | M2_UI_13 | Keep a child with plants under its parent |
| M2_API_14 | Block deletion with two children | M2_UI_14 | Cancel then confirm deletion |
| M2_API_15 | Delete an unused category | M2_UI_15 | Block deletion with one plant |

## Reproduce the original results

**Run sequentially in an isolated Member 2 environment.** Use Windows PowerShell, JDK 21 and Maven 3.9.16 on PATH, MySQL 8.0 server and client tools, Chrome and a matching ChromeDriver. Supply the same QA Training App build as qa-training-app.jar and its private application.yml with the deployment's original YAML layout, local datasource and Admin settings. Keep the deployment and driver outside the checkout.

The [preparation script](scripts/Invoke-WorkbookQa.ps1) requires the approved Member 2 source at localhost:3306/qa_training_app. Verify ownership first. A fresh installation or another member's database cannot substitute for the approved 17-category snapshot. Reserve loopback ports 13306 for temporary MySQL and 18080 for the temporary app, including on any future Jenkins agent. Do not overlap builds on these services.

1. The script dumps the source, restores it into a private MySQL instance and compares dump fingerprints. It retains private backups and database files under the current account's Local AppData.
2. On the restored copy only, it checks record identities and dependencies before excluding IDs 16, 17, 18 and 22. The prepared baseline has 13 categories, Indoor children 8 and 10, and one plant assigned to category 8. The exclusions free the fixed names and restore the required child set.
3. The dedicated app runs with migrations disabled. Scenarios create their own records and temporarily rename restored records where workbook preconditions conflict. Teardown removes fixtures and reverses temporary renames. Concurrent writers would invalidate counts and name checks.
4. The script compares category, plant and sales rows after each suite, stops the temporary processes and rechecks the source dump fingerprint.

From this module's root, replace the three paths with the approved local locations. Run either command after defining the parameters.

~~~powershell
$qa = @{
    Deployment   = 'C:\QA\Member02\deployment'
    MySqlHome    = 'C:\Program Files\MySQL\MySQL Server 8.0'
    ChromeDriver = 'C:\QA\tools\chromedriver.exe'
}

# Combined original run
.\scripts\Invoke-WorkbookQa.ps1 @qa

# Separate API and UI runs, in sequence
.\scripts\Invoke-WorkbookQa.ps1 @qa -SplitSuites
~~~

The script reads credentials from the private deployment and manages APP_BASE_URL, ADMIN_USERNAME, ADMIN_PASSWORD, WORKBOOK_BASELINE, MYSQL_PWD, SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME, SPRING_DATASOURCE_PASSWORD and APP_JWT_SECRET for the run. Do not commit their values or set workbook mode manually.

Check the new results under target/workbook-qa/ in the timestamped run directory. Split runs have API and UI subdirectories. Confirm the expected IDs, zero skips, failures and errors, and the database verification record. Maven success alone can include skips. The latest Maven reports in target/ are overwritten on the next run. Keep the historical Evidence directory unchanged.

## Supplemental checks

**Plain `mvn test` discovers 35 scenarios**, including the four known defects and [SMOKE_01](src/test/resources/features/smoke.feature). Use the preparation script above for the original 30. Direct Maven execution bypasses baseline preparation and defaults to localhost:8080. Authenticated tests can modify data through that app.

The [regression feature](src/test/resources/features/category-regressions.feature) reproduced CAT-BUG-01 through CAT-BUG-04 separately. See the [regression HTML](Evidence/Known-Defects/cucumber-report.html), [JSON](Evidence/Known-Defects/cucumber.json), [XML](Evidence/Known-Defects/cucumber.xml) and [Maven log](Evidence/Known-Defects/maven.log).

For a separate regression run, start an isolated Member 2 app and database and set APP_BASE_URL, ADMIN_USERNAME and ADMIN_PASSWORD in the local process. The preparation script stops its own app on exit. The smoke check needs only the intended endpoint.

~~~powershell
mvn test "-Dcucumber.filter.tags=@smoke"
mvn test "-Dcucumber.filter.tags=@regression"
~~~

See the [demo guide](DEMO_GUIDE.md) for the walkthrough.
