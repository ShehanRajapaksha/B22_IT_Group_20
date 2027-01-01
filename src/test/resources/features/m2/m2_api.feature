@M2 @api
Feature: Admin Category Management API

  @original_api   @M2_API_01
  Scenario: Category list defaults to first page, 10 items, ID ascending
    Then category list defaults to first page, 10 items, ID ascending

  @original_api   @M2_API_02
  Scenario: Trim leading/trailing spaces before API category-name validation
    Then trim leading/trailing spaces before API category-name validation

  @original_api   @M2_API_03
  Scenario: Allow identical category names under different main parents
    Then allow identical category names under different main parents

  @original_api   @M2_API_04
  Scenario: Reject a parent-category ID that does not exist
    Then reject a parent-category ID that does not exist

  @original_api   @M2_API_05
  Scenario: Reject self-parenting when editing a category
    Then reject self-parenting when editing a category

  @original_api   @M2_API_06
  Scenario: Create a valid main category with minimum-length name
    Then create a valid main category with minimum-length name

  @original_api   @M2_API_07
  Scenario: Create valid sub-category under a main category
    Then create valid sub-category under a main category

  @original_api   @M2_API_08
  Scenario: Reject missing category name
    Then reject missing category name

  @original_api   @M2_API_09
  Scenario: Reject category name below minimum (2 characters)
    Then reject category name below minimum (2 characters)

  @original_api   @M2_API_10
  Scenario: Reject promoting a plant-containing sub-category to a main category
    Then reject promoting a plant-containing sub-category to a main category

  @original_api   @M2_API_11
  Scenario: Reject same-parent duplicate ignoring case
    Then reject same-parent duplicate ignoring case

  @original_api   @M2_API_12
  Scenario: Reject a sub-category as the parent of another sub-category
    Then reject a sub-category as the parent of another sub-category

  @original_api   @M2_API_13
  Scenario: Reject moving main category with children under another parent
    Then reject moving main category with children under another parent

  @original_api   @M2_API_14
  Scenario: Reject deleting a category with two sub-categories
    Then reject deleting a category with two sub-categories

  @original_api   @M2_API_15
  Scenario: Delete unused category
    Then delete unused category

  @regression @api_regression @CAT-BUG-03
  Scenario: Extremely large API page returns an empty result
    Then an extreme category page returns an empty successful result

  @smoke @SMOKE_01
  Scenario: Health endpoint reports that the application and database are up
    When I request the application health endpoint
    Then the health response is successful
    And the application and database statuses are up
