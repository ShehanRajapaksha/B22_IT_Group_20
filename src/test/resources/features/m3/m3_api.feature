@M3 @api
Feature: M3 - Admin Plant Management (API)
  Verify Admin Plants REST API CRUD, validations, filtering, sorting, paging limits,
  and deletion restrictions.

  @M3_API_01
  Scenario: M3_API_01 - Create plant with valid data
    Given an Admin bearer token is ready for plant API tests
    And sub-category "Succulent" ID is resolved for plant API tests
    And a unique plant name with prefix "Money Plant" is prepared for cleanup
    When I send a POST request to "/api/admin/plants" with prepared name, Succulent category, numeric price 12.5, and quantity 10
    Then the plant API status code should be 201
    And the plant API field "success" should be true
    And the plant API field "message" should be "Plant created successfully"
    And the plant API decimal field "data.price" should be "12.50"
    And the plant API integer field "data.quantity" should be 10

  @M3_API_02
  Scenario: M3_API_02 - Create plant with blank name
    Given an Admin bearer token is ready for plant API tests
    And sub-category "Succulent" ID is resolved for plant API tests
    When I send a POST request to "/api/admin/plants" with name "   ", Succulent category, numeric price 10, and quantity 5
    Then the plant API status code should be 400
    And the plant API field "success" should be false
    And the plant API field "message" should be "Validation failed"
    And the plant API field "errors.name" should be "Plant name is required"

  @M3_API_03
  Scenario: M3_API_03 - Create plant with duplicate name in different case
    Given an Admin bearer token is ready for plant API tests
    And baseline plant "Aloe Vera" and sub-category "Succulent" exist for plant API tests
    And I record the current total plant count via API
    When I send a POST request to "/api/admin/plants" with name "aloe vera", Succulent category, numeric price 10, and quantity 5
    Then the plant API status code should be 409
    And the plant API field "success" should be false
    And the plant API field "message" should be "Validation failed"
    And the plant API field "errors.name" should be "Plant name already exists"
    And the total plant count via API should remain unchanged

  @M3_API_04
  Scenario: M3_API_04 - Create plant with boundary price 10000.00
    Given an Admin bearer token is ready for plant API tests
    And sub-category "Succulent" ID is resolved for plant API tests
    And a unique plant name with prefix "Palm Royal" is prepared for cleanup
    When I send a POST request to "/api/admin/plants" with prepared name, Succulent category, numeric price 10000.00, and quantity 1
    Then the plant API status code should be 201
    And the plant API field "message" should be "Plant created successfully"
    And the plant API decimal field "data.price" should be "10000.00"

  @M3_API_05
  Scenario: M3_API_05 - Create plant with price above maximum
    Given an Admin bearer token is ready for plant API tests
    And sub-category "Succulent" ID is resolved for plant API tests
    When I send a POST request to "/api/admin/plants" with name "Fern Large", Succulent category, numeric price 10000.01, and quantity 1
    Then the plant API status code should be 400
    And the plant API field "errors.price" should be "Price cannot exceed 10000.00"

  @M3_API_06
  Scenario: M3_API_06 - Create plant with 3 decimal places in price
    Given an Admin bearer token is ready for plant API tests
    And sub-category "Succulent" ID is resolved for plant API tests
    When I send a POST request to "/api/admin/plants" with name "Fern Tiny", Succulent category, numeric price 12.345, and quantity 1
    Then the plant API status code should be 400
    And the plant API field "errors.price" should be "Price can have at most 2 decimal places"

  @M3_API_07
  Scenario: M3_API_07 - Create plant with price sent as text
    Given an Admin bearer token is ready for plant API tests
    And sub-category "Succulent" ID is resolved for plant API tests
    And a unique plant name with prefix "Cactus Red" is prepared for cleanup
    When I send a POST request to "/api/admin/plants" with prepared name, Succulent category, text price "10.500", and quantity 3
    Then the plant API status code should be 201
    And the plant API decimal field "data.price" should be "10.50"

  @M3_API_08
  Scenario: M3_API_08 - Create plant with decimal quantity
    Given an Admin bearer token is ready for plant API tests
    And sub-category "Succulent" ID is resolved for plant API tests
    When I send a POST request to "/api/admin/plants" with name "Bonsai One", Succulent category, numeric price 50, and decimal quantity 5.5
    Then the plant API status code should be 400
    And the plant API field "errors.quantity" should be "Quantity must be a whole number"

  @M3_API_09
  Scenario: M3_API_09 - Create plant under a main category
    Given an Admin bearer token is ready for plant API tests
    And main category "Indoor" ID is resolved for plant API tests
    When I send a POST request to "/api/admin/plants" with name "Bonsai Two", Indoor main category, numeric price 50, and quantity 1
    Then the plant API status code should be 400
    And the plant API field "errors.categoryId" should be "Category must be a sub-category"
    And no plant named "Bonsai Two" should exist via API

  @M3_API_10
  Scenario: M3_API_10 - Update plant keeping its own name
    Given an Admin bearer token is ready for plant API tests
    And baseline plant "Aloe Vera" is snapshotted for API restoration
    When I send a PUT request to update "Aloe Vera" keeping its name with price "18.00" and quantity 8
    Then the plant API status code should be 200
    And the plant API field "message" should be "Plant updated successfully"
    And the plant API decimal field "data.price" should be "18.00"
    And the plant API integer field "data.quantity" should be 8

  @M3_API_11
  Scenario: M3_API_11 - List plants with size above limit
    Given an Admin bearer token is ready for plant API tests
    When I send a GET request to "/api/admin/plants" with query param "size" = "101"
    Then the plant API status code should be 400
    And the plant API field "message" should be "Size must be between 1 and 100"

  @M3_API_12
  Scenario: M3_API_12 - List plants with invalid sortBy
    Given an Admin bearer token is ready for plant API tests
    When I send a GET request to "/api/admin/plants" with query param "sortBy" = "color"
    Then the plant API status code should be 400
    And the plant API field "message" should start with "Invalid sortBy value. Allowed:"

  @M3_API_13
  Scenario: M3_API_13 - Filter plants by main category
    Given an Admin bearer token is ready for plant API tests
    And main category "Indoor" has sub-categories "Ferns" and "Succulent" each with at least one plant via API
    When I send a GET request to "/api/admin/plants" filtered by main category "Indoor"
    Then the plant API status code should be 200
    And the response should contain plants from both sub-categories sorted by name ascending with at most 10 items

  @M3_API_14
  Scenario: M3_API_14 - Delete plant that has sales records
    Given an Admin bearer token is ready for plant API tests
    And a plant with at least one sale record is prepared for API delete restriction test
    When I send a DELETE request for that plant via API
    Then the plant API status code should be 409
    And the plant API field "message" should be "Plant cannot be deleted because it has sales records."
    When I send a GET request for that plant via API
    Then the plant API status code should be 200

  @M3_API_15
  Scenario: M3_API_15 - Delete plant without sales, then fetch it
    Given an Admin bearer token is ready for plant API tests
    And a temporary plant without sales is created via API
    When I send a DELETE request for that plant via API
    Then the plant API status code should be 200
    And the plant API field "message" should be "Plant deleted successfully"
    When I send a GET request for that plant via API
    Then the plant API status code should be 404
    And the plant API field "message" should be "Plant not found"
