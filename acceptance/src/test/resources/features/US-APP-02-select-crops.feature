@US-APP-02
Feature: US-APP-02 Select the crops I want to plant
  The garden is the set of crops the gardener selected in the catalog.

  Background:
    Given the catalog is visible and no crop is selected

  Scenario: Selecting crops puts exactly those crops in the garden
    When the gardener selects Tomates, Radis and Ail
    Then the garden contains exactly Ail, Radis and Tomates
    And Pois is not in the garden

  Scenario: Deselecting a crop removes only that crop
    Given the gardener selects Tomates, Radis and Ail
    When the gardener deselects Radis
    Then the garden contains exactly Ail and Tomates
    And Radis is not in the garden

  Scenario: A crop that was never selected does not appear in the garden or export
    When the gardener selects Tomates and Ail
    Then Pois is not in the garden
    When the gardener exports the selected crops for last frost 29 April and first frost 14 October
    Then the export contains Tomates and Ail but not Pois
