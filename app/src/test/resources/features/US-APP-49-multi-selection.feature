@US-APP-49
Feature: Move a temporary multiple selection
  Scenario: Toggle and clear the temporary selection
    Given the gardener has a Garden Map named "Multiple garden" with a Growing Area, Bed, and Planting
    When the gardener toggles multiple selection membership
    Then the count changes and Clear removes the selection

  Scenario: Marquee contains only complete objects and tapping toggles membership
    Given the gardener has a Garden Map named "Marquee garden" with a Growing Area, Bed, and Planting
    When the gardener uses the marquee around part and then all of the Planting
    Then only the fully enclosed Planting is selected and tapping toggles it

  Scenario: A nested selection moves together and undo and redo restore the arrangement
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener moves the Bed, Group and member together numerically
    Then their movement is one reversible edit

  Scenario: Invalid and interrupted multiple moves leave the arrangement unchanged
    Given the gardener has a Garden Map named "Rejected garden" with a Growing Area, Bed, and Planting
    When the gardener attempts invalid and interrupted multiple movements
    Then the Planting retains its original coordinate

  Scenario: Dragging a nested selection moves it once
    Given the gardener has a Garden Map named "Bulk drag garden" with a Growing Area, Bed, and Planting
    When the gardener drags the selected Bed and its Planting
    Then the Planting moved once and can be undone

  Scenario: One invalid Planting rejects a mixed bulk move
    Given the gardener has a Garden Map named "Atomic garden" with a Growing Area, Bed, and Planting
    When the gardener moves two Plantings where only one would leave the Bed
    Then both Plantings retain their original coordinates

  Scenario: Switching from multiple selection to placement cancels the selection
    Given the gardener has a Garden Map named "Modes garden" with a Growing Area, Bed, and Planting
    When the gardener starts and cancels placement from multiple selection
    Then the original Planting is still available and the temporary selection is cleared

  Scenario: Empty-canvas dragging still pans outside multiple selection
    Given the gardener has a Garden Map named "Normal pan garden" with a Growing Area and Bed
    When the gardener drags empty canvas to pan
    Then the canvas pans without moving or deselecting the Bed

  Scenario: Numeric multiple movement uses the displayed units
    Given the gardener has a Garden Map named "Imperial bulk garden" with a Growing Area, Bed, and Planting
    When the gardener moves the Bed and Planting one foot east
    Then the Planting has moved 0.3048 metres

  Scenario: A rotated Planting must be fully enclosed and keeps its orientation when moved
    Given the gardener has a Garden Map named "Rotated selection" with a Growing Area, Bed, and Planting
    When the gardener selects and moves a rotated Planting using a marquee
    Then its orientation and the movement remain reversible
