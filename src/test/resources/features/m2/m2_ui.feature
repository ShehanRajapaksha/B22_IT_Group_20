@M2 @ui
Feature: Admin Category Management UI

  @original_ui   @M2_UI_01
  Scenario: Category list shows 10 rows per page and default ID ascending
    Then the first category page shows ten records and the second shows three in ID order

  @original_ui   @M2_UI_02
  Scenario: Search categories using mixed-case partial name
    Then mixed-case partial search finds Indoor and excludes Outdoor

  @original_ui   @M2_UI_03
  Scenario: Filter category list by selected parent
    Then selecting a parent shows only its children

  @original_ui   @M2_UI_04
  Scenario: Sorting by Parent changes placement in ascending versus descending order
    Then sorting by parent puts roots first ascending and last descending with ID tie breaks

  @original_ui   @M2_UI_05
  Scenario: No matching category shows exact empty-state text
    Then a search with no matching categories shows No category found

  @original_ui   @M2_UI_06
  Scenario: Trim surrounding spaces before creating a main category
    Then saving Greenhouse with surrounding spaces creates a trimmed main category

  @original_ui   @M2_UI_07
  Scenario: Add a sub-category under an existing main category
    Then saving Shade under an existing main category displays its parent

  @original_ui   @M2_UI_08
  Scenario: Empty Category Name displays required field error
    Then saving a blank category name shows the required field error without adding a row

  @original_ui   @M2_UI_09
  Scenario: Reject category name exceeding 10 characters on Add page
    Then saving an eleven-character category name shows the length error without adding a row

  @original_ui   @M2_UI_10
  Scenario: Duplicate name under same parent is rejected case-insensitively
    Then saving a lowercase duplicate under the same parent shows the duplicate error

  @original_ui   @M2_UI_11
  Scenario: Parent dropdown contains only main categories and excludes edited category
    Then the edit parent dropdown lists main categories and excludes the edited category

  @original_ui   @M2_UI_12
  Scenario: Edit existing category successfully
    Then editing an unused main category saves the new name on the same record

  @original_ui   @M2_UI_13
  Scenario: Prevent changing a plant-containing sub-category into a main category
    Then clearing the parent of a category containing a plant shows the parent field error

  @original_ui   @M2_UI_14
  Scenario: Cancel delete preserves an unused category; confirmation delete succeeds
    Then cancel preserves an unused category and confirm deletes it

  @original_ui   @M2_UI_15
  Scenario: Delete category containing a plant is rejected
    Then deleting a category with one plant shows the singular conflict and preserves both records

  @regression @ui_regression @CAT-BUG-01
  Scenario: Invalid URL page size falls back to the default
    Then an invalid category page size in the URL falls back to ten rows

  @regression @ui_regression @CAT-BUG-02
  Scenario: Browser Back restores the previous search state
    Then browser Back restores the preceding category search

  @regression @ui_regression @CAT-BUG-04
  Scenario: Reset clears the search text
    Then reset clears the category search field and removes the search filter
