@US-APP-09
Feature: US-APP-09 See my garden plan in a built-in calendar
  The Calendrier is a season timeline: one bar per planting window on a day axis (ADR 0008).
  A bar is named <cropId>:<step>, as the screen tags it bar:<cropId>:<step>; a later window with the same step gets :2, :3.
  The empty-calendar hint also has an app-level Cucumber scenario.

  Scenario: The story garden shows its windows as bars
    Given the gardener has selected Tomates and Ail
    And last frost = 29 April and first frost = 14 October
    When they open the calendar in the app
    Then the calendar draws exactly these bars:
      | tomatoes:indoor-start | 22 April   | 22 April   |
      | tomatoes:transplant   | 3 June     | 3 June     |
      | garlic:plant          | 14 October | 4 November |
    And the bar garlic:plant covers 22 days
    And the calendar has no row for Pois

  Scenario: A window of several days is one bar covering every day
    Given the gardener has selected Pois
    And last frost = 29 April and first frost = 14 October
    When they open the calendar in the app
    Then the calendar draws exactly these bars:
      | peas:sow | 1 April | 29 April |
    And the bar peas:sow covers 29 days

  Scenario: New frost dates and a new crop selection show without export or refresh
    Given the gardener has selected Tomates and Ail
    And last frost = 29 April and first frost = 14 October
    And they have opened the calendar in the app
    When the frost dates change to last frost = 11 May and first frost = 5 October
    And the gardener removes Ail and selects Pois
    And they return to the calendar
    Then the calendar draws exactly these bars:
      | peas:sow              | 13 April | 11 May  |
      | tomatoes:indoor-start | 4 May    | 4 May   |
      | tomatoes:transplant   | 15 June  | 15 June |
    And the calendar has no row for Ail

  Scenario: No crop selected gives an empty calendar with a hint
    Given last frost = 29 April and first frost = 14 October
    When they open the calendar in the app
    Then the calendar is empty and asks to select at least one crop

  # ADR 0007: the season rolls over on 1 January in America/Toronto. Separate scenarios, one per side of the boundary.
  Scenario: On 31 December 2026 the calendar shows the 2026 season
    Given today is 31 December 2026 in America/Toronto
    And the gardener has selected Tomates and Ail
    And last frost = 29 April and first frost = 14 October
    When they open the calendar in the app
    Then the calendar shows the 2026 season
    And the bar tomatoes:transplant is on 3 June 2026
    And the bar garlic:plant runs from 14 October 2026 to 4 November 2026

  Scenario: On 1 January 2027 the calendar shows the 2027 season
    Given today is 1 January 2027 in America/Toronto
    And the gardener has selected Tomates and Ail
    And last frost = 29 April and first frost = 14 October
    When they open the calendar in the app
    Then the calendar shows the 2027 season
    And the bar tomatoes:transplant is on 3 June 2027
    And the bar garlic:plant runs from 14 October 2027 to 4 November 2027
