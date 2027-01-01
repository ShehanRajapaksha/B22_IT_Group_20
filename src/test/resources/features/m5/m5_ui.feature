@M5 @ui
Feature: M5 - Client registration (UI)
  Verify Client navigation, registration fields and validation, account creation,
  and access rules. The REG-BUG-03 scenario is a regression check from the bug report.

  @M5_UI_01
  Scenario: Guest header links
    Given the Guest opens the Client registration page
    When the Guest opens the Client path "/client/plants"
    Then the Client header should show the Guest links only

  @M5_UI_02
  Scenario: Client header links
    Given the Client is logged in with the default credentials
    When the Guest opens the Client path "/client/plants"
    Then the Client header should show username "user", My Purchases, and Logout

  @M5_UI_03
  Scenario: /client redirects to Plant Catalog
    Given the Guest opens the Client registration page
    When the Guest opens the Client path "/client"
    Then the logged-in Client should be redirected to the Plant Catalog

  @M5_UI_04
  Scenario: Registration page fields
    Given the Guest opens the Client registration page
    Then the registration form should contain all five fields

  @M5_UI_05
  Scenario: Submit with all fields empty
    Given the Guest opens the Client registration page
    When the Guest submits the registration form with all fields empty
    Then the registration page should show these messages:
      | Full name is required |
      | Email is required |
      | Username is required |
      | Password is required |
      | Please confirm your password |

  @M5_UI_06
  Scenario: Only the first error per field is shown
    Given the Guest opens the Client registration page
    When the Guest submits registration details with username "a-b", email "m5-valid@test.com", password "Secret@123", and confirmation "Secret@123"
    Then the registration page should show only one occurrence of "Username must be between 4 and 20 characters"

  @M5_UI_07
  Scenario: Invalid email format
    Given the Guest opens the Client registration page
    When the Guest submits registration details with username "m5_invalid_email", email "nimal@test.c", password "Secret@123", and confirmation "Secret@123"
    Then the registration page should show these messages:
      | Please enter a valid email address |

  @M5_UI_08
  Scenario: Duplicate email in different case
    Given the Guest opens the Client registration page
    When the Guest submits registration details with username "m5_u08", email "User@QATraining.local", password "Secret@123", and confirmation "Secret@123"
    Then the registration page should show these messages:
      | Email is already registered |

  @M5_UI_09
  Scenario: Username with special characters
    Given the Guest opens the Client registration page
    When the Guest submits registration details with username "nimal-01", email "m5-u09@test.com", password "Secret@123", and confirmation "Secret@123"
    Then the registration page should show these messages:
      | Username can only contain letters, numbers and underscores |

  @M5_UI_10
  Scenario: Admin username and email are reserved
    Given the Guest opens the Client registration page
    When the Guest submits registration details with username "admin", email "admin@qatraining.local", password "Secret@123", and confirmation "Secret@123"
    Then the registration page should show these messages:
      | Username is already taken |
      | Email is already registered |

  @M5_UI_11
  Scenario: Inactive account username is reserved
    Given the Guest opens the Client registration page
    When the Guest submits registration details with username "m5_inactive", email "m5_u11@test.com", password "Secret@123", and confirmation "Secret@123"
    Then the registration page should show these messages:
      | Username is already taken |

  @M5_UI_12
  Scenario: Weak password
    Given the Guest opens the Client registration page
    When the Guest submits registration details with username "m5_u12", email "m5_u12@test.com", password "abcdefg1", and confirmation "abcdefg1"
    Then the registration page should show these messages:
      | Password must contain at least one uppercase letter, one lowercase letter and one number |

  @M5_UI_13
  Scenario: Confirm password does not match
    Given the Guest opens the Client registration page
    When the Guest submits registration details with username "m5_u13", email "m5_u13@test.com", password "Secret@123", and confirmation "Secret@124"
    Then the registration page should show these messages:
      | Passwords do not match |

  @M5_UI_14
  Scenario: Successful registration
    Given the Guest opens the Client registration page
    When the Guest submits registration details using unique account data
    Then the registration should redirect to the Client login page with the success message

  @M5_UI_15
  Scenario: Logged-in Client opens Registration
    Given the Client is logged in with the default credentials
    When the Guest opens the Client path "/client/register"
    Then the logged-in Client should be redirected to the Plant Catalog

  @REG-BUG-03
  Scenario: Unsafe return address does not leave the Client App after registration and login
    Given the Guest opens registration with the unsafe return address
    When the Guest submits registration details using unique account data
    Then the registration should redirect to the Client login page with the success message
    When the Client logs in on the current registration redirect
    Then the logged-in Client should be redirected to the Plant Catalog
