# Keep calendar export event identities stable

## Context and Problem Statement

A gardener may export an updated Garden calendar after recalculating dates for a different Season. A later export should be able to update corresponding external calendar events rather than being treated solely as a new set.

## Considered Options

- Export stable per-garden event identities as non-recurring, all-day entries for the displayed Season.
- Use recurring events.

## Decision Outcome

Use stable per-garden event identities and export the displayed Season as all-day entries, not recurring events. This permits later exports to update corresponding events while dates can be recalculated for another Season.

## More Information

See [US-APP-06](https://github.com/wetwicky/gardeno/issues/4) and [PR 55](https://github.com/wetwicky/gardeno/pull/55).
