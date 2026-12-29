@US-APP-45
Feature: Reshape Garden Map boundaries
  Scenario: A Bed edge resize leaves its Planting fixed and is undoable
    Given the gardener has a Garden Map named "Boundary garden" with a Growing Area, Bed, and Planting
    When the gardener resizes the selected Bed using its east edge handle
    Then the Bed resize is reversible and its Planting stays fixed

  Scenario: A Bed vertex can be edited with exact coordinates
    Given the gardener has a Garden Map named "Exact boundary garden" with a Growing Area, Bed, and Planting
    When the gardener changes the second Bed vertex to 1.5 metres east
    Then the exact Bed vertex is saved without moving its Planting

  Scenario: Vertices can be added and removed without dragging
    Given the gardener has a Garden Map named "Vertex actions garden" with a Growing Area, Bed, and Planting
    When the gardener adds a vertex on the first Bed edge and applies it
    Then the added vertex can be removed and undone

  Scenario: Invalid boundary geometry is previewed and rejected
    Given the gardener has a Garden Map named "Invalid boundary garden" with a Growing Area, Bed, and Planting
    When the gardener collapses the selected Bed edge in a preview
    Then releasing restores the previous Bed without an Undo entry

  Scenario: A self-intersecting polygon remains visible as an invalid preview
    Given the gardener has a Garden Map named "Intersecting boundary garden" with a Growing Area, Bed, and Planting
    When the gardener previews an intersecting Bed vertex
    Then the intersecting preview is rejected on release

  Scenario: An edge can move by an exact distance without dragging
    Given the gardener has a Garden Map named "Exact edge garden" with a Growing Area, Bed, and Planting
    When the gardener moves the Bed east edge by 0.25 metres numerically
    Then both edge vertices move by that distance

  Scenario: Cancelling a boundary gesture does not save it
    Given the gardener has a Garden Map named "Cancelled boundary garden" with a Growing Area, Bed, and Planting
    When the gardener interrupts a Bed edge resize
    Then the Bed resize is cancelled without an Undo entry

  Scenario: Boundary handles use real-world dimensions when zoomed
    Given the gardener has a Garden Map named "Zoom boundary garden" with a Growing Area, Bed, and Planting
    When the gardener zooms in before resizing the Bed
    And the gardener pans up to keep the Bed visible
    And the gardener resizes the Bed by half a metre
    Then the Bed width is one and a half metres

  Scenario: A handle can be grabbed outside its visible dot
    Given the gardener has a Garden Map named "Large handle garden" with a Growing Area, Bed, and Planting
    When the gardener drags near the Bed edge handle
    Then the Bed width is one and a half metres

  Scenario: A polygon vertex can be dragged
    Given the gardener has a Garden Map named "Polygon vertex garden" with a Growing Area, Bed, and Planting
    When the gardener drags an added Bed vertex north
    Then the moved vertex has the new coordinate

  Scenario: A polygon edge can be dragged
    Given the gardener has a Garden Map named "Polygon edge garden" with a Growing Area, Bed, and Planting
    When the gardener drags an added Bed edge north
    Then the two edge vertices have the new coordinate

  Scenario: A Growing Area cannot be shrunk outside its Bed
    Given the gardener has a Garden Map named "Containment boundary garden" with a Growing Area, Bed, and Planting
    When the gardener previews a Growing Area that excludes the Bed
    Then the containment preview is rejected on release
