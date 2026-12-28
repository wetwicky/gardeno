@US-APP-42
Feature: Garden Map contextual inspector and reversible edits
  Scenario: Inspector edits remain drafts until atomic Apply and support Undo and Redo
    Given the gardener has a Garden Map named "Inspector garden" with a Growing Area, Bed, and Planting
    When the gardener inspects the selected Planting
    Then the inspector shows precise fields while the canvas remains visible
    When the gardener enters an incomplete coordinate draft
    Then the saved coordinate remains unchanged and Apply is disabled
    When the gardener discards the inspector draft
    Then the saved coordinate returns with no unapplied draft
    When the gardener applies an inspector coordinate edit
    Then the edit is committed as one Undo action
    When the gardener undoes and redoes the inspector edit
    Then the inspector shows the redone coordinate

  Scenario: Map switches resolve a draft with Apply, Discard, or Stay
    Given the gardener has a Garden Map named "Map switch garden" with a Planting and a second map
    When the gardener edits the Planting without applying
    Then switching maps offers Apply, Discard, or Stay
    When the gardener stays on the current map
    Then the Planting draft remains visible on the original map
    When the gardener switches maps and applies the draft
    Then the second map is selected
    When the gardener returns to the original map and discards another draft
    Then the first applied value is still saved

  Scenario: Planting Group layout properties edit through the shared transaction
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener inspects the Planting Group
    Then the inspector shows its count, columns, spacing, and orientation
    When the gardener applies a Group orientation edit
    Then the Group edit is available to Undo
    When the gardener undoes the Group edit
    Then the original Group orientation is restored
