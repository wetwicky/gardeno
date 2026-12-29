@US-APP-59
Feature: Map gestures keep ownership and restore workspace commands
  Scenario: A placement pan can be cancelled without discarding its draft
    Given the gardener creates a Garden Map for placement
    When the gardener pans the shared rectangle placement canvas
    Then the workspace rail is unavailable during the gesture
    When the gardener cancels the map gesture
    Then the rail is immediately available and the placement draft remains

  Scenario: A map gesture crossing a rail command does not activate it
    Given the gardener creates a Garden Map for placement
    When the gardener drags the map across the Plans command
    Then Plans remains closed and can be opened deliberately
