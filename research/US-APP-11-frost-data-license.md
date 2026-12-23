# US-APP-11 - Frost data licensing research

**Evaluated repository commit:** `ebe3146fe2e23bc3d5e0b1022be0cd1559d9e452`

**Sources checked:** 2026-12-23
**Scope:** Bundled frost data and the current public-release workflow. This is not legal advice. No party was contacted.

## Conclusion

The official records for the two AAFC frost grids identify the Open Government Licence - Canada (OGL). An ECCC Climate Data Products catalogue record also identifies the OGL and links to the Canadian Climate Normals page used by Gardeno. The OGL permits redistribution, including commercial use, subject to its terms.

ECCC also publishes a Limited Use Software and Data Product Licence Agreement with materially different redistribution conditions. The sources reviewed do not establish whether it applies to Gardeno's 1991-2020 normals downloads. The catalogue record predates those downloads and describes earlier normals periods. Therefore, a conflict applicable to the bundled station data is not established, but neither is its applicability definitively excluded.

Gardeno's attribution is already present in `NOTICE.md` and the app's About screen. The release workflow is manually started on `main`; its publish job uploads assets to a draft release and explicitly does not publish that release. Publishing remains a separate human action.

## Bundled inputs

- `frost-stations.json`: ECCC 1991-2020 normals and station inventories for Quebec, Ontario, New Brunswick, and Newfoundland and Labrador.
- `frost-grid-qc.json`: AAFC `lt_lsf0_gs_1991_2020.tif` and `lt_fff0_gs_1991_2020.tif`, clipped and converted for Quebec.

Repository records at the evaluated commit:

- [`tools/frost-data/sources.json`](https://github.com/wetwicky/gardeno/blob/ebe3146fe2e23bc3d5e0b1022be0cd1559d9e452/tools/frost-data/sources.json)
- [`NOTICE.md`](https://github.com/wetwicky/gardeno/blob/ebe3146fe2e23bc3d5e0b1022be0cd1559d9e452/NOTICE.md)
- [`About screen attribution strings`](https://github.com/wetwicky/gardeno/blob/ebe3146fe2e23bc3d5e0b1022be0cd1559d9e452/app/src/main/res/values/strings.xml)
- [`Release workflow`](https://github.com/wetwicky/gardeno/blob/ebe3146fe2e23bc3d5e0b1022be0cd1559d9e452/.github/workflows/release.yml)

## Official dataset evidence

1. **ECCC normals.** The [Canadian Climate Normals page](https://climate.weather.gc.ca/climate_normals/index_e.html) offers the 1991-2020 normals and composite station inventory as bulk CSVs. The [ECCC Climate Data Products catalogue record](https://open.canada.ca/data/en/dataset/51dbf91e-509c-437b-ab9e-eca6d0bf6fa8) lists the OGL and links to that normals page. Its description, last modified in 2022, names the 1961-1990, 1971-2000, and 1981-2010 periods, not explicitly 1991-2020. Applying that record to the newer files is an inference, not an explicit period-specific licence statement.

2. **AAFC last spring frost grid.** The [dataset record](https://open.canada.ca/data/en/dataset/d316cd06-04ae-4275-917d-788ae75c1b2b) lists the OGL and links to a [GeoTIFF directory](https://agriculture.canada.ca/atlas/data_donnees/climateNormals/data_donnees/tif/annual/lt_lsf0/) that includes the exact 1991-2020 input filename.

3. **AAFC first fall frost grid.** The [dataset record](https://open.canada.ca/data/en/dataset/4075eb76-af48-40fa-aedb-977fc863078d) lists the OGL and links to a [GeoTIFF directory](https://agriculture.canada.ca/atlas/data_donnees/climateNormals/data_donnees/tif/annual/lt_fff0/) that includes the exact 1991-2020 input filename.

The AAFC records' displayed temporal-coverage fields end in 2010 even though their linked directories contain 1991-2020 files. The directories support the input match; the records' temporal metadata is not period-specific proof.

## OGL redistribution and attribution

The [Open Government Licence - Canada, version 2.0](https://open.canada.ca/en/open-government-licence-canada) grants a worldwide, royalty-free, perpetual, non-exclusive licence, including commercial use, to copy, modify, publish, and distribute information for lawful purposes. It requires acknowledgement using any attribution specified by the provider and, where possible, a link to the licence. Where no specific attribution is supplied, its prescribed statement is: "Contains information licensed under the Open Government Licence - Canada."

The licence excludes, among other things, third-party rights the provider cannot license, official symbols, and personal information; it also prohibits implying endorsement. Its versioning provision says the applicable terms are those in force when the information was accessed.

At the evaluated commit, `NOTICE.md` names both providers, links the OGL, and describes Gardeno's modifications. The app's About strings provide corresponding French credits. This is evidence of the repository's attribution, not a legal compliance determination.

## Limited-use agreement and applicability

ECCC's [Limited Use Software and Data Product Licence Agreement](https://climate.weather.gc.ca/prods_servs/attachment1_e.html), sections 1-2, permits redistribution only on stated conditions: no explicit fee for the ECCC product, acknowledgement "based on Environment and Climate Change Canada data" or similar, and recipient agreement to the same redistribution restrictions before use. It permits charges for value-added services.

ECCC's [Historical Hourly Climate Station Data documentation](https://www.canada.ca/en/environment-climate-change/services/climate-change/canadian-centre-climate-services/display-download/technical-documentation-hourly-data.html#user-limitation) links that agreement under "User Limitation." This establishes relevance to the documented hourly product, not by itself to the separately identified normals CSVs or AAFC grids. The agreement refers generically to "this Software and Data Product"; the reviewed text does not identify Gardeno's normals downloads.

The general [Canada.ca terms](https://www.canada.ca/en/transparency/terms.html) also restrict commercial redistribution unless otherwise specified. The dataset-specific OGL listings are evidence of specified terms; this note does not determine legal precedence between instruments.

## Remaining uncertainty

No reviewed source explicitly resolves the limited-use agreement's scope or its relationship to the OGL for the exact 1991-2020 normals files. The prior assertion of a conflict is consequently not verified for those files. The user's decision is that no separate confirmation is needed; no ECCC contact was made.
