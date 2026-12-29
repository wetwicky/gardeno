# gardeno

Québec garden app: an Android app with a planting calendar and independent, locally saved garden maps.

## Problem

A Quebec home gardener needs to know *what to sow or plant, and when*, for a short season. The date that matters is last spring frost (and first fall frost for garlic), which changes with place. A one-size ICS file is either too early or too late for half of the province. The gardener also only wants dates for the crops they actually grow.

## Users

- **Pilot (now):** Michael Vincent, for his own garden in Quebec.
- **Later:** other home gardeners in southern Quebec (zones 3a–5b). The app stays fully free for now (decision 2026-12-01, $0 rule). No paid PRO split is defined.

## Vision

The gardener picks the crops they want to plant. The app resolves a last-frost date (and a first-frost date) from the device location or from a place the gardener chooses, and shows sowing and planting dates relative to that date. Methods follow the agronomic research: indoor start, direct sow, transplant, bulb/tuber, perennial planted once, and fall planting for garlic. The calendar lives in the app; the gardener can also export an ICS file for an external calendar. Garden Maps are a separate locally saved feature for scaled Growing Areas and Beds; they do not change calendar crops or frost dates.

## Scope

### MVP (current)

Keep it simple, with a clean interface that is easy to test automatically.

- Browse a crop catalog of the **30 crops** in the agronomic research (listed in [US-APP-01, issue #1](https://github.com/wetwicky/gardeno/issues/1)).
- Select the crops to plant.
- Use a last-frost date (and first-frost date) from location, a chosen place, or a date the gardener enters.
- See personalized sowing and planting windows for those crops.
- Export those dates as ICS.
- Create named Garden Maps with real-world Growing Areas and separate editable Beds.
- Place individual catalog crops by center coordinates inside a Bed. Enter custom, unsourced mature-canopy width and height; the scaled map shows physical-footprint warnings without preventing automatic saving. Warning badges use an exclamation mark as well as color, and the canvas describes warnings for accessibility. Map plantings remain independent of calendar selections.
- Create rows or grids with a crop, first-plant coordinates, count, directional spacing and orientation. Edit a group together or adjust individual members; custom or source-attributed guidance is advisory, and group guidance can be applied to all members. No crop-pair compatibility is inferred.
- Select Garden Map objects before dragging them, or use the inspector's exact coordinates. Moving a Growing Area, Bed or Planting Group carries its contents; completed moves autosave and support Undo and Redo.
- Enable the optional measurement grid and choose its spacing to snap canvas moves and boundary or Planting resize handles; it is off by default. Exact numeric controls remain available.
- General Settings offers the Cozy Garden Map style. This device-wide choice applies to every map and is retained between launches.
- Duplicate a map to copy its Growing Area and plan into a separately named map. Cancel before creating it, or use Undo and Redo to remove and restore the completed copy during the session.
- Reshape a selected Growing Area or Bed with boundary handles or exact vertex and edge controls. Contents stay in place, and invalid outlines are rejected without saving.
- Resize and rotate a selected Planting with canopy handles or exact inspector values. Its guidance turns with the canopy; unfinished or invalid edits are not saved.
- Rotate a selected Planting Group about its layout origin with its handle or exact inspector angle. Member adjustments, individual orientations, guidance and vacancies turn together; a completed rotation is one undoable edit.
- Use Select multiple to toggle objects or enclose them with a marquee, then move the temporary selection together by dragging or entering a displacement. This does not create a Planting Group or change ownership.
- Duplicate a selected object or selection by tapping a destination or entering its lower-left coordinates; Finish saves the copy as one undoable edit and Cancel discards it. An independently copied Group member remains in its Group at a new layout position, preserving existing vacancies. A Growing Area requires Duplicate map instead.
- Delete a selected object or multiple selection after reviewing the complete affected contents. Container deletion cascades, and one Undo restores the whole graph.
- Use the Add palette to preview rectangles, traced polygons, Plantings, or row/grid Groups; Finish saves one undoable edit, while Cancel, switching maps, or leaving the app discards the preview. Exact coordinate entry is also available.
- Confirm deletion or detach Group members without moving the others. The inspector distinguishes Layout Capacity from Active Member Count, confirms removal of occupied positions when capacity shrinks, and offers a confirmed, undoable layout reset.
- Use Move to Bed for an independent Planting or whole Group on the same map. Choose a destination and preview by tapping or entering coordinates; Finish commits one undoable edit and Cancel discards it. Detach a Group member before moving it independently.
- Optionally enter per-planting in-row and between-row guidance, its growing method, harvest stage, and source attribution. Select a Planting, Group, or multiple objects to reveal the selected Plantings' physical footprints and supplied purple dashed advisory distances. Guidance is distinct from the footprint and does not imply crop compatibility. Entries are custom and any source is gardener-supplied, not verified; no crop defaults are supplied.
- Calendar workflows use BDD scenarios and TDD unit coverage; Garden Maps use focused domain, persistence, and Compose tests.

The in-app language for the pilot is French.

### Post-MVP (not detailed)

Harvest tracking, watering tracking, notifications and reminders, and a garden journal. Notifications wait until Michael decides he wants them.

### Later

Monetization: the app stays fully free for now (decision 2026-12-01). A paid PRO split was never defined and is not taken, because a paid model would later require paid store accounts ($0 rule, flagged).

## Product decisions (2026-12-01)

- The calendar's season switches on 1 January.
- Tender transplants are planted at last frost + 5 weeks.
- The app stays fully free for now.
- ECCC (Environment and Climate Change Canada, the frost-date data source) publishes the 1991–2020 normals under the Open Government Licence – Canada (PO decision 2026-12-13, US-APP-11; Michael may still contact ECCC). The credits are in [NOTICE.md](NOTICE.md) and in the app's « À propos ».

## Old ICS repo (context only)

[wetwicky/calendrier-recolte-et-semis-au-quebec](https://github.com/wetwicky/calendrier-recolte-et-semis-au-quebec) is a public pair of fixed ICS calendars for Quebec zones 3a–5b. It stays as it is. That work (former Phase 1) is superseded by this Android app.

## Build and test

Kotlin + Jetpack Compose, three Gradle modules (ADR 0001): `:core` (pure Kotlin domain), `:app` (Compose UI), `:acceptance` (Cucumber-JVM). Needs JDK 21 (the bytecode stays at Java 17) and the Android SDK.

```sh
./gradlew check            # unit tests, coverage gate, Cucumber scenarios, Robolectric, lint, no-INTERNET check
./gradlew assembleDebug    # app/build/outputs/apk/debug/
```

Instrumented tests (`app/src/androidTest`: process death for US-APP-05, the real timeline for US-APP-09) need an emulator
with hardware acceleration (KVM on Linux) and are not run by `check` or by CI yet. Each test runs in its own app process
(Android Test Orchestrator); run the whole classes, in order. These tests delete garden.json, so run them on an emulator or
managed device, never on the phone that carries the pilot:

```sh
./gradlew pixel6Api36DebugAndroidTest   # Gradle Managed Device, API 36 ATD image, downloaded on first use
./gradlew connectedDebugAndroidTest     # on an emulator or a spare device only (adb devices)
```

Contributors setting up an emulator for these tests can follow [Local verification setup](docs/verification-setup.md). The [Gardeno verification skill](.agents/skills/verify-gardeno/SKILL.md) contains the user-journey and evidence recipes.

The Python data tooling is in [tools/frost-data](tools/frost-data/README.md). CI runs both on every pull request.

Frost-date suggestions (« Utiliser ma position », place search) use ECCC frost stations, the AAFC grid and Québec places,
generated by `python -m frost_data.build` and committed in `app/src/main/assets/` (ADR 0002, revision 2026-12-13).
Their sources and licences are in [NOTICE.md](NOTICE.md); CI never downloads data.

## Commits and pull requests

Every commit follows [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/) (`feat(app): …`, `fix(core): …`,
`test(app): …`, `chore: …`; `!` or `BREAKING CHANGE:` for a breaking change): release-please computes the version and
the changelog from them (ADR 0012). A pull request title is **not** a conventional header: it starts with the story id
(`US-APP-31: add the release workflow`), because GitHub copies it into the merge commit body. Pull requests are merged
with a merge commit. The `commit-lint` workflow checks both on every pull request (`commitlint` and `pr-title-guard`).

```sh
tools/ci/pr-title-guard-test.sh      # the PR title rule on sample titles
tools/ci/commitlint-config-test.sh   # commitlint.config.mjs on sample messages (needs Node and npm)
```

## Agents

See [AGENTS.md](AGENTS.md).

## Releases

Releases are drafts made by the `release` workflow (ADR 0012), started by hand on `main` (Actions → release → Run
workflow). Nothing starts it by itself.

1. **Run A** opens or updates the release PR: release-please picks the next version from the Conventional Commits since
   the last release and writes `version.txt`, `CHANGELOG.md` and `.release-please-manifest.json`. Approve its checks,
   read the changelog, merge it with a merge commit.
2. **Run B** tags the merge, creates the **draft** release, builds the APK (no secrets), signs it in the `release`
   environment after your approval (`tools/release/sign-apk.sh`, key and certificate in
   [docs/release-signing.md](docs/release-signing.md)) and attaches `gardeno-X.Y.Z.apk` and its `.sha256`.
3. In the draft, replace « À RÉDIGER EN FRANÇAIS AVANT PUBLICATION » with a short French paragraph for the gardener,
   then publish it.

`version.txt` is written only by release-please. The app's `versionName` is its content and `versionCode` is
`major*10000 + minor*100 + patch` (minor and patch stay below 100). Never lower the version with `Release-As`.

```sh
tools/release/compose-notes-test.sh
BUILD_TOOLS=$ANDROID_HOME/build-tools/36.0.0 tools/release/sign-apk-test.sh app/build/outputs/apk/release/app-release-unsigned.apk
```

## License

[MIT](LICENSE)
