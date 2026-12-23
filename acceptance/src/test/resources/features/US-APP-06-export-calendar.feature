@US-APP-06
Feature: Export the selected garden as a calendar
  Google Calendar import help and the disabled empty export are covered by an app-level Cucumber scenario.
  Scenario: Export one season with the same planting dates and stable identifiers
    Given the export garden has Tomates and Ail with last frost 29 April and first frost 14 October
    When the gardener exports the 2026 season
    Then the calendar file contains tomato dates 22 April and 3 June and garlic from 14 October to 4 November
    And the calendar file has no Pois or yearly recurrence
    And exporting the 2027 season uses the same event identifiers

  Scenario: Import the exported dates with an independent calendar reader
    Given the export garden has Tomates and Ail with last frost 29 April and first frost 14 October
    When the gardener exports the 2026 season
    Then an iCalendar reader imports the tomato dates and garlic planting window

  Scenario: Do not create a calendar when no crop is selected
    Given the export garden has no selected crops
    When the gardener exports the 2026 season
    Then no calendar file is produced
