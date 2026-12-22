@US-APP-28
Feature: See why a date was chosen
  Scenario: Tapping the tomato transplant line explains its dates, rule and source
    Given the gardener has selected Tomates, with last frost = 29 April
    When they tap the tomato transplant line in the calendar
    Then they see the dates in words, the rule that produced them and the source of that rule
    And the dates shown are the same as on the calendar line
    And they can close it and return to the calendar where they were
