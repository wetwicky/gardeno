@US-APP-61
Feature: Fit a Garden Map around workspace overlays
  Scenario: Fitting beside an open panel does not change the selected Bed
    Given the gardener has a Garden Map named "Overlay fit" with an overlapping planting
    When the gardener passively selects "bed:North"
    And the gardener fits the map with the display panel open
    Then the selected Bed remains clear of the display panel and rail
    When the gardener inspects and closes the selected Bed properties
    Then the fitted selection stays in place and the Bed width remains unchanged
