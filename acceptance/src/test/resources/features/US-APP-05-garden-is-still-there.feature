@US-APP-05
Feature: US-APP-05 My garden is still there the next time I open the app
  Closing and opening the app is a new GardenService on the same garden.json file (ADR 0004).

  Background:
    Given a saved garden where the gardener selected Tomates and Ail
    And they set last frost to 29 April and first frost to 14 October
    And they see a tomato transplant on 3 June

  Scenario: The garden is unchanged after closing and opening the app
    When they close the app and open it again without changing anything
    Then Tomates and Ail are still selected
    And the frost dates are still 29 April and 14 October
    And the tomato transplant is still 3 June

  Scenario: A frost date changed after reopening recalculates the dates
    Given they close the app and open it again without changing anything
    When they change last frost to 11 May
    Then the tomato transplant is now 15 June
    When they close the app and open it again without changing anything
    Then the tomato transplant is still 15 June

  Scenario: A crop selection changed after reopening recalculates the dates
    Given they close the app and open it again without changing anything
    When they deselect Ail
    Then the garden calendar shows only Tomates
    When they close the app and open it again without changing anything
    Then the garden calendar shows only Tomates
