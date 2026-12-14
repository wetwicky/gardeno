<!-- Title: the US-APP id first when the PR implements a story. -->

## Why

## What changed

## Definition of Done (ADR 0006)

- [ ] Each acceptance criterion has a green Cucumber scenario tagged with the story id.
- [ ] The story id is removed from `pendingStories` in `acceptance/build.gradle.kts`.
- [ ] Unit tests came first: the test commit precedes the implementation commit, or the red run is shown.
- [ ] `./gradlew check` passes locally (includes the `:core` coverage gate).
- [ ] No `@wip` scenario.
- [ ] A change to `app/src/main/assets/*.json` comes from `tools/frost-data`, with its provenance block, `checksums.sha256` and `NOTICE.md` updated.

## Verification
