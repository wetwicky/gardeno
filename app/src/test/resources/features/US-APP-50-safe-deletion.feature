@US-APP-50
Feature: Confirm and recover Garden Map deletions
  Scenario: Cancel and confirm a nested bulk deletion
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener cancels and confirms deletion of a nested selection
    Then the complete Bed graph can be undone and redone

  Scenario: Delete an individual Group member without moving its neighbor
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener confirms deletion of one Group member
    Then the vacancy and surviving member can be undone, redone, and reopened

  Scenario: Delete a Growing Area with all its contents
    Given the gardener has a Garden Map with a two-member Planting Group
    When the gardener confirms deletion of the Growing Area
    Then the complete Growing Area graph can be undone and redone

  Scenario: Delete one standalone Planting
    Given the gardener has a Garden Map named "Single deletion" with a Growing Area, Bed, and Planting
    When the gardener confirms deletion of the standalone Planting
    Then the Planting deletion can be undone and redone
