@US-APP-01
Feature: US-APP-01 Browse the 30-crop catalog
  The catalog is Fouine §3: 30 crops, each with the planting method of its row.

  Scenario: The catalog lists exactly the 30 Fouine crops, each with its planting method
    Given the gardener opens the crop catalog for the first time
    When the catalog is shown
    Then exactly these crops are listed, with these planting methods:
      | crop               | planting method                                                                     |
      | Fraises            | Vivace : plants achetés, plantés une fois                                           |
      | Framboises         | Vivace : cannes, plantées une fois                                                  |
      | Rhubarbe           | Vivace : couronnes ou divisions, plantées une fois                                  |
      | Ail                | Plantation d'automne des caïeux                                                     |
      | Laitue             | Semis à l'intérieur, puis repiquage ou Semis direct                                 |
      | Radis              | Semis direct                                                                        |
      | Carottes           | Semis direct                                                                        |
      | Betteraves         | Semis direct                                                                        |
      | Fèves              | Semis direct                                                                        |
      | Courgettes         | Semis à l'intérieur, puis repiquage après le gel ou Semis direct après le gel       |
      | Tomates            | Semis à l'intérieur, puis repiquage après le gel                                    |
      | Brocoli            | Semis à l'intérieur, puis repiquage                                                 |
      | Choux              | Semis à l'intérieur, puis repiquage                                                 |
      | Poireaux           | Semis à l'intérieur, puis repiquage                                                 |
      | Courges            | Semis à l'intérieur, puis repiquage après le gel ou Semis direct après le gel       |
      | Citrouilles        | Semis à l'intérieur, puis repiquage après le gel ou Semis direct après le gel       |
      | Maïs               | Semis direct après le gel                                                           |
      | Cerises de terre   | Semis à l'intérieur, puis repiquage après le gel                                    |
      | Épinards           | Semis direct                                                                        |
      | Navets             | Semis direct                                                                        |
      | Pois               | Semis direct                                                                        |
      | Haricots verts     | Semis direct après le gel                                                           |
      | Concombres         | Semis à l'intérieur, puis repiquage après le gel ou Semis direct après le gel       |
      | Tomates cerises    | Semis à l'intérieur, puis repiquage après le gel                                    |
      | Poivrons           | Semis à l'intérieur, puis repiquage après le gel                                    |
      | Aubergines         | Semis à l'intérieur, puis repiquage après le gel                                    |
      | Chou-fleur         | Semis à l'intérieur, puis repiquage                                                 |
      | Choux de Bruxelles | Semis à l'intérieur, puis repiquage                                                 |
      | Oignons            | Semis à l'intérieur, puis repiquage                                                 |
      | Pommes de terre    | Plantation de tubercules (pommes de terre de semence)                               |

  Scenario: Woody crops and asparagus from the old ICS are absent
    Given the gardener opens the crop catalog for the first time
    When the catalog is shown
    Then none of these crops is listed: Cerises, Bleuets, Mûres, Groseilles, Cassis, Pommes, Poires, Prunes, Asperges
