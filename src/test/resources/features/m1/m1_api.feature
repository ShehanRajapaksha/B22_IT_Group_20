@M1 @api
Feature: M1 - API Authentication, Authorization, Health, and Dashboard Summary
  Verify token authentication, role-based authorization, deactivated user token invalidation,
  public catalog access, health check, and dashboard summary counts.

  @M1_API_01
  Scenario: M1_API_01 - Admin API - no token
    When I send a GET request to "/api/admin/dashboard/summary" without an Authorization header
    Then the response status code should be 401
    And the response field "success" should be false
    And the response field "message" should be "Authentication required"

  @M1_API_02
  Scenario: M1_API_02 - Admin API - tampered token
    Given I have a valid Admin bearer token
    And I tamper the last 4 characters of the Admin token with "abcd"
    When I send a GET request to "/api/admin/dashboard/summary" with the tampered token
    Then the response status code should be 401
    And the response field "success" should be false
    And the response field "message" should be "Invalid or expired token"

  @M1_API_03
  Scenario: M1_API_03 - Admin read API with Client token
    Given I have a valid Client bearer token
    When I send a GET request to "/api/admin/users" with the Client token
    Then the response status code should be 403
    And the response field "success" should be false
    And the response field "message" should be "You do not have permission to access this resource"
    And no user list should be returned in the response data

  @M1_API_04
  Scenario: M1_API_04 - Admin write API with Client token
    Given I have a valid Admin bearer token
    And I have a valid Client bearer token
    And I note the current Admin category count
    When I send a POST request to "/api/admin/categories" with the Client token and body:
      """
      {"name":"M1Hack","parentId":null}
      """
    Then the response status code should be 403
    And the response field "success" should be false
    And the response field "message" should be "You do not have permission to access this resource"
    And the Admin category count should remain unchanged

  @M1_API_05
  Scenario: M1_API_05 - Client Protected API - no token
    When I send a GET request to "/api/client/purchases" without an Authorization header
    Then the response status code should be 401
    And the response field "success" should be false
    And the response field "message" should be "Authentication required"

  @M1_API_06
  Scenario: M1_API_06 - Client Protected read API with Admin token
    Given I have a valid Admin bearer token
    When I send a GET request to "/api/client/me" with the Admin token
    Then the response status code should be 403
    And the response field "success" should be false
    And the response field "message" should be "You do not have permission to access this resource"

  @M1_API_07
  Scenario: M1_API_07 - Client Protected write API with Admin token
    Given I have a valid Admin bearer token
    And I note the current stock quantity of test plant id 2
    When I send a POST request to "/api/client/purchases" with the Admin token and body:
      """
      {"plantId":2,"quantity":1}
      """
    Then the response status code should be 403
    And the response field "success" should be false
    And the response field "message" should be "You do not have permission to access this resource"
    And the stock quantity of test plant id 2 should remain unchanged

  @M1_API_08
  Scenario: M1_API_08 - Client Protected API - invalid token
    When I send a GET request to "/api/client/me" with bearer token "invalid.token.value"
    Then the response status code should be 401
    And the response field "success" should be false
    And the response field "message" should be "Invalid or expired token"

  @M1_API_09
  Scenario: M1_API_09 - Client Public API - no token
    When I send a GET request to "/api/client/public/plants" without an Authorization header
    Then the response status code should be 200
    And the response field "success" should be true
    And the response field "message" should be "Plants retrieved successfully"
    And the response should contain a plant list in data

  @M1_API_10
  Scenario: M1_API_10 - Client Public API - invalid token treated as Guest
    Given I have captured the Guest response from GET "/api/client/public/plants"
    When I send a GET request to "/api/client/public/plants" with bearer token "garbage"
    Then the response status code should be 200
    And the response field "success" should be true
    And the response field "message" should be "Plants retrieved successfully"
    And the response body should match the captured Guest response

  @M1_API_11
  Scenario: M1_API_11 - Client Public API - Admin token allowed
    Given I have a valid Admin bearer token
    When I send a GET request to "/api/client/public/categories" with the Admin token
    Then the response status code should be 200
    And the response field "success" should be true
    And the response field "message" should be "Categories retrieved successfully"

  @M1_API_12
  Scenario: M1_API_12 - Deactivated Client's existing token
    Given I have a valid Admin bearer token
    And the inactive test client is registered through the registration API
    And the inactive test client is active and has an issued token verified via GET "/api/client/me"
    And the Admin deactivates the inactive test client via API
    When I send a GET request to "/api/client/me" with the inactive client's old token
    Then the response status code should be 401
    And the response field "success" should be false
    And the response field "message" should be "Your account is inactive. Please contact support."

  @M1_API_13
  Scenario: M1_API_13 - Old token rejected after reactivation
    Given I have a valid Admin bearer token
    And the inactive test client is registered through the registration API
    And the inactive test client is active and has an issued token verified via GET "/api/client/me"
    And the Admin deactivates the inactive test client via API
    And the Admin reactivates the inactive test client via API
    When I send a GET request to "/api/client/me" with the inactive client's old token
    Then the response status code should be 401
    And no account data should be returned in the response data

  @M1_API_14
  Scenario: M1_API_14 - Health endpoint without token
    When I send a GET request to "/api/health" without an Authorization header
    Then the response status code should be 200
    And the response field "success" should be true
    And the response field "message" should be "Application is running"
    And the response field "data.status" should be "UP"
    And the response field "data.database" should be "UP"

  @M1_API_15
  Scenario: M1_API_15 - Dashboard summary counts
    Given I have a valid Admin bearer token
    And the inactive test client is registered through the registration API
    And the Admin deactivates the inactive test client via API
    When I send a GET request to "/api/admin/dashboard/summary" with the Admin token
    Then the response status code should be 200
    And the response field "message" should be "Dashboard summary retrieved successfully"
    And the response integer field "data.categories.mainCategories" should be 1
    And the response integer field "data.categories.subCategories" should be 2
    And the response integer field "data.plants.total" should be 4
    And the response integer field "data.plants.lowStock" should be 2
    And the response integer field "data.sales.total" should be 2
    And the response decimal field "data.sales.revenue" should be "35.50"
    And the response integer field "data.users.total" should be 2
    And the response integer field "data.users.active" should be 1
    And the response integer field "data.users.inactive" should be 1

  @M1_API_16
  Scenario: M1_API_16 - Admin Plants API paging returns all unique records
    Given I have a valid Admin bearer token
    And at least 14 plants exist via API for pagination testing
    When I fetch all pages of GET "/api/admin/plants" with page size 10
    Then the number of unique plant IDs returned across all pages should equal totalElements
