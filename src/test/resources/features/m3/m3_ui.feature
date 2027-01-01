@M3 @ui
Feature: M3 - Admin Plant Management (UI)
  Verify Admin Plants list display, search, category filter, low stock badge,
  add/edit form validations, delete confirmation/restriction, and known defect PLT-BUG-002.

  @M3_UI_01
  Scenario: M3_UI_01 - Admin views plant list default page
    Given an Admin has plant management data ready with more than 10 plants
    And the Admin is logged in to the Admin App for plant management
    When the Admin opens the Plants list page "/admin/plants"
    Then the Plants table should display columns "Name", "Category", "Price", "Quantity", and "Actions"
    And the Plants list page 1 should display 10 rows sorted by Name ascending
    And every visible plant price should be formatted with 2 decimal places
    And the Add Plant button, paging controls, and row Edit and Delete buttons should be displayed

  @M3_UI_02
  Scenario: M3_UI_02 - Admin searches plants by partial name
    Given an Admin has baseline plant "Aloe Vera" ready for plant management
    And the Admin is logged in to the Admin App for plant management
    When the Admin opens the Plants list page "/admin/plants"
    And the Admin searches plants by name "aLo"
    Then only plants containing "alo" ignoring case should be listed including "Aloe Vera"

  @M3_UI_03
  Scenario: M3_UI_03 - Admin searches for a plant that does not exist
    Given the Admin is logged in to the Admin App for plant management
    When the Admin opens the Plants list page "/admin/plants"
    And the Admin searches plants by name "zzzzzz"
    Then the Plants list should display empty message "No plants found"

  @M3_UI_04
  Scenario: M3_UI_04 - Admin filters plants by main category
    Given main category "Indoor" has sub-categories "Ferns" and "Succulent" each with at least one plant
    And the Admin is logged in to the Admin App for plant management
    When the Admin opens the Plants list page "/admin/plants"
    And the Admin filters plants by main category "Indoor"
    Then all displayed plants should belong to main category "Indoor"
    When the Admin filters plants by sub-category "Succulent"
    Then all displayed plants should belong to sub-category "Succulent"

  @M3_UI_05 @PLT_BUG_01
  Scenario: M3_UI_05 - Low stock badge shown only below 5
    Given temporary plants exist with quantities 4, 5, and 0 for low stock boundary testing
    And the Admin is logged in to the Admin App for plant management
    When the Admin opens the Plants list page "/admin/plants"
    Then the temporary plant with quantity 4 should display the "Low" badge
    And the temporary plant with quantity 0 should display the "Low" badge
    And the temporary plant with quantity 5 should not display the "Low" badge

  @M3_UI_06
  Scenario: M3_UI_06 - Category dropdown on Add Plant lists sub-categories only
    Given main and sub-categories exist for plant management
    And the Admin is logged in to the Admin App for plant management
    When the Admin opens the Plants list page "/admin/plants"
    And the Admin clicks the Add Plant button
    Then the browser should be on the Add Plant page "/admin/plants/add"
    And the Plant category dropdown should list only sub-categories and no main categories

  @M3_UI_07
  Scenario: M3_UI_07 - Admin adds a plant with valid data
    Given sub-category "Succulent" exists and a new valid plant name is prepared
    And the Admin is logged in to the Admin App for plant management
    When the Admin opens the Add Plant page "/admin/plants/add"
    And the Admin submits the plant form with prepared name, category "Succulent", price "12.5", and quantity "10"
    Then the Admin should be redirected to "/admin/plants" with alert "Plant created successfully"
    And the prepared plant should appear in the Plants list with price "12.50"

  @M3_UI_08
  Scenario: M3_UI_08 - Admin saves empty Add Plant form
    Given the Admin is logged in to the Admin App for plant management
    When the Admin opens the Add Plant page "/admin/plants/add"
    And the Admin saves the empty Add Plant form
    Then the Add Plant form should remain open with field errors:
      | field    | message                  |
      | name     | Plant name is required   |
      | price    | Price is required        |
      | quantity | Quantity is required     |
      | category | Category is required     |

  @M3_UI_09
  Scenario: M3_UI_09 - Admin adds plant with duplicate name ignoring case
    Given an Admin has baseline plant "Aloe Vera" ready for plant management
    And the Admin is logged in to the Admin App for plant management
    When the Admin opens the Add Plant page "/admin/plants/add"
    And the Admin submits the plant form with name "ALOE VERA", category "Succulent", price "10", and quantity "5"
    Then the plant form field "name" should show error "Plant name already exists"
    And the Admin should remain on "/admin/plants/add"

  @M3_UI_10
  Scenario: M3_UI_10 - Admin enters price above the maximum
    Given sub-category "Succulent" exists for plant management
    And the Admin is logged in to the Admin App for plant management
    When the Admin opens the Add Plant page "/admin/plants/add"
    And the Admin submits the plant form with name "Fern Giant", category "Succulent", price "10000.01", and quantity "1"
    Then the plant form field "price" should show error "Price cannot exceed 10000.00"
    And the plant "Fern Giant" should not be created

  @M3_UI_11
  Scenario: M3_UI_11 - Admin enters price with 3 decimal places
    Given sub-category "Succulent" exists for plant management
    And the Admin is logged in to the Admin App for plant management
    When the Admin opens the Add Plant page "/admin/plants/add"
    And the Admin submits the plant form with name "Fern Mini", category "Succulent", price "12.345", and quantity "1"
    Then the plant form field "price" should show error "Price can have at most 2 decimal places"
    And the plant "Fern Mini" should not be created

  @M3_UI_12
  Scenario: M3_UI_12 - Admin enters negative quantity
    Given sub-category "Succulent" exists for plant management
    And the Admin is logged in to the Admin App for plant management
    When the Admin opens the Add Plant page "/admin/plants/add"
    And the Admin submits the plant form with name "Fern Neg", category "Succulent", price "10", and quantity "-1"
    Then the plant form field "quantity" should show error "Quantity cannot be negative"
    And the plant "Fern Neg" should not be created

  @M3_UI_13
  Scenario: M3_UI_13 - Admin edits an existing plant
    Given an Admin has baseline plant "Aloe Vera" snapshotted for restoration
    And the Admin is logged in to the Admin App for plant management
    When the Admin opens the Plants list page "/admin/plants"
    And the Admin clicks Edit for plant "Aloe Vera"
    Then the Edit Plant form should be pre-filled with the existing values of "Aloe Vera"
    When the Admin changes the plant price to "15" and clicks Save
    Then the Admin should be redirected to "/admin/plants" with alert "Plant updated successfully"
    And the plant "Aloe Vera" should appear in the Plants list with price "15.00"

  @M3_UI_14
  Scenario: M3_UI_14 - Admin cancels and confirms plant delete
    Given a temporary deletable plant with no sales exists for delete testing
    And the Admin is logged in to the Admin App for plant management
    When the Admin opens the Plants list page "/admin/plants"
    And the Admin clicks Delete for the deletable plant and cancels the prompt
    Then the deletable plant should still be listed in the Plants table
    When the Admin clicks Delete for the deletable plant and confirms the prompt
    Then the Plants list should show alert "Plant deleted successfully"
    And the deletable plant should no longer be listed in the Plants table

  @M3_UI_15
  Scenario: M3_UI_15 - Admin deletes a plant that has sales
    Given baseline plant "Aloe Vera" exists with at least one sale record
    And the Admin is logged in to the Admin App for plant management
    When the Admin opens the Plants list page "/admin/plants"
    And the Admin clicks Delete for plant "Aloe Vera" and confirms the prompt
    Then the Plants list should show error alert "Plant cannot be deleted because it has sales records."
    And the plant "Aloe Vera" should still be listed in the Plants table

  @M3_UI_16 @PLT_BUG_002
  Scenario: M3_UI_16 - Add Plant page rejects price of 0 (PLT-BUG-002)
    Given sub-category "Succulent" exists and a unique "Peace Lily" plant name is prepared
    And the Admin is logged in to the Admin App for plant management
    When the Admin opens the Add Plant page "/admin/plants/add"
    And the Admin submits the plant form with prepared name, category "Succulent", price "0", and quantity "5"
    Then the Admin should remain on "/admin/plants/add"
    And the plant form field "price" should show error "Price must be greater than 0"
    And the prepared plant should not exist in the database
