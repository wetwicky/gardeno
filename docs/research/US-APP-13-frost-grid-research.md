# US-APP-13: AAFC gridded frost data

Research note for [issue #12](https://github.com/wetwicky/gardeno/issues/12), based on primary sources checked 2026-12-23.

## Findings

- Agriculture and Agri-Food Canada (AAFC) publishes 30-year average last spring frost and first fall frost datasets. Each value is the average day of the relevant frost event, where frost is a daily minimum temperature at or below 0 °C. AAFC describes the data as values across Canada in 10 × 10 km cells. ([spring dataset](https://open.canada.ca/data/en/dataset/d316cd06-04ae-4275-917d-788ae75c1b2b); [fall dataset](https://open.canada.ca/data/en/dataset/4075eb76-af48-40fa-aedb-977fc863078d))
- AAFC's product specification describes the grid as approximately 300 arc-seconds in NAD83, derived from interpolated station observations. The pre-packaged rasters include 1961–1990, 1971–2000, 1981–2010, and 1991–2020 periods. ([product specification, pp. 32–33](https://agriculture.canada.ca/atlas/data_donnees/climateNormals/supportdocument_documentdesupport/en/ISO_19131_30_Year_Climate_Normal_Data_-_Data_Product_Specification.pdf); [spring rasters](https://agriculture.canada.ca/atlas/data_donnees/climateNormals/data_donnees/tif/annual/lt_lsf0/); [fall rasters](https://agriculture.canada.ca/atlas/data_donnees/climateNormals/data_donnees/tif/annual/lt_fff0/))
- The catalogue metadata's temporal-coverage end date says 2010, while the raster directories include a 1991–2020 file. Treat this as a metadata discrepancy and verify the selected raster's own metadata. Direct inspection of the 1991–2020 files found EPSG:4269 and NoData `-3.4e+038`; the specification lists `-999`, so the importer must use the actual file metadata rather than assume the specification's sentinel.
- AAFC assigns the datasets the [Open Government Licence – Canada](https://open.canada.ca/en/open-government-licence-canada). It allows reuse, including commercial use, subject to attribution. The general attribution where no provider-specific statement is supplied is “Contains information licensed under the Open Government Licence – Canada.”
- The source material describes grid estimates and interpolation but supplies no accuracy measure that justifies a particular uncertainty interval or a smaller margin than the nearest-station estimate. Consequently, issue #12's “smaller margin” acceptance criterion is not currently evidence-based and should not be translated into an arbitrary numeric margin.

## Implications for the acceptance criteria

- A grid lookup can represent a place's cell rather than a station's point estimate. Keep the displayed provenance distinct: AAFC gridded 30-year average, frost type, and period; do not label it a station median.
- Preserve station-derived suggestions and user-entered dates as separately selectable options. Gardeno's current station suggestions include station provenance and distance, while manual dates are independent inputs ([`Frost.kt`](https://github.com/wetwicky/gardeno/blob/main/core/src/main/kotlin/io/github/wetwicky/gardeno/core/Frost.kt)).
- The app currently states that it has no numerical frost-date error margin ([US-APP-10 feature](https://github.com/wetwicky/gardeno/blob/main/acceptance/src/test/resources/features/US-APP-10-station-distance.feature)). AAFC's published materials do not establish that a grid estimate has a smaller error margin than the station suggestion. A product decision or a source with validated uncertainty data is needed before implementing that comparison.
- AAFC's specification and catalogue should be checked again when selecting the exact grid cells, converting the average frost day to calendar dates, and defining behavior for missing cells. The issue's 75 km trigger is a product threshold, not a guarantee that an estimate exists or is more accurate.

## Sources

- AAFC, [30-year Average Last Spring Frost (0 °C)](https://open.canada.ca/data/en/dataset/d316cd06-04ae-4275-917d-788ae75c1b2b).
- AAFC, [30-year Average First Fall Frost (0 °C)](https://open.canada.ca/data/en/dataset/4075eb76-af48-40fa-aedb-977fc863078d).
- AAFC, [30-Year Climate Normal Data Product Specification](https://agriculture.canada.ca/atlas/data_donnees/climateNormals/supportdocument_documentdesupport/en/ISO_19131_30_Year_Climate_Normal_Data_-_Data_Product_Specification.pdf).
- Government of Canada, [Open Government Licence – Canada](https://open.canada.ca/en/open-government-licence-canada).
