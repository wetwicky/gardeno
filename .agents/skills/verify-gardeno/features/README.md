# Gardeno verification map

This map is the maintained source for verifying Gardeno's visible Android user journeys. Read it before driving the app, then follow the matching feature recipe.

## Baseline preconditions

- Follow [the verification skill](../SKILL.md) to build the APK and start a clean, dedicated `gardeno-verify` API 36 emulator.
- Run Doctor and confirm the only connected Android device is `emulator-5554`, running the expected Gardeno build.
- The app opens on `Catalogue` with an empty garden. Crop, ECCC frost-station, and Québec place data are bundled in the APK; no login, server, or seed script is required.
- `GardenProcessDeathTest` intentionally deletes and rewrites `garden.json`. Run it only on the dedicated disposable emulator, and run the entire class in method order.

## Driving conventions

- Use the exact Gradle task and test class in the feature recipe. Prefer the app's `testTag` selectors to text positions or coordinates.
- Start each end-to-end run from the fresh AVD described in the skill. Do not drive an emulator or phone owned by another user or run.
- A successful test assertion is not a screenshot: capture the user action log, the resulting screen, and the saved garden data where the recipe requires it.
- The map covers the paths listed in each file. Explicitly report any alternate entry point not exercised; do not claim it was verified through another path.
- Keep evidence in `%LOCALAPPDATA%\Gardeno\verification\<runId>` and preserve it during Cleanup.

## Features

- [Crop selection](./crop-selection.md) covers browsing the catalog and keeping the chosen crops after process death.
- [Frost-date entry](./frost-dates.md) covers user-entered spring and fall frost dates and their persistence.
- [Personalized calendar](./calendar.md) covers the visible season timeline generated from selected crops and frost dates.
- [Next-season preview](./season-preview.md) covers previewing the next season and returning to the current one without changing the saved garden.
