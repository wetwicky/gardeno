@US-APP-04
Feature: US-APP-04 See personalized sowing and planting dates for my crops
  Dates follow the official MVP examples of the backlog (Fouine §3 offsets, tender transplant = last frost + 5 weeks).
  Each line reads the crop, its method and the day, as the Calendrier screen shows it.

  Background:
    Given the gardener has selected Pois, Radis, Haricots verts, Fraises, Tomates and Ail

  Scenario: Dates for last frost 29 April and first frost 14 October
    Given last frost = 29 April and first frost = 14 October
    When they open their garden calendar
    Then Pois (Semis direct) reads "Semis : du 1er avril au 29 avril"
    And Radis (Semis direct) reads "Semis : du 29 avril au 6 mai"
    And Haricots verts (Semis direct après le gel) reads "Semis : du 13 mai au 27 mai"
    And Fraises (Vivace : plants achetés, plantés une fois) reads "Plantation : du 1er avril au 15 avril"
    And Fraises shows the tip "Pour établir ou renouveler une fraisière, pas un semis annuel. La plantation d'automne n'est pas recommandée."
    And Tomates (Semis à l'intérieur, puis repiquage après le gel) reads "Semis à l'intérieur : le 22 avril" then "Repiquage : le 3 juin"
    And Ail (Plantation d'automne des caïeux) reads "Plantation : du 14 octobre au 4 novembre"

  Scenario: Dates move with last frost 11 May and first frost 5 October
    Given last frost = 29 April and first frost = 14 October
    And they have opened their garden calendar
    When the frost dates change to last frost = 11 May and first frost = 5 October
    And they open their garden calendar
    Then Tomates (Semis à l'intérieur, puis repiquage après le gel) reads "Semis à l'intérieur : le 4 mai" then "Repiquage : le 15 juin"
    And Ail (Plantation d'automne des caïeux) reads "Plantation : du 5 octobre au 26 octobre"

  Scenario: Crops that are not selected are not shown
    Given last frost = 29 April and first frost = 14 October
    When they open their garden calendar
    Then the calendar shows exactly Ail, Fraises, Haricots verts, Pois, Radis and Tomates
    And Carottes is not in the calendar

  # US-APP-03 point 8 (PO): typed dates are the ones used for all crop calculations.
  Scenario: Typed dates win over a suggestion in the crop calculations
    Given the garden uses the suggested dates of the place "L'Ancienne-Lorette"
    When the gardener then types their own dates, last frost = 29 April and first frost = 14 October
    And they open their garden calendar
    Then Tomates (Semis à l'intérieur, puis repiquage après le gel) reads "Semis à l'intérieur : le 22 avril" then "Repiquage : le 3 juin"
