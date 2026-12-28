@US-APP-52
Feature: Duplicate a Garden Map
  Scenario: Cancel or finish a copy and undo and redo its creation
    Given the gardener has a Garden Map named "Original" with a Growing Area, Bed, and Planting
    When the gardener cancels map duplication
    Then no copied map is created
    When the gardener duplicates the map as "Copy"
    Then the copied map contains the original plan
    When the gardener undoes the copied map
    Then only the original map remains
    When the gardener redoes the copied map
    Then the copied map contains the original plan
    When the gardener edits the copied Planting
    Then the original Planting remains unchanged
    When the gardener reopens the Garden Map
    Then the copied Planting retains its independent edit

  Scenario: Starting a Bed transfer cancels an unfinished map copy
    Given the gardener creates a Garden Map for placement
    And the gardener finishes the Growing Area rectangle
    And the gardener previews a Bed outside the Growing Area
    And the gardener places that Bed inside the Growing Area
    And the gardener positions a Planting preview inside that Bed
    And the gardener creates a second Bed for transfer
    When the gardener starts a map duplication draft
    And the gardener previews moving the Planting to the second Bed
    Then the map copy draft is cancelled before the transfer
    When the gardener duplicates the map as "After cancelled transfer"
    Then the copied map named "After cancelled transfer" contains the original untransferred Planting

  Scenario: Duplicating cancels an unfinished Bed transfer
    Given the gardener creates a Garden Map for placement
    And the gardener finishes the Growing Area rectangle
    And the gardener previews a Bed outside the Growing Area
    And the gardener places that Bed inside the Growing Area
    And the gardener positions a Planting preview inside that Bed
    And the gardener creates a second Bed for transfer
    When the gardener previews moving the Planting to the second Bed
    And the gardener duplicates the map as "After transfer"
    Then the copied map named "After transfer" contains the original untransferred Planting

  Scenario: Switching between map and selection copies cancels unfinished drafts
    Given the gardener has a Garden Map named "Original" with a Growing Area, Bed, and Planting
    When the gardener starts a map duplication draft
    And the gardener starts a selection copy instead
    Then the map copy draft is cancelled before the selection copy
    When the gardener duplicates the map as "After selection preview"
    Then the map copy contains only the original Planting
