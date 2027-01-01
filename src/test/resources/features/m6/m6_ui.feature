@M6 @ui
Feature: M6 - Client Plant Catalog, Plant Details, Buy Plant, and My Purchases (UI)
  Verify the Plant Catalog grid, stock badge rules, search/wildcard/category filters,
  Guest Buy login redirect, Plant Details, Buy Plant totals/validation/purchase flow,
  and My Purchases isolation, price immutability, empty state, and admin deletion.

  @M6_UI_01
  Scenario: M6_UI_01 - Plant Catalog shows 12 plants per page, two-decimal prices and a Buy button
    Given M6 Guest opens the Plant Catalog
    Then the M6 Plant Catalog should show at most 12 plants on page 1 sorted by name ascending
    And every visible M6 catalog card should display name, category, two-decimal price, stock badge, and Buy button
    And the M6 catalog should show two-decimal prices for "Aloe Vera" ("10.00"), "Snake Plant" ("15.50"), "Boston Fern" ("20.00"), and "Garden Rose" ("12.00")

  @M6_UI_02
  Scenario: M6_UI_02 - Out-of-stock plant shows a red Out of Stock badge and a disabled Buy button
    Given M6 Guest opens the Plant Catalog
    Then the M6 catalog card for "Boston Fern" should have a red "Out of Stock" badge, a disabled Buy button, and hide quantity "0"

  @M6_UI_03
  Scenario: M6_UI_03 - Low stock shows an orange Only X left badge and an enabled Buy button
    Given M6 Guest opens the Plant Catalog
    Then the M6 catalog card for "Snake Plant" should have an orange "Only 3 left" badge and an enabled Buy button

  @M6_UI_04
  Scenario: M6_UI_04 - In-stock plant shows a green In Stock badge and hides the quantity
    Given M6 Guest opens the Plant Catalog
    Then the M6 catalog card for "Aloe Vera" should have a green "In Stock" badge, an enabled Buy button, and hide quantity "8"

  @M6_UI_05
  Scenario: M6_UI_05 - Catalog search is case-insensitive and partial, and % and _ are literal
    Given M6 Guest opens the Plant Catalog
    When M6 Guest searches the catalog for "SNAKE"
    Then the M6 catalog should display only the plant "Snake Plant"
    When M6 Guest clears and searches the catalog for "%"
    Then the M6 catalog should display only the plant "Aloe 100% Pure"
    When M6 Guest clears and searches the catalog for "Aloe_V"
    Then the M6 catalog should display only the plant "Aloe_Vera"

  @M6_UI_06
  Scenario: M6_UI_06 - Selecting a main category shows plants from all of its sub-categories
    Given M6 Guest opens the Plant Catalog
    Then the M6 category filter should list "Indoor" with "Ferns" and "Succulents", and "Outdoor" with "Flowering"
    When M6 Guest filters the catalog by category "Indoor"
    Then the M6 catalog should include "Aloe Vera", "Snake Plant", and "Boston Fern" and exclude "Garden Rose"
    When M6 Guest filters the catalog by category "Ferns"
    Then the M6 catalog should display only the plant "Boston Fern"

  @M6_UI_07
  Scenario: M6_UI_07 - A Guest who clicks Buy is sent to login and then back to that plant's Buy page
    Given M6 Guest opens the Plant Catalog
    When M6 Guest clicks Buy on "Aloe Vera"
    Then M6 browser should be redirected to the Client login page
    When M6 Client logs in on the Client login page as "user"
    Then M6 browser should open the Buy Plant page for "Aloe Vera"

  @M6_UI_08
  Scenario: M6_UI_08 - Plant Details shows Parent > Sub-category, price, stock badge and Back to Catalog
    When M6 Guest opens the Plant Details page for "Aloe Vera"
    Then the M6 Plant Details page should show name "Aloe Vera", category "Indoor > Succulents", price "10.00", green "In Stock" badge, enabled Buy button, and hide quantity "8"
    When M6 Guest clicks Back to Catalog
    Then M6 browser should navigate to "/client/plants"

  @M6_UI_09
  Scenario: M6_UI_09 - Plant Details for an unknown id shows Plant not found
    When M6 Guest opens the Plant Details page for unknown id 99999
    Then the M6 Plant Details page should display "Plant not found" without price, stock badge, or Buy button

  @M6_UI_10
  Scenario: M6_UI_10 - Buy page shows exact stock, defaults quantity to 1, and updates the total
    Given M6 Client "user" is logged in to the Client App UI
    When M6 Client opens the Buy Plant page for "Aloe Vera"
    Then the M6 Buy page should show plant "Aloe Vera", unit price "10.00", available stock "8", default quantity "1", total "10.00", and enabled Confirm Purchase
    When M6 Client changes buy quantity to "3"
    Then the M6 Buy page total price should be "30.00"
    When M6 Client changes buy quantity to "2"
    Then the M6 Buy page total price should be "20.00"

  @M6_UI_11
  Scenario: M6_UI_11 - Opening Buy for an out-of-stock plant disables Confirm Purchase
    Given M6 Client "user" is logged in to the Client App UI
    When M6 Client opens the Buy Plant page for "Boston Fern"
    Then the M6 Buy page should show "This plant is out of stock", available stock "0", and disabled Confirm Purchase

  @M6_UI_12
  Scenario: M6_UI_12 - A decimal quantity shows only Quantity must be a whole number
    Given M6 Client "user" is logged in to the Client App UI
    And M6 UI notes current stock of plant "Aloe Vera"
    When M6 Client opens the Buy Plant page for "Aloe Vera"
    And M6 Client changes buy quantity to "1.5"
    And M6 Client clicks Confirm Purchase
    Then M6 browser should remain on the Buy Plant page for "Aloe Vera"
    And the M6 Buy page should show only the red quantity error "Quantity must be a whole number"
    And M6 UI confirms stock of plant "Aloe Vera" remained unchanged

  @M6_UI_13
  Scenario: M6_UI_13 - Quantity above stock shows Only X items available in stock and stock is unchanged
    Given M6 Client "user" is logged in to the Client App UI
    And M6 UI notes current stock of plant "Snake Plant"
    When M6 Client opens the Buy Plant page for "Snake Plant"
    And M6 Client changes buy quantity to "4"
    And M6 Client clicks Confirm Purchase
    Then M6 browser should remain on the Buy Plant page for "Snake Plant"
    And the M6 Buy page should show the quantity error "Only 3 items available in stock"
    And M6 UI confirms stock of plant "Snake Plant" remained unchanged

  @M6_UI_14
  Scenario: M6_UI_14 - A successful purchase opens My Purchases with Purchase completed successfully.
    Given M6 Client "user" is logged in to the Client App UI
    And M6 UI notes current stock of plant "Aloe Vera"
    When M6 Client opens the Buy Plant page for "Aloe Vera"
    And M6 Client changes buy quantity to "2"
    And M6 Client clicks Confirm Purchase
    Then M6 browser should open My Purchases with message "Purchase completed successfully."
    And the newest M6 purchase row should show plant "Aloe Vera", quantity 2, unit price "10.00", total price "20.00", and a purchase date
    And M6 UI verifies stock of plant "Aloe Vera" decreased by 2 and catalog shows green "In Stock" hiding "6"

  @M6_UI_15
  Scenario: M6_UI_15 - My Purchases shows only this client's rows and keeps the price from the time of purchase
    Given M6 UI prepares isolated purchases where "user" buys 2 "Aloe Vera", "buyer2" buys 1 "Garden Rose", and Admin updates "Aloe Vera" price to "25.00"
    When M6 Client "user" logs in and opens My Purchases
    Then M6 My Purchases should show "Aloe Vera" with quantity 2, unit price "10.00", total price "20.00", exclude "Garden Rose", and be ordered newest first
    When M6 Client "buyer2" logs in and opens My Purchases
    Then M6 My Purchases should show "Garden Rose" with quantity 1, unit price "12.00", total price "12.00", and exclude "Aloe Vera"

  @M6_UI_16
  Scenario: M6_UI_16 - My Purchases shows You have not made any purchases yet. when the client has none
    Given M6 Client "buyer3" has no purchases
    When M6 Client "buyer3" logs in and opens My Purchases
    Then M6 My Purchases should display empty message "You have not made any purchases yet." with no purchase rows

  @M6_UI_17
  Scenario: M6_UI_17 - A purchase deleted by an Admin no longer appears on My Purchases
    Given M6 UI creates a purchase of 1 "Aloe Vera" for "user" and Admin deletes that sale
    When M6 Client "user" logs in, opens My Purchases, and reloads the page
    Then the deleted M6 purchase should no longer appear on My Purchases

