@smoke
Feature: Category management application smoke check

  @SMOKE_01
  Scenario: Health endpoint reports that the application and database are up
    When I request the application health endpoint
    Then the health response is successful
    And the application and database statuses are up
