@US-APP-44
Feature: Deliberate creation on a Garden Map
  Scenario: A Growing Area preview is cancelled or finished as one reversible saved edit
    Given the gardener creates a Garden Map for placement
    When the gardener cancels a Growing Area rectangle preview
    Then no Growing Area has been created
    When the gardener finishes the Growing Area rectangle
    Then the creation can be undone and redone
    When the gardener reopens the Garden Map
    Then the finished Growing Area is still visible

  Scenario: A custom Growing Area follows successive canvas vertices
    Given the gardener creates a Garden Map for placement
    When the gardener taps three Growing Area polygon vertices
    Then the polygon can be finished as a Growing Area

  Scenario: Polygon vertices can also be entered numerically
    Given the gardener creates a Garden Map for placement
    When the gardener enters three polygon coordinates
    Then the polygon has the entered first edge length

  Scenario: Switching maps cancels an unfinished placement
    Given the gardener creates a Garden Map for placement
    When the gardener switches maps during a rectangle preview
    Then returning to the first map shows no unfinished preview

  Scenario: A Bed rejects invalid containment before a grid Group is placed
    Given the gardener creates a Garden Map for placement
    And the gardener finishes the Growing Area rectangle
    When the gardener previews a Bed outside the Growing Area
    Then the invalid Bed is not saved
    When the gardener places that Bed inside the Growing Area
    And the gardener finishes a grid Group in the Bed
    Then the grid and its Plantings undo and redo together

  Scenario: A Planting preview is positioned on the canvas
    Given the gardener creates a Garden Map for placement
    And the gardener finishes the Growing Area rectangle
    And the gardener previews a Bed outside the Growing Area
    And the gardener places that Bed inside the Growing Area
    When the gardener positions a Planting preview inside that Bed
    Then the Planting finishes at that position
