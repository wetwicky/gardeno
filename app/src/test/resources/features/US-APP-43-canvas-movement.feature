@US-APP-43
Feature: Move selected Garden Map objects
  Scenario: Dragging a selected Planting commits one reversible movement
    Given the gardener has a Garden Map named "Movement garden" with a Growing Area, Bed, and Planting
    When the gardener drags the selected Planting from 0.5 to 0.9 metres
    Then the moved Planting can be undone and redone

  Scenario: An interrupted drag leaves the Planting and history unchanged
    Given the gardener has a Garden Map named "Interrupted garden" with a Growing Area, Bed, and Planting
    When the gardener interrupts a Planting drag
    Then the Planting remains at its original location without a movement history entry

  Scenario: Exact Bed coordinates move its contents together
    Given the gardener has a Garden Map named "Exact movement garden" with a Growing Area, Bed, and Planting
    When the gardener moves the Bed east using its exact coordinate
    Then the Planting follows and Undo restores both

  Scenario: Dragging an unselected Planting pans until it is tapped
    Given the gardener has a Garden Map named "Tap first garden" with a Growing Area, Bed, and Planting
    When the gardener drags the unselected Planting and then taps it
    Then the Planting has not moved and can be dragged after selection

  Scenario: Invalid movement is previewed but rejected without a history entry
    Given the gardener has a Garden Map named "Invalid movement garden" with a Growing Area, Bed, and Planting
    When the gardener previews a Planting outside its Bed
    Then the preview is invalid and releasing restores the saved Planting

  Scenario: Dragging at a different zoom uses real-world coordinates
    Given the gardener has a Garden Map named "Zoom movement garden" with a Growing Area, Bed, and Planting
    And the Planting is positioned at one metre north
    When the gardener zooms in and drags the Planting by 0.4 metres
    Then the Planting coordinate is 0.9 metres

  Scenario: Dragging a selected Planting Group carries both members
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener drags the selected Group east
    Then both Group members move by the same distance
