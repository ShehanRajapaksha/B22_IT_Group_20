@M5 @api
Feature: M5 - Client registration (API)
  Verify API-side registration validation, normalization, uniqueness and safe response data.

  @M5_API_01
  Scenario: Register with valid data
    Given I have prepared unique Client registration data
    When I submit the prepared Client registration data
    Then the response status code should be 201
    And the response field "success" should be true
    And the response field "message" should be "Registration successful. Please log in."
    And the response field "data.username" should equal the prepared registration username
    And the response field "data.email" should equal the prepared registration email
    And the response field "data.role" should be "CLIENT"
    And the response field "data.status" should be "ACTIVE"
    When I verify the prepared registration response has no password or token

  @M5_API_02
  Scenario: Extra role field cannot create an Admin
    Given I have prepared unique Client registration data
    When I submit the prepared Client registration data with role "ADMIN"
    Then the response status code should be 201
    And the response field "data.role" should be "CLIENT"

  @M5_API_03
  Scenario: All fields empty
    When I submit this Client registration JSON:
      """
      {"fullName":"","email":"","username":"","password":"","confirmPassword":""}
      """
    Then the response status code should be 400
    And the response field "success" should be false
    And the response field "message" should be "Validation failed"
    And the response field "errors.fullName" should be "Full name is required"
    And the response field "errors.email" should be "Email is required"
    And the response field "errors.username" should be "Username is required"
    And the response field "errors.password" should be "Password is required"
    And the response field "errors.confirmPassword" should be "Please confirm your password"

  @M5_API_04
  Scenario: Full name outside 2-50 characters
    When I submit this Client registration JSON:
      """
      {"fullName":"A","email":"m5_short@test.com","username":"m5_short","password":"Secret@123","confirmPassword":"Secret@123"}
      """
    Then the response status code should be 400
    And the response field "errors.fullName" should be "Full name must be between 2 and 50 characters"
    When I submit this Client registration JSON:
      """
      {"fullName":"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA","email":"m5_long@test.com","username":"m5_long","password":"Secret@123","confirmPassword":"Secret@123"}
      """
    Then the response status code should be 400
    And the response field "errors.fullName" should be "Full name must be between 2 and 50 characters"

  @M5_API_05
  Scenario: Invalid email formats
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"nimal@test","username":"m5_email_a","password":"Secret@123","confirmPassword":"Secret@123"}
      """
    Then the response status code should be 400
    And the response field "errors.email" should be "Please enter a valid email address"
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"nimal.test.com","username":"m5_email_b","password":"Secret@123","confirmPassword":"Secret@123"}
      """
    Then the response status code should be 400
    And the response field "errors.email" should be "Please enter a valid email address"
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"@test.com","username":"m5_email_c","password":"Secret@123","confirmPassword":"Secret@123"}
      """
    Then the response status code should be 400
    And the response field "errors.email" should be "Please enter a valid email address"

  @M5_API_06
  Scenario: Email longer than 100 characters
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa@test.com","username":"m5_long_email","password":"Secret@123","confirmPassword":"Secret@123"}
      """
    Then the response status code should be 400
    And the response field "errors.email" should be "Email must not exceed 100 characters"

  @M5_API_07
  Scenario: Duplicate email in different case
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"USER@QATRAINING.LOCAL","username":"m5_dup_email","password":"Secret@123","confirmPassword":"Secret@123"}
      """
    Then the response status code should be 409
    And the response field "success" should be false
    And the response field "errors.email" should be "Email is already registered"

  @M5_API_08
  Scenario: Admin email is reserved
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"admin@qatraining.local","username":"m5_admin_email","password":"Secret@123","confirmPassword":"Secret@123"}
      """
    Then the response status code should be 409
    And the response field "errors.email" should be "Email is already registered"

  @M5_API_09
  Scenario: Username with invalid characters
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"m5_bad_username_a@test.com","username":"nimal-01","password":"Secret@123","confirmPassword":"Secret@123"}
      """
    Then the response status code should be 400
    And the response field "errors.username" should be "Username can only contain letters, numbers and underscores"
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"m5_bad_username_b@test.com","username":"nimal 01","password":"Secret@123","confirmPassword":"Secret@123"}
      """
    Then the response status code should be 400
    And the response field "errors.username" should be "Username can only contain letters, numbers and underscores"
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"m5_bad_username_c@test.com","username":"nimal.01","password":"Secret@123","confirmPassword":"Secret@123"}
      """
    Then the response status code should be 400
    And the response field "errors.username" should be "Username can only contain letters, numbers and underscores"

  @M5_API_10
  Scenario: Duplicate username in different case
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"m5_dup_user@test.com","username":"USER","password":"Secret@123","confirmPassword":"Secret@123"}
      """
    Then the response status code should be 409
    And the response field "errors.username" should be "Username is already taken"

  @M5_API_11
  Scenario: Inactive account username is reserved
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"m5_inactive@test.com","username":"m5_inactive","password":"Secret@123","confirmPassword":"Secret@123"}
      """
    Then the response status code should be 409
    And the response field "errors.username" should be "Username is already taken"

  @M5_API_12
  Scenario: Leading and trailing spaces are trimmed
    Given I have prepared unique Client registration data
    When I submit the prepared Client registration data with surrounding spaces
    Then the response status code should be 201
    And the response field "data.fullName" should be "Kamal Silva"
    And the response field "data.email" should equal the prepared registration email
    And the response field "data.username" should equal the prepared registration username

  @M5_API_13
  Scenario: Password complexity
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"m5_pw_a@test.com","username":"m5_pw_a","password":"secret@123","confirmPassword":"secret@123"}
      """
    Then the response status code should be 400
    And the response field "errors.password" should be "Password must contain at least one uppercase letter, one lowercase letter and one number"
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"m5_pw_b@test.com","username":"m5_pw_b","password":"SECRET@123","confirmPassword":"SECRET@123"}
      """
    Then the response status code should be 400
    And the response field "errors.password" should be "Password must contain at least one uppercase letter, one lowercase letter and one number"
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"m5_pw_c@test.com","username":"m5_pw_c","password":"Secret@abc","confirmPassword":"Secret@abc"}
      """
    Then the response status code should be 400
    And the response field "errors.password" should be "Password must contain at least one uppercase letter, one lowercase letter and one number"

  @M5_API_14
  Scenario: Confirm password does not match
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"m5_mismatch@test.com","username":"m5_mismatch","password":"Secret@123","confirmPassword":"Secret@124"}
      """
    Then the response status code should be 400
    And the response field "errors.confirmPassword" should be "Passwords do not match"

  @M5_API_15
  Scenario: Uniqueness is checked after other validation
    When I submit this Client registration JSON:
      """
      {"fullName":"Nimal Perera","email":"user@qatraining.local","username":"user","password":"abc1","confirmPassword":"abc1"}
      """
    Then the response status code should be 400
    And the response field "errors.password" should be "Password must be between 8 and 20 characters"
    And the response field "errors.username" should be absent

  @REG-BUG-01
  Scenario: Client registered through the API can log in without an XMLHttpRequest header
    Given I have prepared unique Client registration data
    When I submit the prepared Client registration data
    Then the response status code should be 201
    When I log in with the prepared Client registration credentials
    Then the response status code should be 200
    And the response field "success" should be true

  @REG-BUG-02
  Scenario: Registration API rejects a Full Name containing only non-breaking spaces
    Given I have prepared unique Client registration data
    When I submit the prepared Client registration data with a non-breaking-space-only full name
    Then the response status code should be 400
    And the response field "errors.fullName" should be "Full name is required"
