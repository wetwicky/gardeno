# Frost-date uncertainty and distance to a weather station

Research for [wetwicky/gardeno#9](https://github.com/wetwicky/gardeno/issues/9), US-APP-10, 15 December 2026.

## Executive summary

The research did not identify a validated Quebec-specific formula converting distance from a weather station into a frost-date error margin. Distance is useful context, but the available evidence does not justify a universal margin that grows with distance. Published frost-date interpolation results and Canadian gridded products are relevant starting points, not ready-made nearest-station error estimates for Quebec gardens.[^he][^aafc-spec] For now, show the station and approximate straight-line distance, disclose that the margin is unavailable, and preserve manual date entry. A defensible numerical margin requires a defined prediction target, representative observations, spatially independent validation, and demonstrated interval coverage.

## Question and scope

The issue asks for a station name, distance, and a frost-date margin that increases with distance, while retaining manual dates.[^issue] Assume the intended users are Quebec gardeners receiving last spring and first autumn frost suggestions, rather than a forecast for a particular future year. The issue does not specify a confidence level, a frost temperature threshold, a target period, or whether the requested margin describes uncertainty in a climatological statistic or variation between individual years. These choices must be settled before a margin can be evaluated.

## What the evidence supports

### Different uncertainties cannot be interchanged

Three distinct targets require different validation:

1. **Station climatology:** uncertainty in a station's historical statistic, such as a median or mean, estimated from finite observations.
2. **Spatial transfer:** the discrepancy between that station statistic and the corresponding statistic at the garden.
3. **Future annual frost:** variation in an individual future year's event, including temporal changes, as well as uncertainty about location.

Historical station frost probabilities describe historical variability; they are not automatically an estimate of the error caused by transferring a station value to a garden.[^eccc] A spatial interpolation error measured against station climatologies likewise does not, by itself, give a prediction interval for a future year's frost date.

### Published frost research is not a transferable distance rule

He and colleagues studied interpolation of frost dates in the Canadian Prairies, using 60 stations and synthetic weather; reported kriging root-mean-square errors were 5.38 days for spring and 9.07 days for autumn. Those results concern that study's interpolation method, region and frost definitions. They do **not** measure the error of using a single nearest station in Quebec, establish interval coverage, or supply a generally valid days-per-kilometre coefficient.[^he]

Another study's accessible abstract reports associations between elevation and frost characteristics for six Iranian stations over 34 years. Its geography and sample do not establish a transferable Quebec distance-to-error function; the full study was not accessible during this research.[^rahimi] Field observations in New England forest plots document temperature inversions and local terrain effects; they support treating local conditions as relevant, but do not quantify differences in spring or autumn frost dates for gardens.[^pastore] These studies are reasons to validate local applicability, not inputs from which to invent a safety margin.

### Canadian gridded data are a candidate, not an accuracy guarantee

Agriculture and Agri-Food Canada (AAFC) publishes 1991–2020 gridded climate normals, including frost-related fields, and identifies an Open Government Licence for the dataset.[^aafc-catalogue] Its data-product specification does not supply accuracy measures sufficient to establish garden-level frost-date error. The research also identified metadata and lineage questions that need clarification before integration; inspect the actual fields, coverage, provenance, period and method rather than assuming a particular grid resolution or precision.[^aafc-spec]

Definitions also matter when comparing sources: the cited ECCC normals documentation uses July 15 to divide frost seasons, while the AAFC product specification uses July 1. Confirm the exact field and threshold for each comparison rather than treating differently defined frost figures as interchangeable.[^eccc][^aafc-spec]

## Implications for gardeno

At committed revision `f566f7c977a0896343c44b27fe7eead314d39720`, the core catalog selects the nearest station with both frost figures, computing great-circle distance; the frost screen provides station provenance and manual entry.[^catalog][^screen]

Recommended interim behavior:

- Show the name and approximate straight-line distance to the chosen complete station, along with each date's statistic and period.
- Say that a numerical error margin is unavailable; do not imply that proximity alone guarantees accuracy.
- Keep manual entry available, and do not persist a fabricated margin or mark the full story complete.
- Treat the issue's always-increasing margin as a product requirement needing scientific validation or revision, not an established empirical law.[^issue]

## Path to a defensible model

1. **Specify the prediction.** Choose spring and autumn definitions, frost threshold, observation height, reference period, location population and whether the target is a garden's historical statistic or a future annual date. Specify nominal interval coverage and label the output accordingly. Align station and candidate gridded-product definitions first.
2. **Assemble suitable observations.** Obtain appropriately licensed, quality-controlled records from representative Quebec locations. Track station period, missingness and elevation, and assess whether observations represent garden conditions. Check third-party rights, attribution requirements and retention of precise garden locations.[^ogl]
3. **Establish baselines.** Compare nearest-station transfer with justified alternatives, potentially including gridded products. Examine seasonal differences and the effect of distance, elevation and terrain; do not assume distance alone explains discrepancies or impose monotonicity without evidence.
4. **Validate geographically.** Hold out whole locations in spatial blocks or clusters, with buffers when appropriate to the deployment scenario. Fit selection, tuning and calibration inside training folds only. Random splits can be optimistic with spatial dependence, and adjacent blocks can still have nearby train and test points.[^spatial] If predicting future annual events, also evaluate on later held-out years.
5. **Measure performance and coverage.** On untouched locations, report sample counts, bias, mean absolute error, empirical interval coverage, interval width and a score penalizing both wide intervals and misses. Examine spring and autumn separately and stratify by distance, elevation difference and terrain when sample sizes permit.[^interval-score] Use a defensible uncertainty analysis accounting for spatial clustering.
6. **Check the scope of any guarantee.** Ordinary conformal coverage relies on exchangeability; spatial methods make additional assumptions and marginal coverage is not the same as a guarantee for every garden.[^conformal] Station-level validation alone does not demonstrate garden-level coverage. If representative data or coverage evidence are inadequate, retain the unavailable-margin message.

## Confidence assessment

**High:** The sources reviewed do not establish a ready-to-use, Quebec-specific nearest-station distance-to-frost-date margin; historical variability, spatial transfer error and future annual uncertainty are different quantities. This is a bounded finding, not proof that no relevant study exists. **Moderate:** Spatial holdouts, explicit target definitions and coverage/width evaluation are appropriate methodological directions, but the actual validation design and sample-size sufficiency require specialist review. **Low:** The accuracy, garden-level applicability and integration readiness of AAFC's gridded product remain unresolved. The study from Iran was assessed from its accessible abstract, not its full text; no model coefficient or guaranteed coverage is recommended from it.

## Footnotes

[^issue]: [wetwicky/gardeno#9, US-APP-10](https://github.com/wetwicky/gardeno/issues/9).
[^he]: He et al., frost-date interpolation study, pp. 221–229, especially pp. 223–224 and 228, [Climate Research, full text](https://www.int-res.com/articles/cr_oa/c054p221.pdf).
[^eccc]: Environment and Climate Change Canada, [Canadian Climate Normals 1991–2020 Calculation Information](https://collaboration.cmc.ec.gc.ca/cmc/climate/Normals/Canadian_Climate_Normals_1991_2020_Calculation_Information.pdf), p. 15.
[^aafc-catalogue]: Agriculture and Agri-Food Canada, [30-year climate normals data catalogue](https://open.canada.ca/data/en/dataset/3a060b8f-e662-4a60-b297-3bed859ffc8a).
[^aafc-spec]: Agriculture and Agri-Food Canada, [30 Year Climate Normal Data Product Specification](https://agriculture.canada.ca/atlas/data_donnees/climateNormals/supportdocument_documentdesupport/en/ISO_19131_30_Year_Climate_Normal_Data_-_Data_Product_Specification.pdf), pp. 23, 26, 32–33.
[^rahimi]: Rahimi et al., [study abstract, DOI 10.1002/joc.1405](https://api.crossref.org/works/10.1002%2Fjoc.1405). Full text not reviewed.
[^pastore]: Pastore et al., [study of local temperature inversions in New England forests](https://pmc.ncbi.nlm.nih.gov/articles/PMC10985370/), abstract and §3.
[^catalog]: [wetwicky/gardeno: `core/src/main/kotlin/io/github/wetwicky/gardeno/core/FrostStationCatalog.kt:41-45`](https://github.com/wetwicky/gardeno/blob/f566f7c977a0896343c44b27fe7eead314d39720/core/src/main/kotlin/io/github/wetwicky/gardeno/core/FrostStationCatalog.kt#L41-L45).
[^screen]: [wetwicky/gardeno: `app/src/main/kotlin/io/github/wetwicky/gardeno/FrostDatesScreen.kt:88-130`](https://github.com/wetwicky/gardeno/blob/f566f7c977a0896343c44b27fe7eead314d39720/app/src/main/kotlin/io/github/wetwicky/gardeno/FrostDatesScreen.kt#L88-L130).
[^ogl]: Government of Canada, [Open Government Licence – Canada](https://open.canada.ca/en/open-government-licence-canada).
[^spatial]: Mahoney et al., [spatial cross-validation study](https://arxiv.org/html/2303.07334), §§1 and 3.3–3.5.
[^conformal]: Mao et al., [spatial conformal prediction study](https://pmc.ncbi.nlm.nih.gov/articles/PMC11262549/), §§1–4.
[^interval-score]: Bracher et al., [evaluating epidemic forecasts](https://pmc.ncbi.nlm.nih.gov/articles/PMC7880475/), §2.2, interval score.
