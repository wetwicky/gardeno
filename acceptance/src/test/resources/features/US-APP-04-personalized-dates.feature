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

  # PO, 2026-12-10, gardeno #32 point 1: the windows of the other 24 crops (backlog table, examples for last frost 29 April).
  Scenario: Dates for the other 24 crops with last frost 29 April
    Given the gardener has also selected the other crops of the catalog
    And last frost = 29 April and first frost = 14 October
    When they open their garden calendar
    Then each crop reads, in date order:
      | Aubergines         | Semis à l'intérieur, puis repiquage après le gel      | Semis à l'intérieur : le 8 avril      |
      | Aubergines         | Semis à l'intérieur, puis repiquage après le gel      | Repiquage : le 3 juin                 |
      | Betteraves         | Semis direct                                          | Semis : du 29 avril au 6 mai          |
      | Brocoli            | Semis à l'intérieur, puis repiquage                   | Semis à l'intérieur : le 15 avril     |
      | Brocoli            | Semis à l'intérieur, puis repiquage                   | Repiquage : le 13 mai                 |
      | Carottes           | Semis direct                                          | Semis : du 22 avril au 6 mai          |
      | Cerises de terre   | Semis à l'intérieur, puis repiquage après le gel      | Semis à l'intérieur : le 22 avril     |
      | Cerises de terre   | Semis à l'intérieur, puis repiquage après le gel      | Repiquage : le 3 juin                 |
      | Chou-fleur         | Semis à l'intérieur, puis repiquage                   | Semis à l'intérieur : le 1er avril    |
      | Chou-fleur         | Semis à l'intérieur, puis repiquage                   | Repiquage : le 13 mai                 |
      | Choux              | Semis à l'intérieur, puis repiquage                   | Semis à l'intérieur : le 8 avril      |
      | Choux              | Semis à l'intérieur, puis repiquage                   | Repiquage : le 13 mai                 |
      | Choux de Bruxelles | Semis à l'intérieur, puis repiquage                   | Semis à l'intérieur : le 1er avril    |
      | Choux de Bruxelles | Semis à l'intérieur, puis repiquage                   | Repiquage : le 13 mai                 |
      | Citrouilles        | Semis à l'intérieur, puis repiquage après le gel      | Semis à l'intérieur : le 6 mai        |
      | Citrouilles        | Semis à l'intérieur, puis repiquage après le gel      | Repiquage : le 3 juin                 |
      | Citrouilles        | Semis direct après le gel                             | Semis : le 3 juin                     |
      | Concombres         | Semis à l'intérieur, puis repiquage après le gel      | Semis à l'intérieur : le 6 mai        |
      | Concombres         | Semis à l'intérieur, puis repiquage après le gel      | Repiquage : le 3 juin                 |
      | Concombres         | Semis direct après le gel                             | Semis : le 3 juin                     |
      | Courges            | Semis à l'intérieur, puis repiquage après le gel      | Semis à l'intérieur : le 6 mai        |
      | Courges            | Semis à l'intérieur, puis repiquage après le gel      | Repiquage : le 3 juin                 |
      | Courges            | Semis direct après le gel                             | Semis : le 3 juin                     |
      | Courgettes         | Semis à l'intérieur, puis repiquage après le gel      | Semis à l'intérieur : le 6 mai        |
      | Courgettes         | Semis à l'intérieur, puis repiquage après le gel      | Repiquage : le 3 juin                 |
      | Courgettes         | Semis direct après le gel                             | Semis : le 3 juin                     |
      | Épinards           | Semis direct                                          | Semis : du 8 avril au 6 mai           |
      | Fèves              | Semis direct                                          | Semis : du 15 avril au 29 avril       |
      | Framboises         | Vivace : cannes, plantées une fois                    | Plantation : du 1er avril au 15 avril |
      | Laitue             | Semis à l'intérieur, puis repiquage                   | Semis à l'intérieur : le 15 avril     |
      | Laitue             | Semis direct                                          | Semis : du 29 avril au 6 mai          |
      | Laitue             | Semis à l'intérieur, puis repiquage                   | Repiquage : le 20 mai                 |
      | Maïs               | Semis direct après le gel                             | Semis : du 6 mai au 27 mai            |
      | Navets             | Semis direct                                          | Semis : du 15 avril au 6 mai          |
      | Oignons            | Semis à l'intérieur, puis repiquage                   | Semis à l'intérieur : le 4 mars       |
      | Oignons            | Semis à l'intérieur, puis repiquage                   | Repiquage : du 29 avril au 6 mai      |
      | Poireaux           | Semis à l'intérieur, puis repiquage                   | Semis à l'intérieur : le 4 mars       |
      | Poireaux           | Semis à l'intérieur, puis repiquage                   | Repiquage : du 29 avril au 6 mai      |
      | Poivrons           | Semis à l'intérieur, puis repiquage après le gel      | Semis à l'intérieur : le 8 avril      |
      | Poivrons           | Semis à l'intérieur, puis repiquage après le gel      | Repiquage : le 3 juin                 |
      | Pommes de terre    | Plantation de tubercules (pommes de terre de semence) | Plantation : du 15 avril au 13 mai    |
      | Rhubarbe           | Vivace : couronnes ou divisions, plantées une fois    | Plantation : du 1er avril au 15 avril |
      | Tomates cerises    | Semis à l'intérieur, puis repiquage après le gel      | Semis à l'intérieur : le 22 avril     |
      | Tomates cerises    | Semis à l'intérieur, puis repiquage après le gel      | Repiquage : le 3 juin                 |
    # PO, 2026-12-10: exact French tips for the two perennials, on the model of the strawberry tip.
    And Framboises shows the tip "Pour établir ou renouveler une plantation de framboisiers, pas un semis annuel."
    And Rhubarbe shows the tip "Pour établir ou renouveler une plantation de rhubarbe à partir de couronnes ou de divisions, pas un semis annuel."

  # The screen shows « Dates pas encore disponibles pour cette culture. » for such a crop (app copy, CalendarScreenTest).
  Scenario: A selected crop whose dates are not in the app yet stays in the calendar
    Given the gardener has also selected a crop whose dates are not in the app yet
    And last frost = 29 April and first frost = 14 October
    When they open their garden calendar
    Then the crop whose dates are not in the app yet is in the calendar, with no dates
