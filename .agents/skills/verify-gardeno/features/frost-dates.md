# Frost-date entry

The `Dates de gel` screen lets a gardener choose spring and fall frost dates manually; those dates personalize the garden calendar and remain saved between app processes.

## Sub-features

- `frost-open` opens the frost-date screen from its bottom navigation tab.
- `frost-type` accepts real dates in `jj/mm` format through the visible fields.
- `frost-persist` retains the entered dates for later calendar and app launches.
- `frost-suggestion` offers location- and place-based suggestions as alternate user paths.

## How to get to it (user POV)

- Choose the `Dates de gel` tab (`tab:dates-de-gel`) in the bottom navigation.
- Enter dates in `Dernier gel (jj/mm)` (`field:last-frost`) and `Premier gel (jj/mm)` (`field:first-frost`), then choose `Utiliser mes dates` (`action:use-typed-dates`).
- Alternatively, choose `Utiliser ma position` or search and choose a place on the same screen before accepting the displayed suggestion.

## Driving it with Gardeno Android instrumentation

Preconditions:

- Follow the skill's Launch and Doctor steps on the clean, dedicated API 36 emulator.
- Use the whole ordered `GardenProcessDeathTest` class; it resets app data before the typed-date journey.

- **Open the date screen.** Run `.\gradlew.bat connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=io.github.wetwicky.gardeno.GardenProcessDeathTest'`. The second test chooses `tab:dates-de-gel`.
- **Enter frost dates.** In that test, `field:last-frost` receives `29/04`, `field:first-frost` receives `14/10`, and `action:use-typed-dates` is clicked through the app UI.
- **Confirm the visible and saved result.** The test opens `tab:calendrier` and asserts the tomato transplant description; its process-death test checks `garden.json` retains `10-14`. Keep the test log, calendar screenshot, and saved JSON.

## Gotchas

- Location permission is requested only after the user taps `Utiliser ma position`; do not grant it by default or treat its unexercised branch as verified.
- Place search and location suggestions are separate paths from typed dates. This end-to-end recipe verifies typed dates only; report the other paths as unverified unless separately driven.
- Dates must be real `jj/mm` values. The test's `29/04` and `14/10` are deterministic inputs, not a claim that those are right for every gardener.
