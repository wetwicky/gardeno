@US-APP-06
Feature: Help the gardener export a calendar
  Scenario: Explain Google Calendar import and prevent an empty export
    Given the gardener opens the calendar without selecting crops
    Then the screen explains how Google Calendar imports ICS files
    And exporting an empty garden is disabled
