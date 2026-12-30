@original_ui
Feature: Admin Category Management UI

  @M2_UI_01
  Scenario: Category list shows 10 rows per page and default ID ascending
    Then the first category page shows ten records and the second shows three in ID order

  @M2_UI_02
  Scenario: Search categories using mixed-case partial name
    Then mixed-case partial search finds Indoor and excludes Outdoor

  @M2_UI_03
  Scenario: Filter category list by selected parent
    Then selecting a parent shows only its children

  @M2_UI_04
  Scenario: Sorting by Parent changes placement in ascending versus descending order
    Then sorting by parent puts roots first ascending and last descending with ID tie breaks

  @M2_UI_05
  Scenario: No matching category shows exact empty-state text
    Then a search with no matching categories shows No category found

  @M2_UI_06
  Scenario: Trim surrounding spaces before creating a main category
    Then saving Greenhouse with surrounding spaces creates a trimmed main category

  @M2_UI_07
  Scenario: Add a sub-category under an existing main category
    Then saving Shade under an existing main category displays its parent

  @M2_UI_08
  Scenario: Empty Category Name displays required field error
    Then saving a blank category name shows the required field error without adding a row

  @M2_UI_09
  Scenario: Reject category name exceeding 10 characters on Add page
    Then saving an eleven-character category name shows the length error without adding a row

  @M2_UI_10
  Scenario: Duplicate name under same parent is rejected case-insensitively
    Then saving a lowercase duplicate under the same parent shows the duplicate error

  @M2_UI_11
  Scenario: Parent dropdown contains only main categories and excludes edited category
    Then the edit parent dropdown lists main categories and excludes the edited category

  @M2_UI_12
  Scenario: Edit existing category successfully
    Then editing an unused main category saves the new name on the same record

  @M2_UI_13
  Scenario: Prevent changing a plant-containing sub-category into a main category
    Then clearing the parent of a category containing a plant shows the parent field error

  @M2_UI_14
  Scenario: Cancel delete preserves an unused category; confirmation delete succeeds
    Then cancel preserves an unused category and confirm deletes it

  @M2_UI_15
  Scenario: Delete category containing a plant is rejected
    Then deleting a category with one plant shows the singular conflict and preserves both records

