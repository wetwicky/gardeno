@US-APP-46
Feature: Planting canopy orientation
  Scenario: Exact canopy edits are atomic and reversible
    Given the gardener has a Garden Map named "Canopy garden" with a Growing Area, Bed, and Planting
    When the gardener applies exact canopy dimensions and orientation
    Then the dimensions and orientation can be undone and redone together

  Scenario: Canopy handles resize and rotate reversibly
    Given the gardener has a Garden Map named "Handle garden" with a Growing Area, Bed, and Planting
    When the gardener drags the canopy width handle
    Then the canopy width changes and Undo restores it
    When the gardener drags the canopy height handle
    Then the canopy height changes and Undo restores it

  Scenario: Rotation handle creates one undoable change
    Given the gardener has a Garden Map named "Rotation garden" with a Growing Area, Bed, and Planting
    When the gardener turns the rotation handle
    Then the Planting angle changes and Undo restores it

  Scenario: Cancelled resize is never saved
    Given the gardener has a Garden Map named "Cancelled canopy" with a Growing Area, Bed, and Planting
    When the gardener interrupts a canopy resize
    Then the canopy size remains unchanged with no resize history entry

  Scenario: Invalid canopy sizes are previewed but not saved
    Given the gardener has a Garden Map named "Invalid canopy" with a Growing Area, Bed, and Planting
    When the gardener previews an invalid canopy width
    Then the invalid canopy is rejected without a resize history entry

  Scenario: A second pointer interrupts an unfinished resize
    Given the gardener has a Garden Map named "Interrupted canopy" with a Growing Area, Bed, and Planting
    When the gardener interrupts a resize with a second pointer
    Then the canopy size remains unchanged with no resize history entry
