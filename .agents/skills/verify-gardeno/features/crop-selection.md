# Crop selection

The Catalogue lets a gardener browse Gardeno's crop choices, select what they grow, and see those choices retained when the app is opened again.

## Sub-features

- `catalogue-open` opens the crop catalog from the cold start or the Catalogue tab.
- `crop-select` selects a crop with its catalog row.
- `crop-persist` retains selected crops after the app process ends.

## How to get to it (user POV)

- Start Gardeno with an empty garden; its cold-start destination is `Catalogue`.
- Choose the `Catalogue` tab (`tab:catalogue`) from another app screen.
- Select or deselect a crop row, such as `Tomates` (`crop:tomatoes`) or `Ail` (`crop:garlic`).

## Driving it with Gardeno Android instrumentation

Preconditions:

- Follow the skill's Launch and Doctor steps on the clean, dedicated API 36 emulator.
- Use the whole ordered `GardenProcessDeathTest` class; it clears `garden.json` before the journey.

- **Open the fresh catalog.** Launch Gardeno from the Launch recipe. `GardenProcessDeathTest.test1_aColdStartWithNoGardenFileOpensTheCatalogue` asserts `screen:catalogue` is visible and `crop:tomatoes` is initially off.
- **Select crops.** Run `.\gradlew.bat connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=io.github.wetwicky.gardeno.GardenProcessDeathTest'`. Its second test scrolls to `crop:tomatoes` and `crop:garlic` and clicks both rows.
- **Confirm persistence.** The third test launches a new app process, opens on `Calendrier`, returns to `Catalogue`, and asserts tomatoes and garlic are selected while peas are not. Preserve the test log and `garden.json` captured by the skill.

## Gotchas

- The instrumentation class deletes the app's `garden.json`; never run it on the pilot phone or a shared emulator.
- Do not run an individual method or reorder the class: its process-death checks depend on the preceding test methods.
- `TimelineRenderingTest` renders `CalendarScreen` directly and is not proof of the user's catalog-selection path.
