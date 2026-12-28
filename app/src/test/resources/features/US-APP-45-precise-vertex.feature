@US-APP-45
Feature: Preserve precise boundary geometry
  Scenario: Adding a vertex splits the actual edge rather than rounded displayed coordinates
    Given the gardener has a Garden Map named "Precise vertex garden" with a Growing Area, Bed, and Planting
    When the gardener adds a vertex after setting a high precision coordinate
    Then the new midpoint retains that precision
