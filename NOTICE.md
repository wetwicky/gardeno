# Notice: data sources and licences

The data files keep their own licences. The licence of the gardeno source code (see [LICENSE](LICENSE)) does not apply to them.
The bundled files are `app/src/main/assets/frost-stations.json`, `app/src/main/assets/frost-grid-qc.json` and
`app/src/main/assets/places-qc.json`.
Their provenance (sources, dates, SHA-256 of each download) is in the `provenance` block of each file.

The Garden Map grass and soil textures are original procedural drawings created for Gardeno, inspired by the
approved “Jardin illustré” prototype A. They are part of the application source and distributed under
[LICENSE](LICENSE); no third-party texture files or network access are required.

The Garden Map Planting illustrations are original procedural vector drawings created for Gardeno and distributed
under [LICENSE](LICENSE). They are bundled in the application and require no third-party artwork or network access.
The approved “Jardin illustré” prototype A is the visual direction; no game artwork is used.

Specific illustrations cover all 30 catalog Crop IDs: `garlic`, `eggplants`, `beets`, `broccoli`, `carrots`,
`ground-cherries`, `cauliflower`, `cabbage`, `brussels-sprouts`, `pumpkins`, `cucumbers`, `winter-squash`,
`zucchini`, `spinach`, `fava-beans`, `strawberries`, `raspberries`, `green-beans`, `lettuce`, `corn`, `turnips`,
`onions`, `leeks`, `peas`, `peppers`, `potatoes`, `radish`, `rhubarb`, `tomatoes`, and `cherry-tomatoes`.
No current catalog Crop uses the generic foliage fallback. Unknown IDs and future catalog Crops without a
specific illustration use that fallback, so saved maps remain usable without downloading assets.

- **Frost statistics:** Environment and Climate Change Canada, Canadian Climate Normals 1991–2020, https://climate.weather.gc.ca/climate_normals/index_e.html (accessed 2026-12-13).
  Based on Environment and Climate Change Canada data.
  Contains information licensed under the Open Government Licence – Canada (https://open.canada.ca/en/open-government-licence-canada).
  Modified: extracted and converted by gardeno.
  The median and 10 % frost dates cover each station's period of record, not only 1991–2020.
- **AAFC frost grid:** Agriculture and Agri-Food Canada, average last spring frost and first fall frost, 1991–2020 normals,
  https://open.canada.ca/data/en/dataset/d316cd06-04ae-4275-917d-788ae75c1b2b and
  https://open.canada.ca/data/en/dataset/4075eb76-af48-40fa-aedb-977fc863078d (accessed 2026-12-23).
  Contains information licensed under the Open Government Licence – Canada (https://open.canada.ca/en/open-government-licence-canada).
  Modified: clipped to Québec place coverage and converted by gardeno.
- **Place names:** COMMISSION DE TOPONYMIE. Toponymes officiels, [Jeu de données], dans Données Québec, 2016, mis à jour le 2026-10-01.
  [https://www.donneesquebec.ca/recherche/dataset/toponymes-officiels], (consulté le 2026-12-13).
  Licensed under CC BY 4.0, https://creativecommons.org/licenses/by/4.0/. Modified: filtered and converted.
- **Municipalities:** MINISTÈRE DES AFFAIRES MUNICIPALES ET DE L'HABITATION. Répertoire des municipalités du Québec, [Jeu de données], dans Données Québec, 2016, mis à jour le 2026-12-11.
  [https://www.donneesquebec.ca/recherche/dataset/repertoire-des-municipalites-du-quebec], (consulté le 2026-12-13).
  Licensed under CC BY 4.0, https://creativecommons.org/licenses/by/4.0/. Modified: only the municipal code and administrative region columns are used, to add a region to each place.
- No endorsement by any of the above bodies is stated or implied. Data is provided "as is" without warranty.
