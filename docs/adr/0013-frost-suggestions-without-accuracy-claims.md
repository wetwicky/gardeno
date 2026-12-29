# Offer frost sources without claiming unverified accuracy

## Context and Problem Statement

The nearest eligible Frost station can be far from the gardener's location. Distance and Frost grid resolution are not validated prediction-error margins, and the evidence needed to establish a smaller grid error remains unresolved.

## Considered Options

- Offer the AAFC grid where available alongside the nearest eligible station and manual dates.

Other alternatives are not documented in this record.

## Decision Outcome

Offer the AAFC grid where available when the nearest eligible station is more than 75 km away, while retaining the station and manual dates. Do not claim that the grid is more accurate merely because it is used: that claim requires the agreed comparison against independent observations.

## More Information

See [US-APP-13](https://github.com/wetwicky/gardeno/issues/12) and the [validation research](../../research/US-APP-13-grid-validation.md) for the comparison criteria and unresolved evidence.
