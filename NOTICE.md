# Notice: data sources and licences

The data files keep their own licences. The licence of the gardeno source code (see [LICENSE](LICENSE)) does not apply to them.
The bundled files are `app/src/main/assets/frost-stations.json` and `app/src/main/assets/places-qc.json`.
Their provenance (sources, dates, SHA-256 of each download) is in the `provenance` block of each file.

- **Frost statistics:** Environment and Climate Change Canada, Canadian Climate Normals 1991–2020, https://climate.weather.gc.ca/climate_normals/index_e.html (accessed 2026-12-13).
  Based on Environment and Climate Change Canada data.
  Contains information licensed under the Open Government Licence – Canada (https://open.canada.ca/en/open-government-licence-canada).
  Modified: extracted and converted by gardeno.
  The median and 10 % frost dates cover each station's period of record, not only 1991–2020.
- **Place names:** COMMISSION DE TOPONYMIE. Toponymes officiels, [Jeu de données], dans Données Québec, 2016, mis à jour le 2026-10-01.
  [https://www.donneesquebec.ca/recherche/dataset/toponymes-officiels], (consulté le 2026-12-13).
  Licensed under CC BY 4.0, https://creativecommons.org/licenses/by/4.0/. Modified: filtered and converted.
- **Municipalities:** MINISTÈRE DES AFFAIRES MUNICIPALES ET DE L'HABITATION. Répertoire des municipalités du Québec, [Jeu de données], dans Données Québec, 2016, mis à jour le 2026-12-11.
  [https://www.donneesquebec.ca/recherche/dataset/repertoire-des-municipalites-du-quebec], (consulté le 2026-12-13).
  Licensed under CC BY 4.0, https://creativecommons.org/licenses/by/4.0/. Modified: only the municipal code and administrative region columns are used, to add a region to each place.
- No endorsement by any of the above bodies is stated or implied. Data is provided "as is" without warranty.
