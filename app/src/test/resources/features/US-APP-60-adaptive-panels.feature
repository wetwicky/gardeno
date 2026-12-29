@US-APP-60
Feature: Protect properties when changing workspace panels
  Scenario: Switching panels preserves or discards a changed draft deliberately
    Given the gardener has a Garden Map named "Panel draft" with an overlapping planting
    When the gardener passively selects "bed:North"
    And the gardener opens the selected object properties
    And the gardener changes the Bed width without applying
    And the gardener switches to the display panel
    Then closing properties offers Apply, Discard, or Stay
    When the gardener keeps the property draft
    Then the changed Bed width remains in the open inspector
    When the gardener switches to the display panel
    And the gardener abandons the property draft
    And the gardener opens the selected object properties
    Then the selected object property "width" contains "1"

  Scenario: Invalid fields cannot be applied while switching panels
    Given the gardener has a Garden Map named "Invalid panel draft" with an overlapping planting
    When the gardener passively selects "bed:North"
    And the gardener opens the selected object properties
    And the gardener enters an invalid Bed width
    And the gardener switches to the display panel
    And the gardener applies the pending property draft
    Then the invalid draft remains for correction

  Scenario: Applying a changed draft before switching saves it
    Given the gardener has a Garden Map named "Applied panel draft" with an overlapping planting
    When the gardener passively selects "bed:North"
    And the gardener opens the selected object properties
    And the gardener changes the Bed width without applying
    And the gardener switches to the display panel
    And the gardener applies the pending property draft
    And the gardener opens the selected object properties
    Then the selected object property "width" contains "2"
