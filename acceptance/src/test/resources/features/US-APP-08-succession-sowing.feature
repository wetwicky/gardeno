@US-APP-08
Feature: US-APP-08 Show succession sowing guidance
  Scenario: Cool-season crops show their first window and their succession pattern
    Given the gardener has selected Radis, Épinards, Laitue and Tomates
    And last frost = 29 April and first frost = 14 October
    When they open the calendar in the app
    Then the bar radish:sow runs from 29 April 2026 to 6 May 2026
    And the bar spinach:sow runs from 8 April 2026 to 6 May 2026
    And the calendar shows succession advice for Radis:
      """
      Semer toutes les 2 semaines jusqu'à la mi-juin, puis de nouveau de la fin août au début septembre.
      """
    And the calendar shows succession advice for Épinards:
      """
      Semer toutes les 2 à 3 semaines jusqu'à la mi-juin, puis de nouveau à la mi-août.
      """
    And the calendar shows succession advice for Laitue:
      """
      Semer toutes les 2 semaines.
      """
    And the calendar shows no succession advice for Tomates
