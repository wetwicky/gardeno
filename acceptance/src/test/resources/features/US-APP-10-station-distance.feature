@US-APP-10
Feature: US-APP-10 Understand a station's distance
  No numerical frost-date error margin is available; distance alone does not determine reliability.
  The unavailable-margin message is checked on the Dates de gel screen.

  Background:
    Given the frost data holds the story example stations

  Scenario: A distant place receives the nearest complete station and its distance
    Given suggested dates are shown for the place "Lieu Fictif"
    When the app shows the suggestion
    Then it shows the station "STATION FICTIVE SANS MOYENNE"
    And the station is between 222.3 and 222.5 km away
    And last frost reads "20 mai — médiane 1960–2000"
    And first frost reads "20 septembre — médiane 1960–2000"

  Scenario: The gardener can enter dates instead of using the suggestion
    Given suggested dates are shown for the place "Lieu Fictif"
    When the gardener types last frost = 29 April and first frost = 14 October
    Then the garden uses last frost = 29 April and first frost = 14 October
    And both frost dates are typed dates, with no station, statistic or zone
