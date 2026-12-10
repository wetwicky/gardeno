@US-APP-03
Feature: US-APP-03 Set last frost and first frost from location, a place, or a date I enter
  Station figures come from a test fixture that holds only the story examples (ADR 0002, option 1).
  The real ECCC dataset is generated locally and is never committed.

  Background:
    Given the frost data holds the story example stations

  Scenario: Accepting the dates suggested for my location
    Given the frost service resolves my current location to Montréal Trudeau
    When the gardener accepts the suggested dates
    Then the garden uses last frost = 29 April and first frost = 14 October

  # L'Ancienne-Lorette, not Québec: the city of Québec's nearest station is not Jean Lesage, L'Ancienne-Lorette's is
  # (1.3 km). The nearest station stays the rule, with no preferred-station table (Archie, point 13).
  Scenario: Confirming a place
    Given the gardener chooses the place "L'Ancienne-Lorette", which resolves to Québec Jean Lesage
    When they confirm that place
    Then the garden uses last frost = 11 May and first frost = 5 October

  Scenario Outline: Typed dates win over the suggestion
    Given suggested dates are shown for <origin>
    When the gardener types last frost = <typed LF> and first frost = <typed FF>
    Then the garden uses last frost = <typed LF> and first frost = <typed FF>
    And both frost dates are typed dates, with no station, statistic or zone

    Examples:
      | origin                         | typed LF | typed FF   |
      | the place "L'Ancienne-Lorette" | 29 April | 14 October |
      | my current location            | 2 May    | 1 October  |

  # Crop calculations arrive with US-APP-04; its scenarios read the frost dates set here.

  Scenario: The suggestion shows the station, the statistic and the period of each date
    Given the frost service resolves my current location to Montréal Trudeau
    When the app shows the suggestion
    Then it shows the station "MONTREAL TRUDEAU (AIRPORT)"
    And last frost reads "29 avril — médiane 1947–2012"
    And first frost reads "14 octobre — moyenne, normale 1991–2020"
    And no date labelled as a median is called a "1991–2020" normal
