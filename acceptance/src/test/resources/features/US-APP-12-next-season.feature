@US-APP-12
Feature: US-APP-12 Browse to the next season
  Scenario: Preview next season without changing the saved garden
    Given today is 15 March 2026 in America/Toronto
    And the gardener has selected Tomates and Ail
    And last frost = 29 April and first frost = 14 October
    And they have opened the calendar in the app
    When they preview the next season
    Then the calendar shows the 2027 season
    And the bar tomatoes:transplant is on 3 June 2027
    And the bar garlic:plant runs from 14 October 2027 to 4 November 2027
    And the calendar has no row for Pois
    And the saved garden is unchanged
    When they return to the current season
    Then the calendar shows the 2026 season
    And the bar tomatoes:transplant is on 3 June 2026
    And the saved garden is unchanged
