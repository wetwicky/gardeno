@US-APP-65
Feature: Reveal Planting footprints and supplied guidance on selection
  Scenario: Individual, Group and multi-selection describe the visible overlays
    Given the gardener has a Garden Map named "Selected overlays" with an overlapping planting
    When the gardener passively selects "area"
    Then the canvas describes 0 selected Plantings with guidance
    When the gardener passively selects "planting:0"
    Then the canvas describes 1 selected Plantings with guidance
    When the gardener passively selects "group:0"
    Then the canvas describes 2 selected Plantings with guidance
    When the gardener selects a Bed and Planting in multiple selection
    Then the canvas describes 1 selected Plantings with guidance
