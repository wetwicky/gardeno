@US-APP-41
Feature: Garden Map canvas selection and navigation
  Scenario: The gardener can select objects from an accessible object list
    Given the gardener has a Garden Map named "Selection garden" with a Growing Area and Bed
    When the gardener opens the object list
    Then the Growing Area and Bed are available as labeled choices
    When the gardener taps the Bed on the canvas
    Then the Bed is selected directly
    When the gardener taps the Growing Area outside the Bed
    Then the Growing Area is selected directly
    When the gardener selects the Bed from the object list
    Then the Bed selection is visible and its geometry is unchanged

  Scenario: A tap selects the most specific visible object and offers alternatives
    Given the gardener has a Garden Map named "Overlap garden" with an overlapping planting
    When the gardener taps the visible planting
    Then the Planting is selected ahead of its Group and containers
    When the gardener chooses its Group, Bed, and Growing Area
    Then each chosen object is visibly selected
    When the gardener taps between the Group members
    Then the whole Planting Group is selected directly

  Scenario: Navigation remains session-local and has accessible alternatives
    Given the gardener has a Garden Map named "Session garden" with a Growing Area and Bed
    When the gardener zooms and pans the map
    Then the fitted view and selection focus controls are available
    When the gardener opens another map and returns
    Then the first map retains its viewport and stored dimensions

  Scenario: Pinch zoom and an empty-canvas pan are navigation only
    Given the gardener has a Garden Map named "Pinch garden" with a Growing Area and Bed
    When the gardener pinches the map to zoom
    Then the viewport changes without changing the Bed dimensions

  Scenario: Dragging empty canvas pans without selecting or changing the garden
    Given the gardener has a Garden Map named "Pan garden" with a Growing Area and Bed
    When the gardener drags empty canvas to pan
    Then the canvas pans without moving or deselecting the Bed
