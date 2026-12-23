@US-APP-09
Feature: The selected garden in the in-app calendar
  Scenario: Show selected crop windows and recalculate after changes
    Given the gardener selects Tomates and Ail, and enters last frost = 29 April and first frost = 14 October
    When they open the in-app calendar
    Then Tomates and Ail appear with the story dates, without Pois
    When they select Pois and return to the calendar
    Then Pois appears as one bar from 1 April to 29 April
    When they change last frost to 11 May, first frost to 5 October and remove Ail
    Then the calendar updates the tomato dates and removes Ail without a refresh

  Scenario: Navigate planting windows by month
    Given the gardener selects Tomates and Ail, and enters last frost = 29 April and first frost = 14 October
    When they open the in-app calendar
    Then the calendar shows February 2026 and cannot navigate to the previous month
    When they navigate to the next calendar month
    Then the calendar shows March 2026
    When they navigate to the previous calendar month
    Then the calendar shows February 2026
    When they navigate to the last calendar month
    Then the calendar shows November 2026 and cannot navigate further
