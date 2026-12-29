@US-APP-57
Feature: Use the immersive Garden Maps workspace
  Scenario: Keep canvas and recovery controls available with an empty plan
    Given the gardener enters the immersive Garden Maps workspace
    Then the canvas and recovery controls remain available without navigation tabs
    When the gardener opens the "plans" workspace menu
    Then an invitation and map-name field are available with the canvas

  Scenario Outline: Each right-rail command opens its workspace menu
    Given the gardener enters the immersive Garden Maps workspace
    When the gardener opens the "<menu>" workspace menu
    Then the "<menu>" workspace menu is active

    Examples:
      | menu       |
      | add        |
      | properties |
      | objects    |
      | plans      |
      | display    |
