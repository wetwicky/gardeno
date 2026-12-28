@US-APP-51
Feature: Duplicate a selection at an explicit destination
  Scenario: Cancel a Planting duplicate and then finish it
    Given the gardener has a Garden Map named "Copy garden" with a Growing Area, Bed, and Planting
    When the gardener previews and cancels a duplicate Planting
    Then a duplicate can be placed and undone

  Scenario: A single Planting copy survives redo and reopening
    Given the gardener has a Garden Map named "Single copy" with a Growing Area, Bed, and Planting
    When the gardener duplicates the selected Planting from the inspector
    Then the independent copy survives undo, redo, and reopening

  Scenario: Nested selections copy their contents only once
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener duplicates the Bed, Group, and member together
    Then the copied arrangement is one undoable edit

  Scenario: Copying a Group member retains its Group
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener places a copy of one Group member
    Then the copied Planting remains a Group member

  Scenario: Growing Areas cannot be copied within their map
    Given the gardener has a Garden Map named "Area copy" with a Growing Area, Bed, and Planting
    When the gardener attempts to duplicate a selection containing the Growing Area
    Then the Duplicate map guidance is shown and no preview starts

  Scenario: Invalid placement is rejected without creating a copy
    Given the gardener has a Garden Map named "Invalid copy" with a Growing Area, Bed, and Planting
    When the gardener previews an invalid duplicate destination
    Then finishing is disabled and cancellation leaves the Planting unchanged

  Scenario: Interrupting a preview creates no copy
    Given the gardener has a Garden Map named "Interrupted copy" with a Growing Area, Bed, and Planting
    When the gardener restarts during a duplicate preview
    Then only the original Planting is present
