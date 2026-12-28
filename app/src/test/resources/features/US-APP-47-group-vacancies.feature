@US-APP-47
Feature: Planting Group vacancies
  Scenario: Show planned capacity and active members separately
    Given the gardener has a Garden Map with a two-member Planting Group
    Then the Group inspector shows capacity and active membership
    When the gardener deletes the second Group member
    Then the Group has one active member and the original capacity
    When the gardener cancels then confirms a layout reset
    Then reset fills the vacancy and Undo restores it
    When the gardener reduces occupied capacity
    Then removal is confirmed and the capacity change can be undone
    When the gardener detaches the second Group member
    Then it remains a Planting and Undo restores its membership
    When the gardener deletes every Group member
    Then the empty Group can be reset and undone
    When the gardener removes the first member and changes Group spacing
    Then the remaining member retains its layout position
    When the gardener reduces capacity using the Group form
    Then the form confirms the affected occupied position
