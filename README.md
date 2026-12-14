# gardeno

Quebec garden app: an Android app that is the gardener's calendar.

## Problem

A Quebec home gardener needs to know *what to sow or plant, and when*, for a short season. The date that matters is last spring frost (and first fall frost for garlic), which changes with place. A one-size ICS file is either too early or too late for half of the province. The gardener also only wants dates for the crops they actually grow.

## Users

- **Pilot (now):** Michael Vincent, for his own garden in Quebec.
- **Later:** other home gardeners in southern Quebec (zones 3a–5b). The app stays fully free for now (decision 2026-12-01, $0 rule). No paid PRO split is defined.

## Vision

An Android app that is the gardener's calendar. The gardener picks the crops they want to plant. The app resolves a last-frost date (and a first-frost date) from the device location or from a place the gardener chooses, and shows sowing and planting dates relative to that date. Methods follow the agronomic research: indoor start, direct sow, transplant, bulb/tuber, perennial planted once, and fall planting for garlic. The calendar lives in the app; the gardener can also export an ICS file for an external calendar.

## Scope

### MVP (current)

Keep it simple, with a clean interface that is easy to test automatically.

- Browse a crop catalog of the **30 crops** in the agronomic research (listed in [US-APP-01, issue #1](https://github.com/wetwicky/gardeno/issues/1)).
- Select the crops to plant.
- Use a last-frost date (and first-frost date) from location, a chosen place, or a date the gardener enters.
- See personalized sowing and planting windows for those crops.
- Export those dates as ICS.
- Every MVP story has automated BDD acceptance tests and TDD unit coverage.

The in-app language for the pilot is French.

### Post-MVP (not detailed)

Harvest tracking, watering tracking, notifications and reminders, and a garden journal. Notifications wait until Michael decides he wants them.

### Later

Monetization: the app stays fully free for now (decision 2026-12-01). A paid PRO split was never defined and is not taken, because a paid model would later require paid store accounts ($0 rule, flagged).

## Product decisions (2026-12-01)

- The calendar's season switches on 1 January.
- Tender transplants are planted at last frost + 5 weeks.
- The app stays fully free for now.
- ECCC (Environment and Climate Change Canada, the frost-date data source) is not contacted for the private pilot. The licence must be confirmed ([US-APP-11](https://github.com/wetwicky/gardeno/issues/13)) before any public release.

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

The Python data tooling is in [tools/frost-data](tools/frost-data/README.md). CI runs both on every pull request.

Frost-date suggestions (« Utiliser ma position », place search) need the ECCC frost stations and the Québec places,
which are generated on your computer with `python -m frost_data.build` and never committed (ADR 0002, option 1).
Without them the app still works with typed dates; the CI build and its APK carry no ECCC-derived file.

## Agents

See [AGENTS.md](AGENTS.md).

## License

[MIT](LICENSE)
