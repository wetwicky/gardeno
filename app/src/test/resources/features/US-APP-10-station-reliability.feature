@US-APP-10
Feature: Understand the reliability of suggested frost dates
  Scenario: A distant station's suggestion explains its uncertainty and allows typed dates
    Given the gardener opens the frost dates screen
    When the gardener chooses the place "Lieu Fictif"
    Then the screen shows the station, distance, dates, statistics and period
    And the screen explains that a numerical error margin is unavailable and distance alone does not determine reliability
    When the gardener enters 29 April and 14 October instead
    Then the screen uses those typed dates
