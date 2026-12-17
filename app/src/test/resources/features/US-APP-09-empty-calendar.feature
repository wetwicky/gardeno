@US-APP-09
Feature: The empty in-app calendar
  Scenario: A gardener with no selected crops sees a hint
    Given no crop is selected and the gardener has entered frost dates
    When the gardener opens the in-app calendar
    Then the calendar shows its season and asks the gardener to select a crop
