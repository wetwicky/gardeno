# Keep calendar export event identities stable

ICS exports use stable per-garden event identities so a later export can update corresponding events in an external calendar rather than being treated solely as a new set. Events represent the displayed season as all-day entries, not recurring events; this preserves the gardener's ability to recalculate dates for a different season. See [US-APP-06](https://github.com/wetwicky/gardeno/issues/4) and [PR 55](https://github.com/wetwicky/gardeno/pull/55).
