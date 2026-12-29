@US-APP-54
Feature: Optional measurement grid
  Scenario: Snapping a Planting drag is reversible
    Given the gardener has a Garden Map named "Grid garden" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener drags the selected Planting from 0.5 to 0.9 metres
    Then the snapped Planting is at one metre and can be undone

  Scenario: Snapping a canopy width handle is reversible
    Given the gardener has a Garden Map named "Grid canopy" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener drags the canopy width handle by 0.3 metres
    Then the canopy width changes and Undo restores it

  Scenario: Snapping a canopy height handle is reversible
    Given the gardener has a Garden Map named "Grid height" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener drags the canopy height handle by 0.3 metres
    Then the canopy height changes and Undo restores it

  Scenario: The measurement grid does not constrain rotation
    Given the gardener has a Garden Map named "Grid rotation" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener turns the rotation handle
    Then the Planting angle changes and Undo restores it

  Scenario: The measurement grid does not constrain Group rotation
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener enables a quarter metre measurement grid
    And the gardener turns the Group rotation handle by 37 degrees
    Then the Group rotation is not snapped and can be undone

  Scenario: A rotated canopy handle snaps without changing orientation
    Given the gardener has a Garden Map named "Grid rotated canopy" with a Growing Area, Bed, and Planting
    When the gardener sets the Planting orientation to 45 degrees
    And the gardener enables a quarter metre measurement grid
    And the gardener drags the rotated canopy width handle
    Then the rotated canopy snaps along its axis and can be undone

  Scenario: Snapping a Bed edge is reversible without moving its contents
    Given the gardener has a Garden Map named "Grid boundary" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener drags the Bed edge by 0.4 metres
    Then the Bed resize is reversible and its Planting stays fixed

  Scenario: Snapping a Bed vertex is reversible without moving its contents
    Given the gardener has a Garden Map named "Grid vertex" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener pans up to keep the Bed visible
    And the gardener drags the Bed vertex east by 0.4 metres
    Then the Bed resize is reversible and its Planting stays fixed

  Scenario: Snapping a polygon vertex uses its world coordinate
    Given the gardener has a Garden Map named "Grid polygon vertex" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener drags an added Bed vertex north
    Then the polygon vertex snaps to half a metre

  Scenario: Snapping a polygon edge translates both vertices together
    Given the gardener has a Garden Map named "Grid polygon edge" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener drags an added Bed edge north
    Then the polygon edge vertices snap to half a metre

  Scenario: Snapping a Growing Area carries its contents
    Given the gardener has a Garden Map named "Grid area" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener drags the Growing Area east by 0.4 metres
    Then the snapped Growing Area carries its contents and can be undone

  Scenario: Snapping a Group preserves member offsets
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener enables a quarter metre measurement grid
    And the gardener drags the selected Group east
    Then the snapped Group keeps its member offsets and can be undone

  Scenario: Snapping a Group preserves an adjusted member
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener adjusts a Group member before snapping
    And the gardener enables a quarter metre measurement grid
    And the gardener drags the selected Group east
    Then the snapped Group retains the adjusted member offset

  Scenario: Snapping an ancestor and descendant moves the selection only once
    Given the gardener has a Garden Map named "Grid selection" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener drags the selected Bed and its Planting
    Then the snapped nested selection moves once and can be undone

  Scenario: Snapping multiple independent Plantings preserves their separation
    Given the gardener has a Garden Map named "Grid independent selection" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener snaps two independent Plantings east
    Then the snapped Plantings keep their original separation and undo together

  Scenario: Zoom does not change real-world snapping
    Given the gardener has a Garden Map named "Grid zoom" with a Growing Area, Bed, and Planting
    And the Planting is positioned at one metre north
    When the gardener enables a quarter metre measurement grid
    And the gardener zooms in and drags the Planting by 0.4 metres
    Then the snapped Planting is at one metre and can be undone
    And the Planting remains at one metre north

  Scenario: Pan does not change real-world snapping
    Given the gardener has a Garden Map named "Grid pan" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener pans and drags the Planting by 0.4 metres
    Then the snapped Planting is at one metre and can be undone

  Scenario: An interrupted snapped drag is not saved
    Given the gardener has a Garden Map named "Cancelled grid" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener interrupts a Planting drag
    Then the Planting remains at its original location without a movement history entry

  Scenario: Invalid snapped movement is previewed but not committed
    Given the gardener has a Garden Map named "Invalid grid" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener previews a Planting outside its Bed
    Then the preview is invalid and releasing restores the saved Planting

  Scenario: A completed snapped drag survives reopening
    Given the gardener has a Garden Map named "Saved grid" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener drags the selected Planting from 0.5 to 0.9 metres
    Then the snapped Planting survives reopening

  Scenario: Changing display units keeps the same physical grid
    Given the gardener has a Garden Map named "Imperial grid" with a Growing Area, Bed, and Planting
    When the gardener enables a quarter metre measurement grid
    And the gardener switches the grid display to feet
    And the gardener drags the selected Planting from 0.5 to 0.9 metres
    Then switching back to metres keeps the snapped coordinate
