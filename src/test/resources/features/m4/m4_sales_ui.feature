@M4 @ui
Feature: Sales Management UI

  Scenario: M4_UI_01 Verify sales list displays correct columns and customer values
    Given I am logged in as an admin
    When I open the sales management page
    Then the sales table should display the correct columns
    And the first page should display 10 sales records
    And the sales records should display Admin and Client customer values
    And the sales records should display correct total prices

  Scenario: M4_UI_02 Verify Admin customer type filter
    Given I am logged in as an admin
    When I open the sales management page
    And I select Admin from the customer type filter
    Then only Admin sales records should be displayed

  Scenario: M4_UI_03 Verify Client customer type filter
    Given I am logged in as an admin
    When I open the sales management page
    And I select Client from the customer type filter
    Then only Client sales records should be displayed

  Scenario: M4_UI_04 Verify case-insensitive partial search
    Given I am logged in as an admin
    When I open the sales management page
    And I enter "admin" in the sales search box
    And I click the Search button
    Then only Admin sales should be displayed in search results
    When I enter "aloe" in the sales search box
    And I click the Search button
    Then the Aloe Vera search results should match the API

  Scenario: M4_UI_05 Verify inclusive date range filtering
    Given I am logged in as an admin
    When I open the sales management page
    And I apply a date range containing the existing sales
    Then the displayed sales should match the selected date range

  Scenario: M4_UI_06 Verify validation when the start date is after the end date
    Given I am logged in as an admin
    When I open the sales management page
    And I enter an invalid sales date range
    And I click the Search button
    Then the invalid date range error should be displayed

  Scenario: M4_UI_07 Verify sales table sorting
    Given I am logged in as an admin
    When I open the sales management page
    Then the sales should initially be sorted by sold date descending
    When I sort the sales by plant name
    Then the sales should be sorted by plant name ascending
    When I reverse the plant name sorting
    Then the sales should be sorted by plant name descending
    When I sort the sales by quantity
    Then the sales should be sorted by quantity ascending
    When I sort the sales by total price
    Then the sales should be sorted by total price ascending
    When I sort the sales by sold date
    Then the sales should be sorted by sold date ascending

  Scenario: M4_UI_08 Verify sales pagination
    Given I am logged in as an admin
    When I open the sales management page
    Then sales pagination should display the correct records

  Scenario: M4_UI_09 Verify no sales found message
    Given I am logged in as an admin
    When I open the sales management page
    And I search for a value that does not exist
    Then the no sales found message should be displayed

  Scenario: M4_UI_10 Verify Sell Plant navigation
    Given I am logged in as an admin
    When I open the sales management page
    And I click the Sell Plant button
    Then the Sell Plant form should be displayed

  Scenario: M4_UI_11 Verify the in-stock plant dropdown
    Given I am logged in as an admin
    When I open the Sell Plant page
    Then the plant dropdown should contain only in-stock plants

  Scenario: M4_UI_12 Verify a valid sale and stock reduction
    Given I am logged in as an admin
    When I create a valid sale for an in-stock plant
    Then the sale should be saved successfully
    And the plant stock should decrease by the sold quantity

  Scenario: M4_UI_13 Verify quantity greater than available stock
    Given I am logged in as an admin
    When I submit a sale quantity greater than available stock
    Then the insufficient stock validation should be displayed
    And the plant stock should remain unchanged

  Scenario: M4_UI_14 Verify required fields on the Sell Plant form
    Given I am logged in as an admin
    When I submit the Sell Plant form without entering values
    Then the plant and quantity required errors should be displayed

  Scenario: M4_UI_15 Verify sale deletion confirmation
    Given I am logged in as an admin
    When I create a sale for the deletion test
    And I cancel the sale deletion confirmation
    Then the sale should still exist
    When I confirm the sale deletion
    Then the sale should be deleted and stock restored