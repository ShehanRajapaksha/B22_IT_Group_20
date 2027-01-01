@M6 @api
Feature: M6 - Client Public Plant Catalog, Plant Details, Buy Plant, and My Purchases (API)
  Verify public catalog paging, search, literal wildcards, category filtering, sorting,
  stock visibility rules, purchase creation/validation, per-client isolation, and admin sale deletion.

  @M6_API_01
  Scenario: M6_API_01 - Catalog default list is public, 12 per page, name ascending
    When M6 Guest sends GET "/api/client/public/plants" with no query parameters
    Then the M6 API response status should be 200
    And the M6 API response boolean "success" should be true
    And the M6 API response string "message" should be "Plants retrieved successfully"
    And the M6 API response integer "data.page" should be 1
    And the M6 API response integer "data.size" should be 12
    And the M6 catalog content should be sorted by name ascending
    And every M6 catalog item should expose public catalog fields without raw quantity

  @M6_API_02
  Scenario: M6_API_02 - Catalog search is a partial case-insensitive name match
    When M6 Guest searches public plants with query "SNAKE" and saves as "snakeSearch"
    And M6 Guest searches public plants with query "aloe" and saves as "aloeSearch"
    Then the saved M6 response "snakeSearch" should succeed with message "Plants retrieved successfully" and contain only plant "Snake Plant"
    And the saved M6 response "aloeSearch" should succeed with message "Plants retrieved successfully"
    And the saved M6 response "aloeSearch" should contain plants matching "aloe" and exclude "Snake Plant", "Boston Fern", and "Garden Rose"

  @M6_API_03
  Scenario: M6_API_03 - Catalog search treats % and _ as literal characters
    When M6 Guest searches public plants with query "%" and saves as "percentSearch"
    And M6 Guest searches public plants with query "Aloe_V" and saves as "underscoreSearch"
    And M6 Guest searches public plants with query "Aloe%V" and saves as "comboSearch"
    Then the saved M6 response "percentSearch" should succeed with message "Plants retrieved successfully" and contain only plant "Aloe 100% Pure"
    And the saved M6 response "underscoreSearch" should succeed with message "Plants retrieved successfully" and contain only plant "Aloe_Vera"
    And the saved M6 response "comboSearch" should succeed with message "Plants retrieved successfully" and contain an empty plant list

  @M6_API_04
  Scenario: M6_API_04 - Filtering by a main category includes every sub-category
    When M6 Guest filters public plants by main category "Indoor"
    Then the M6 API response status should be 200
    And the M6 API response boolean "success" should be true
    And the M6 API response string "message" should be "Plants retrieved successfully"
    And the M6 catalog content should include "Aloe Vera", "Snake Plant", and "Boston Fern"
    And the M6 catalog content should not include "Garden Rose"

  @M6_API_05
  Scenario: M6_API_05 - Catalog sorts by price descending and breaks ties by id
    When M6 Guest fetches public plants sorted by "price" direction "desc" with size 100
    Then the M6 API response status should be 200
    And the M6 API response boolean "success" should be true
    And the M6 API response string "message" should be "Plants retrieved successfully"
    And the M6 catalog content should be sorted by price descending with id ascending tie-break
    And the M6 catalog price order should place "Boston Fern", "Snake Plant", "Garden Rose", and "Aloe Vera" in descending order

  @M6_API_06
  Scenario: M6_API_06 - Plant details return the category path and do not require a token
    When M6 Guest fetches public plant details for "Aloe Vera"
    Then the M6 API response status should be 200
    And the M6 API response boolean "success" should be true
    And the M6 API response string "message" should be "Plant retrieved successfully"
    And the M6 API response string "data.name" should be "Aloe Vera"
    And the M6 API response string "data.categoryPath" should be "Indoor > Succulents"
    And the M6 API response decimal "data.price" should be "10.00"
    And the M6 plant detail response should expose stock badge fields without raw quantity

  @M6_API_07
  Scenario: M6_API_07 - Public catalog hides the stock quantity when stock is 0
    When M6 Guest fetches public plant details for "Boston Fern"
    Then the M6 API response status should be 200
    And the M6 API response boolean "success" should be true
    And the M6 API response string "message" should be "Plant retrieved successfully"
    And the M6 API response string "data.stockStatus" should be "OUT_OF_STOCK"
    And the M6 API response string "data.stockLabel" should be "Out of Stock"
    And the M6 API response boolean "data.canBuy" should be false
    And the M6 plant detail response should hide availableQuantity and contain no username

  @M6_API_08
  Scenario: M6_API_08 - Public catalog shows the exact quantity only when stock is 1 to 4
    When M6 Guest fetches public plant details for "Snake Plant"
    Then the M6 API response status should be 200
    And the M6 API response boolean "success" should be true
    And the M6 API response string "message" should be "Plant retrieved successfully"
    And the M6 API response string "data.stockStatus" should be "LOW_STOCK"
    And the M6 API response string "data.stockLabel" should be "Only 3 left"
    And the M6 API response integer "data.availableQuantity" should be 3
    And the M6 API response boolean "data.canBuy" should be true

  @M6_API_09
  Scenario: M6_API_09 - Public catalog hides the exact quantity when stock is 5 or more
    When M6 Guest fetches public plant details for "Aloe Vera"
    Then the M6 API response status should be 200
    And the M6 API response boolean "success" should be true
    And the M6 API response string "message" should be "Plant retrieved successfully"
    And the M6 API response string "data.stockStatus" should be "IN_STOCK"
    And the M6 API response string "data.stockLabel" should be "In Stock"
    And the M6 API response boolean "data.canBuy" should be true
    And the M6 plant detail response should hide availableQuantity and not expose stock count 8

  @M6_API_10
  Scenario: M6_API_10 - A valid purchase returns 201, reduces stock and stores the unit price
    Given M6 Client "user" is authenticated via API
    And M6 Admin notes current stock of plant "Aloe Vera"
    When M6 Client "user" purchases quantity 2 of plant "Aloe Vera" via API
    Then the M6 API response status should be 201
    And the M6 API response boolean "success" should be true
    And the M6 API response string "message" should be "Purchase completed successfully."
    And the M6 API response string "data.plantName" should be "Aloe Vera"
    And the M6 API response integer "data.quantity" should be 2
    And the M6 API response decimal "data.unitPrice" should be "10.00"
    And the M6 API response decimal "data.totalPrice" should be "20.00"
    And the M6 API response string "data.purchaseDate" should end with "Z"
    And the M6 stock of plant "Aloe Vera" should have decreased by 2

  @M6_API_11
  Scenario: M6_API_11 - A decimal quantity returns only the whole-number field error
    Given M6 Client "user" is authenticated via API
    And M6 Admin notes current stock of plant "Aloe Vera"
    When M6 Client "user" purchases decimal quantity 1.5 of plant "Aloe Vera" via API
    Then the M6 API response status should be 400
    And the M6 API response boolean "success" should be false
    And the M6 API response string "message" should be "Validation failed"
    And the M6 API response string "errors.quantity" should be "Quantity must be a whole number"
    And the M6 API response errors should contain only the quantity field without a stock message
    And the M6 stock of plant "Aloe Vera" should remain unchanged

  @M6_API_12
  Scenario: M6_API_12 - Quantity above current stock is rejected and stock is not reduced
    Given M6 Client "user" is authenticated via API
    And M6 Admin notes current stock of plant "Snake Plant"
    When M6 Client "user" purchases quantity 4 of plant "Snake Plant" via API
    Then the M6 API response status should be 400
    And the M6 API response boolean "success" should be false
    And the M6 API response string "message" should be "Validation failed"
    And the M6 API response string "errors.quantity" should be "Only 3 items available in stock"
    And the M6 stock of plant "Snake Plant" should remain unchanged

  @M6_API_13
  Scenario: M6_API_13 - Purchasing a plant with zero stock returns 409 and stock stays 0
    Given M6 Client "user" is authenticated via API
    And M6 Admin notes current stock of plant "Boston Fern"
    When M6 Client "user" purchases quantity 1 of plant "Boston Fern" via API
    Then the M6 API response status should be 409
    And the M6 API response boolean "success" should be false
    And the M6 API response string "message" should be "This plant is out of stock"
    And the M6 stock of plant "Boston Fern" should remain unchanged

  @M6_API_14
  Scenario: M6_API_14 - My Purchases returns only the logged-in client's own purchases
    Given M6 Client "user" has purchased quantity 1 of "Aloe Vera" via API
    And M6 Client "buyer2" has purchased quantity 1 of "Garden Rose" via API
    When M6 Client "user" fetches My Purchases via API and saves as "userPurchases"
    And M6 Client "buyer2" fetches My Purchases via API and saves as "buyer2Purchases"
    Then the saved M6 purchases response "userPurchases" should have size 10, UTC dates, include "Aloe Vera", and exclude "Garden Rose"
    And the saved M6 purchases response "buyer2Purchases" should have size 10, UTC dates, include "Garden Rose", and exclude "Aloe Vera"

  @M6_API_15
  Scenario: M6_API_15 - A purchase deleted by an Admin no longer appears in My Purchases
    Given M6 Client "user" has purchased quantity 1 of "Aloe Vera" via API and tracks the purchase ID
    And M6 Admin deletes the tracked purchase via API
    When M6 Client "user" fetches My Purchases via API
    Then the M6 API response status should be 200
    And the M6 API response boolean "success" should be true
    And the M6 API response string "message" should be "Purchases retrieved successfully"
    And the M6 purchases list should not contain the tracked purchase ID

