# US-APP-13 - Grid-estimate validation

**Evaluated Gardeno commit:** `96e04364faeba4b4b211e2c90acc98a71122747d`
**Research date:** 2026-12-23
**Scope:** Define evidence for the claim that a gridded frost-date suggestion has lower error than the nearest-station alternative. No provider was contacted.

## Decision

For this issue, “smaller margin” means lower empirical frost-date error in calendar days, not a source-published uncertainty interval. The claim is about the two suggestions Gardeno actually presents; it is not a general claim that gridding is inherently more accurate.

## Agreed validation protocol

- Evaluate the app-displayed grid date, including its current rounding and non-leap-year conversion. The code rounds the grid day value and maps it through 2001; this is an implementation choice, not a convention established by the AAFC specification ([`FrostGridCatalog.kt`](https://github.com/wetwicky/gardeno/blob/96e04364faeba4b4b211e2c90acc98a71122747d/core/src/main/kotlin/io/github/wetwicky/gardeno/core/FrostGridCatalog.kt#L107-L108)).
- Compare against the exact nearest-station suggestion Gardeno presents. For last spring frost, the app prefers the period-of-record median and falls back to the 1991–2020 mean; for first fall frost, it prefers the 1991–2020 mean and falls back to the period-of-record median. Record the chosen station statistic and period ([`Frost.kt`](https://github.com/wetwicky/gardeno/blob/96e04364faeba4b4b211e2c90acc98a71122747d/core/src/main/kotlin/io/github/wetwicky/gardeno/core/Frost.kt#L84-L96)).
- Use independent held-out reference locations more than 75 km from the nearest eligible prediction station. Compare grid and station suggestions against the same observed dates and align the observations to 1991–2020.
- Derive observed dates from daily minimum temperatures at or below 0°C: last spring frost strictly before July 1; first fall frost on or after July 1. The inclusive July 1 interpretation resolves conflicting wording in the AAFC specification.
- Exclude incomplete or invalid site-year/date-type records; do not impute missing daily temperatures.
- For each reference location and frost type, calculate each suggestion’s mean absolute error (MAE) across complete paired years. Bootstrap independent locations to form a 95% confidence interval for the paired difference (grid MAE minus station MAE).
- Evaluate last-spring and first-fall frost separately. The comparison supports “smaller error” only if both intervals lie entirely below zero.
- Reference observations must be documented as independent of the AAFC grid inputs. If independence or adequate sample size cannot be established, the result is inconclusive and issue #12 remains open.

## Findings

### AAFC grid definition and published validation

AAFC’s 1991–2020 product specification defines last spring frost using the last daily minimum temperature at or below 0°C before July 1. Its first fall frost definition uses the same temperature threshold, but the specification says both “after July 1” and that the search starts “on July 1,” so the boundary is ambiguous. The specification describes the dates as 30-year averages and identifies the Gregorian calendar, but does not state the day-of-year origin, leap-day treatment, or conversion/rounding rule for fractional values. Its accuracy and completeness measures are “not used at this time”; it publishes no error margin or held-out validation set for these frost grids. See AAFC, [30 Year Climate Normal Data Product Specification](https://agriculture.canada.ca/atlas/data_donnees/climateNormals/supportdocument_documentdesupport/en/ISO_19131_30_Year_Climate_Normal_Data_-_Data_Product_Specification.pdf), §§3.1.19, 3.1.22, 5.2, 6–7, pp. 23, 26, 29, 32–33. The exact source files are the [last-spring grid](https://agriculture.canada.ca/atlas/data_donnees/climateNormals/data_donnees/tif/annual/lt_lsf0/lt_lsf0_gs_1991_2020.tif) and [first-fall grid](https://agriculture.canada.ca/atlas/data_donnees/climateNormals/data_donnees/tif/annual/lt_fff0/lt_fff0_gs_1991_2020.tif).

AAFC §7 describes interpolation from homogenized ECCC climate-station observations, but the reviewed specification's input-period list ends at 1981–2010 and does not identify which stations contributed to the 1991–2020 frost rasters. Exclusion of any candidate reference station from those inputs therefore cannot be confirmed from the reviewed documentation.

### Candidate independent observations

ECCC’s [Climate Daily API](https://api.weather.gc.ca/collections/climate-daily) provides dated daily minimum temperatures and flags for a subset of stations. Its data could produce frost-date observations, but ECCC observations cannot be assumed independent of AAFC grid construction because AAFC describes ECCC station observations as interpolation inputs and does not publish the 1991–2020 input-station list.

A bounded check of ECCC station Lac aux Sables (`701LEEH`) found complete paired spring/fall candidate dates with no missing minimum temperatures in the decisive intervals for 12 of 30 years from 1991–2020; 10 of those 12 also had no minimum-temperature flags. This single station is not a province-wide availability estimate and its independence from AAFC inputs is unverified. See the [station record](https://api.weather.gc.ca/collections/climate-stations/items/701LEEH?f=json) and [daily-record query](https://api.weather.gc.ca/collections/climate-daily/items?CLIMATE_IDENTIFIER=701LEEH&datetime=1991-01-01T00%3A00%3A00Z%2F2020-12-31T23%3A59%3A59Z&limit=1&f=json).

Other publicly documented sources reviewed do not currently establish the required independent, complete 1991–2020 reference set:

- The Centre d'études nordiques' [SILA Umiujaq station catalogue](https://nordicana.cen.ulaval.ca/en/publication?doi=10.5885%2F45120SL-067305A53E914AF0) lists minimum-temperature data from October 1997 to September 2024; completeness and exclusion from AAFC inputs are not established.
- The [SILA Boniface River catalogue](https://nordicana.cen.ulaval.ca/en/publication?doi=10.5885%2F45129SL-DBDA2A77C0094963) lists separate minimum-temperature series from April 1988 to October 2009 and July 2005 to August 2022; neither listed series alone covers 1991–2020, and independence is unknown.
- Québec's [RSCQ recent hourly dataset](https://www.donneesquebec.ca/recherche/api/3/action/package_show?id=rscq-donnees-meteorologiques-horaires-recentes) exposes only the most recent 30 days. Its network page lists data-sharing with ECCC and collaboration with CEN, so separate operation alone does not demonstrate independence.
- Hydro-Québec's [public hydrometeorological dataset](https://www.donneesquebec.ca/recherche/api/3/action/package_show?id=donnees-hydrometeorologiques) describes its own hourly temperature observations but exposes only a 10-day window; AAFC-input exclusion is unknown.
- Québec's [GCQ-V3 gridded climate dataset](https://www.donneesquebec.ca/recherche/api/3/action/package_show?id=rscq_grilles_climatiques_version_3) is not an independent station-observation set. Its version history identifies ECCC stations among its input lineage.

This was a bounded public-source inventory, not proof that no suitable dataset exists. No provider was contacted.

## Current status and remaining evidence

The current public-source review found no dataset demonstrably independent of AAFC grid inputs and verified complete for 1991–2020. A numeric minimum sample size is intentionally unset until an eligible dataset and its completeness can be assessed. Issue #12 remains open; no smaller-error claim is made.

Gardeno's bundled source records identify the AAFC grids as 1991–2020 means and ECCC frost statistics as including period-of-record medians ([`sources.json`](https://github.com/wetwicky/gardeno/blob/96e04364faeba4b4b211e2c90acc98a71122747d/tools/frost-data/sources.json), [`NOTICE.md`](https://github.com/wetwicky/gardeno/blob/96e04364faeba4b4b211e2c90acc98a71122747d/NOTICE.md#L8-L16)). The app's current station-statistic selection rule is in [`Frost.kt`](https://github.com/wetwicky/gardeno/blob/96e04364faeba4b4b211e2c90acc98a71122747d/core/src/main/kotlin/io/github/wetwicky/gardeno/core/Frost.kt#L84-L96).
