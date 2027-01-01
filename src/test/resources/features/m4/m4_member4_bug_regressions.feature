@M4 @ui
Feature: Member 4 reported sales bug regressions

  @SALE-BUG-01
  Scenario: SALE-BUG-01 displays purchase dates in Sri Lanka time
    Given the Member 4 client is logged in
    When the client opens My Purchases
    Then a purchase date should be displayed in Sri Lanka time

  @SALE-BUG-03
  Scenario: SALE-BUG-03 calculates the Buy Plant total for quantities of 10 or more
    Given the Member 4 client is logged in
    When the client opens Buy Plant for "orange"
    Then Buy Plant totals should match the unit price for quantities 9, 12, and 14
