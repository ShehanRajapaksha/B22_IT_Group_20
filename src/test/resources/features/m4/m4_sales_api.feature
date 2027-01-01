@M4 @api
Feature: Admin Sales API

  Scenario: M4_API_01 - Retrieve sales using default parameters
    Given I am authenticated as an admin
    When I request the first page of admin sales with default parameters
    Then the sales response should satisfy the default pagination and sorting requirements

  Scenario: M4_API_02 - Filter sales by Admin customer type
    Given I am authenticated as an admin
    When I request admin sales with customer type "ADMIN"
    Then all returned sales should have customer type "ADMIN"

  Scenario: M4_API_03 - Filter sales by Client customer type
    Given I am authenticated as an admin
    When I request admin sales with customer type "CLIENT"
    Then all returned sales should have customer type "CLIENT"

  Scenario: M4_API_04 - Search sales by admin
    Given I am authenticated as an admin
    When I search admin sales for "admin"
    Then all returned sales should have customer type "ADMIN"

  Scenario: M4_API_05 - Search sales by plant name
    Given I am authenticated as an admin
    When I search admin sales for "orange"
    Then all returned sales should contain plant name "orange"

  Scenario: M4_API_06 - Filter sales by inclusive date range
    Given I am authenticated as an admin
    When I request sales from "2026-12-13" to "2026-12-13"
    Then all returned sales should belong to the Sri Lanka date "2026-12-13"

  Scenario: M4_API_07 - Reject reversed date range
    Given I am authenticated as an admin
    When I request sales from "2026-11-22" to "2026-11-21"
    Then the API should reject the request with status 400 and message "soldFrom must be on or before soldTo"

  Scenario: M4_API_08 - Sort sales by total price descending
    Given I am authenticated as an admin
    When I request sales sorted by total price descending
    Then the sales should be sorted by total price descending

  Scenario: M4_API_09 - Accept all supported sort fields
    Given I am authenticated as an admin
    When I request sales using every supported sort field
    Then every sort field request should be successful

  Scenario: M4_API_10 - Reject page number zero
    Given I am authenticated as an admin
    When I request admin sales with page number 0
    Then the API should reject the request with status 400 and message "Page must be 1 or greater"

  Scenario: M4_API_11 - Reject page size above 100
    Given I am authenticated as an admin
    When I request admin sales with page size 101
    Then the API should reject the request with status 400 and message "Size must be between 1 and 100"

  Scenario: M4_API_12 - Create a sale successfully
    Given I am authenticated as an admin
    When I create a temporary sale using plant ID 11 and quantity 1
    Then the sale should be created successfully and its details should be correct

  Scenario: M4_API_13 - Reject sale for an out-of-stock plant
    Given I am authenticated as an admin
    When I try to sell plant ID 6 with quantity 1
    Then the API should reject the sale because the plant is out of stock

  Scenario: M4_API_14 - Reject sale for a nonexistent plant
    Given I am authenticated as an admin
    When I try to sell nonexistent plant ID 99999
    Then the API should reject the sale because the plant was not found

  Scenario: M4_API_15 - Delete a sale successfully
    Given I am authenticated as an admin
    When I create and delete a temporary sale
    Then the temporary sale should be deleted successfully