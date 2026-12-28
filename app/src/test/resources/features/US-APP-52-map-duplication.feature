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
