@US-APP-48
Feature: Planting Group rotation
  Scenario: Rotate the Group with its handle and undo
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener turns the Group rotation handle
    Then the Group angle changes and Undo restores it

  Scenario: An interrupted Group rotation creates no edit
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener interrupts Group rotation with a second pointer
    Then the Group angle remains unchanged without a rotation history entry

  Scenario: A cancelled Group rotation creates no edit
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener cancels the Group rotation gesture
    Then the Group angle remains unchanged without a rotation history entry

  Scenario: An exact Group angle preserves vacancies
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener deletes the second Group member
    And the gardener applies an exact Group rotation
    Then the vacancy survives rotation and one-step Undo and Redo

  Scenario: Exact rotation carries member position and orientation
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener applies an exact Group rotation
    Then the second member turns around the Group origin

  Scenario: Exact rotation retains very small valid Group measurements
    Given the gardener has a Group with very small valid spacing and canopy dimensions
    When the gardener applies an exact Group rotation
    Then the Group angle is ninety degrees
