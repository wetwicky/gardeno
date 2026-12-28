@US-APP-53
Feature: Deliberate Bed transfer
  Scenario: An independent Planting is previewed before its reversible transfer
    Given the gardener creates a Garden Map for placement
    And the gardener finishes the Growing Area rectangle
    And the gardener previews a Bed outside the Growing Area
    And the gardener places that Bed inside the Growing Area
    And the gardener positions a Planting preview inside that Bed
    And the gardener creates a second Bed for transfer
    When the gardener previews moving the Planting to the second Bed
    Then the transfer can be completed and undone

  Scenario: Invalid and cancelled transfers leave the original Planting saved
    Given the gardener creates a Garden Map for placement
    And the gardener finishes the Growing Area rectangle
    And the gardener previews a Bed outside the Growing Area
    And the gardener places that Bed inside the Growing Area
    And the gardener positions a Planting preview inside that Bed
    And the gardener creates a second Bed for transfer
    When the gardener previews moving the Planting to the second Bed
    And the gardener rejects and cancels an invalid transfer
    Then reopening keeps the original Planting position

  Scenario: An interrupted preview does not save the transfer
    Given the gardener creates a Garden Map for placement
    And the gardener finishes the Growing Area rectangle
    And the gardener previews a Bed outside the Growing Area
    And the gardener places that Bed inside the Growing Area
    And the gardener positions a Planting preview inside that Bed
    And the gardener creates a second Bed for transfer
    When the gardener previews moving the Planting to the second Bed
    Then reopening cancels the unfinished transfer

  Scenario: A detached member leaves a vacancy when its Group is moved
    Given the gardener creates a Garden Map for placement
    And the gardener finishes the Growing Area rectangle
    And the gardener previews a Bed outside the Growing Area
    And the gardener places that Bed inside the Growing Area
    And the gardener finishes a grid Group in the Bed
    And the gardener creates a second Bed for transfer
    When the gardener detaches a member and moves the Group
    Then the Group and its vacancy move together and can be undone

  Scenario: A member must be detached before it can move independently
    Given the gardener creates a Garden Map for placement
    And the gardener finishes the Growing Area rectangle
    And the gardener previews a Bed outside the Growing Area
    And the gardener places that Bed inside the Growing Area
    And the gardener finishes a grid Group in the Bed
    And the gardener creates a second Bed for transfer
    When the gardener detaches and transfers one member
    Then Undo restores the detached member and its source vacancy
