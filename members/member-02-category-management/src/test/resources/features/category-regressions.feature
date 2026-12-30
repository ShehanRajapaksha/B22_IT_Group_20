@regression
Feature: Reported Category Management defects

  @ui_regression @CAT-BUG-01
  Scenario: Invalid URL page size falls back to the default
    Then an invalid category page size in the URL falls back to ten rows

  @ui_regression @CAT-BUG-02
  Scenario: Browser Back restores the previous search state
    Then browser Back restores the preceding category search

  @api_regression @CAT-BUG-03
  Scenario: Extremely large API page returns an empty result
    Then an extreme category page returns an empty successful result

  @ui_regression @CAT-BUG-04
  Scenario: Reset clears the search text
    Then reset clears the category search field and removes the search filter
