@M1 @ui
Feature: M1 - Authentication, Session Isolation, and Admin Dashboard (UI)
  Verify route protection, independent Admin/Client sessions, deactivation handling,
  navigation highlighting, and Admin Dashboard summary counts.

  @M1_UI_01
  Scenario: M1_UI_01 - Guest opens Admin Dashboard
    Given the user is a Guest with a cleared browser session
    When the user navigates to "/admin/dashboard"
    Then the user should be redirected to the Admin login page "/admin/login"
    And no Admin dashboard data should be displayed

  @M1_UI_02
  Scenario: M1_UI_02 - Guest opens Admin form page by URL
    Given the user is a Guest with a cleared browser session
    When the user navigates to "/admin/categories/add"
    Then the user should be redirected to the Admin login page "/admin/login"
    And the Add Category form should not be displayed

  @M1_UI_03
  Scenario: M1_UI_03 - Guest opens Admin User Management
    Given the user is a Guest with a cleared browser session
    When the user navigates to "/admin/users"
    Then the user should be redirected to the Admin login page "/admin/login"
    And no Admin user list should be displayed

  @M1_UI_04
  Scenario: M1_UI_04 - Client session does not open Admin App
    Given the user is logged in to the Client App with default client credentials
    When the user navigates to "/admin/dashboard"
    Then the user should be redirected to the Admin login page "/admin/login"
    And no Admin dashboard data should be displayed

  @M1_UI_05
  Scenario: M1_UI_05 - Admin session does not open Client protected pages
    Given the user is logged in to the Admin App with default admin credentials
    When the user navigates to "/client/purchases"
    Then the user should be redirected to the Client login page "/client/login"
    And the Client header should display Login and Register links without the admin username

  @M1_UI_06
  Scenario: M1_UI_06 - Guest opens My Purchases
    Given the user is a Guest with a cleared browser session
    When the user navigates to "/client/purchases"
    Then the user should be redirected to the Client login page "/client/login"
    And no purchase records should be displayed

  @M1_UI_07
  Scenario: M1_UI_07 - Guest opens Buy Plant by URL
    Given the user is a Guest with a cleared browser session
    When the user navigates to the Buy Plant page for test plant id 2
    Then the user should be redirected to the Client login page "/client/login"
    And the Buy Plant form should not be displayed

  @M1_UI_08
  Scenario: M1_UI_08 - Client deactivated during active session
    Given the inactive test client is registered through the registration API
    And the inactive test client is active and logged in to the Client App
    And an Admin deactivates the inactive test client from the Admin App in another browser
    When the Client clicks the My Purchases link in the header
    Then the Client should be redirected to the Client login page "/client/login"
    And the page should display the message "Your account is inactive. Please contact support."

  @M1_UI_09
  Scenario: M1_UI_09 - Inactive Client can browse as Guest
    Given the inactive test client is registered through the registration API
    And the inactive test client is deactivated and logged out
    When the Guest opens "/client/plants"
    Then the Plant Catalog page should be loaded
    When the Guest clicks a plant to open its details page
    Then the Plant Details page should be loaded
    And the Client header should display Login and Register links

  @M1_UI_10
  Scenario: M1_UI_10 - Dashboard summary cards
    Given the user is logged in to the Admin App with default admin credentials
    When the user navigates to "/admin/dashboard"
    Then the Dashboard should display the Categories card with main categories and sub-categories
    And the Dashboard should display the Plants card with total and Low stock
    And the Dashboard should display the Sales card with total sales and total revenue
    And the Dashboard should display the Client Users card with total, Active, and Inactive

  @M1_UI_11
  Scenario: M1_UI_11 - Navigation highlights active page
    Given the user is logged in to the Admin App with default admin credentials
    When the user navigates to "/admin/dashboard"
    Then the navigation item "Dashboard" should be highlighted as active
    When the user clicks the "Plants" navigation link
    Then the navigation item "Plants" should be highlighted as active
    When the user clicks the "Dashboard" navigation link
    Then the navigation item "Dashboard" should be highlighted as active

  @M1_UI_12
  Scenario: M1_UI_12 - Dashboard low stock boundary
    Given the user is logged in to the Admin App with default admin credentials
    When the user navigates to "/admin/dashboard"
    Then the Plants card should show total plants 4 and low stock 2

  @M1_UI_13
  Scenario: M1_UI_13 - Dashboard sales total and revenue format
    Given the user is logged in to the Admin App with default admin credentials
    When the user navigates to "/admin/dashboard"
    Then the Sales card should show total sales 2 and total revenue "35.50"

  @M1_UI_14
  Scenario: M1_UI_14 - Dashboard Client Users counts
    Given the user is logged in to the Admin App with default admin credentials
    And the inactive test client is registered through the registration API
    And the Admin deactivates the inactive test client via API
    When the user navigates to "/admin/dashboard"
    Then the Client Users card should show total 2, active 1, and inactive 1

  @M1_UI_15
  Scenario: M1_UI_15 - Dashboard counts match list pages
    Given the user is logged in to the Admin App with default admin credentials
    When the user notes all counts on "/admin/dashboard"
    And the user notes total counts on "/admin/categories", "/admin/plants", "/admin/sales", and "/admin/users"
    Then every Dashboard count should equal the total shown on its corresponding list page

  @M1_UI_16
  Scenario: M1_UI_16 - Admin Plants list paging shows all records without skipping
    Given at least 14 plants exist for pagination testing
    And the user is logged in to the Admin App with default admin credentials
    When the user navigates to "/admin/plants" and collects all plant IDs across every page
    Then the number of unique plants shown across all pages should equal the list total

  @M1_UI_17
  Scenario: M1_UI_17 - Admin Plants list Low badge boundary matches below 5 rule
    Given the user is logged in to the Admin App with default admin credentials
    When the user navigates to "/admin/plants"
    Then the plant "M1 Zero" should display the Low stock badge
    And the plant "M1 Five" should not display the Low stock badge
    And the plant "M1 Twenty" should not display the Low stock badge

  @M1_UI_18
  Scenario: M1_UI_18 - Dashboard View users link opens Users page
    Given the user is logged in to the Admin App with default admin credentials
    When the user navigates to "/admin/dashboard"
    And the user clicks the View users link on the Client Users card
    Then the browser should navigate to "/admin/users"
