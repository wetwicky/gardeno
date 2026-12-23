@US-APP-10
Feature: Understand the reliability of suggested frost dates
  Scenario: A distant place receives an AAFC grid estimate and can choose station dates
    Given the gardener opens the frost dates screen
    When the gardener chooses the place "Lieu Fictif"
    Then the screen shows the grid estimate, station alternative, distance, dates, statistics and period
    And the screen says AAFC publishes no numerical error margin for the grid
    When the gardener enters 29 April and 14 October instead
    Then the screen uses those typed dates
