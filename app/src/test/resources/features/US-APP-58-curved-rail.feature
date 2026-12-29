Feature: US-APP-58 Browse an accessible curved menu rail

  Scenario: Rail commands remain reachable without navigating the map
    Given the gardener has an empty Garden Map open in the immersive workspace
    When the gardener scrolls the menu rail to its last command
    Then all five menu commands remain accessible in their stable order
    And browsing the rail leaves the map view and selection unchanged
