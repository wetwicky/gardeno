@US-APP-45
Feature: Protect exact boundary edge drafts
  Scenario: Leaving an unapplied edge offset asks the gardener what to do
    Given the gardener has a Garden Map named "Edge draft garden" with a Growing Area, Bed, and Planting
    When the gardener enters an edge offset without applying it
    Then closing the inspector offers draft resolution
