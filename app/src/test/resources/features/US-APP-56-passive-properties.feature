@US-APP-56
Feature: Select Garden Map objects before deliberately opening properties
  Scenario Outline: Each object opens properties only when requested
    Given the gardener has a Garden Map named "Passive object" with an overlapping planting
    When the gardener passively selects "<object>"
    Then one property button is available without an inspector
    When the gardener opens the selected object properties
    Then the selected object property "<field>" contains "<value>"
    When the gardener closes selected object properties
    Then the object remains selected without an inspector

    Examples:
      | object             | field | value |
      | area               | width | 4     |
      | bed:North          | width | 1     |
      | planting:0         | width | 0,1   |
      | group:0            | count | 2     |

  Scenario: A temporary multi-selection has one deliberate property entry
    Given the gardener has a Garden Map named "Common properties" with an overlapping planting
    When the gardener selects a Bed and Planting in multiple selection
    Then one property button is available without an inspector
    When the gardener opens the common selection properties
    Then common editing actions are available without creating a Planting Group
    When the gardener closes common selection properties
    Then both objects remain selected without an open property menu

  Scenario: Closing changed fields protects the draft and preserves selection
    Given the gardener has a Garden Map named "Protected properties" with an overlapping planting
    When the gardener passively selects "bed:North"
    And the gardener opens the selected object properties
    And the gardener changes the Bed width without applying
    And the gardener closes selected object properties
    Then closing properties offers Apply, Discard, or Stay
    When the gardener keeps the property draft
    Then the changed Bed width remains in the open inspector
    When the gardener closes selected object properties
    And the gardener abandons the property draft
    Then the object remains selected without an inspector
    When the gardener opens the selected object properties
    Then the selected object property "width" contains "1"
