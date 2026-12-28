@US-APP-45
Feature: Rectangular corner handles
  Scenario: A corner resize preserves a rectangle and is atomic
    Given the gardener has a Garden Map named "Corner" with a Growing Area, Bed, and Planting
    When the gardener drags the Bed corner diagonally
    Then the Bed corner resize preserves its opposite corner and can be undone

  Scenario: A zoomed corner resize snaps both coordinates
    Given the gardener has a Garden Map named "Snapped corner" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener zooms and drags the Bed corner diagonally
    Then the snapped Bed corner resize preserves its opposite corner and can be undone

  Scenario: Cancelling a corner resize does not save it
    Given the gardener has a Garden Map named "Cancelled corner" with a Growing Area, Bed, and Planting
    When the gardener cancels a Bed corner resize
    Then the Bed resize is cancelled without an Undo entry
