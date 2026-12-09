@scaffold
Feature: The season rolls over on 1 January (ADR 0007)
  Scaffold check that Cucumber-JVM drives :core. Not a story scenario.

  Scenario: 31 December is still the old season
    Given today is 31 December 2026 in America/Toronto
    When the app picks the current season
    Then the season is 2026

  Scenario: 1 January starts the new season
    Given today is 1 January 2027 in America/Toronto
    When the app picks the current season
    Then the season is 2027
