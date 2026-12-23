@US-APP-13
Feature: AAFC gridded frost estimates for distant places
  Scenario: A distant place can use an AAFC estimate or its nearest station dates
    Given the frost data includes the AAFC grid and station catalog
    And suggested dates are shown for the place "Lieu Fictif"
    When the app shows the suggestion
    Then the suggestion is a 10 km AAFC grid mean for 1991 through 2020
    And last frost reads "17 mai — moyenne, normale 1991–2020"
    And first frost reads "2 octobre — moyenne, normale 1991–2020"
    And the nearest station remains available as an alternative beyond 75 km
    When the gardener chooses the station alternative
    Then both suggested frost dates retain station provenance

  Scenario: The gardener can type dates instead of using the grid estimate
    Given the frost data includes the AAFC grid and station catalog
    And suggested dates are shown for the place "Lieu Fictif"
    When the gardener types last frost = 29 April and first frost = 14 October
    Then the garden uses last frost = 29 April and first frost = 14 October
    And both frost dates are typed dates, with no station, statistic or zone
