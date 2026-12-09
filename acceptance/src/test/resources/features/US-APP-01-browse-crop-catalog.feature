@US-APP-01
Feature: US-APP-01 Browse the 30-crop catalog
  The catalog is Fouine §3: 30 crops, each with the planting method of its row.

  Scenario: The catalog lists exactly the 30 Fouine crops, each with its planting method
    Given the gardener opens the crop catalog for the first time
    When the catalog is shown
    Then exactly these crops are listed, with these planting methods:
      | crop               | planting method                                                                     |
      | Ail                | Plantation d'automne des caïeux                                                     |
      | Aubergines         | Semis à l'intérieur, puis repiquage après le gel                                    |
      | Betteraves         | Semis direct                                                                        |
      | Brocoli            | Semis à l'intérieur, puis repiquage                                                 |
      | Carottes           | Semis direct                                                                        |
      | Cerises de terre   | Semis à l'intérieur, puis repiquage après le gel                                    |
      | Chou-fleur         | Semis à l'intérieur, puis repiquage                                                 |
      | Choux              | Semis à l'intérieur, puis repiquage                                                 |
      | Choux de Bruxelles | Semis à l'intérieur, puis repiquage                                                 |
      | Citrouilles        | Semis à l'intérieur, puis repiquage après le gel ou Semis direct après le gel       |
      | Concombres         | Semis à l'intérieur, puis repiquage après le gel ou Semis direct après le gel       |
      | Courges            | Semis à l'intérieur, puis repiquage après le gel ou Semis direct après le gel       |
      | Courgettes         | Semis à l'intérieur, puis repiquage après le gel ou Semis direct après le gel       |
      | Épinards           | Semis direct                                                                        |
      | Fèves              | Semis direct                                                                        |
      | Fraises            | Vivace : plants achetés, plantés une fois                                           |
      | Framboises         | Vivace : cannes, plantées une fois                                                  |
      | Haricots verts     | Semis direct après le gel                                                           |
      | Laitue             | Semis à l'intérieur, puis repiquage ou Semis direct                                 |
      | Maïs               | Semis direct après le gel                                                           |
      | Navets             | Semis direct                                                                        |
      | Oignons            | Semis à l'intérieur, puis repiquage                                                 |
      | Poireaux           | Semis à l'intérieur, puis repiquage                                                 |
      | Pois               | Semis direct                                                                        |
      | Poivrons           | Semis à l'intérieur, puis repiquage après le gel                                    |
      | Pommes de terre    | Plantation de tubercules (pommes de terre de semence)                               |
      | Radis              | Semis direct                                                                        |
      | Rhubarbe           | Vivace : couronnes ou divisions, plantées une fois                                  |
      | Tomates            | Semis à l'intérieur, puis repiquage après le gel                                    |
      | Tomates cerises    | Semis à l'intérieur, puis repiquage après le gel                                    |

  Scenario: Woody crops and asparagus from the old ICS are absent
    Given the gardener opens the crop catalog for the first time
    When the catalog is shown
    Then none of these crops is listed: Cerises, Bleuets, Mûres, Groseilles, Cassis, Pommes, Poires, Prunes, Asperges
