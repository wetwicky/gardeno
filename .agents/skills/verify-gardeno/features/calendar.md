# Personalized season calendar

The `Calendrier` screen shows sowing and planting windows for the selected crops, calculated from the frost dates the gardener chose.

## Sub-features

- `calendar-open` opens the calendar from bottom navigation or after a saved garden is restored.
- `calendar-empty` explains when crops or frost dates are missing.
- `calendar-timeline` shows the selected crops' French date windows on the season timeline.
- `calendar-persist` restores the personalized calendar after app-process death.

## How to get to it (user POV)

- Choose the `Calendrier` tab (`tab:calendrier`) in the bottom navigation.
- On a saved garden containing at least one crop and frost dates, reopen Gardeno; the cold-start destination is the personalized calendar.
- Scroll the timeline to a crop's sowing or planting window; its bar exposes a spoken content description such as `bar:tomatoes:transplant`.

## Driving it with Gardeno Android instrumentation

Preconditions:

- Follow the skill's Launch and Doctor steps on the clean, dedicated API 36 emulator.
- Use the whole ordered `GardenProcessDeathTest` class so it creates tomatoes and garlic selections and enters both frost dates through the UI.

- **Build the garden through the user screens.** Run `.\gradlew.bat connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=io.github.wetwicky.gardeno.GardenProcessDeathTest'`. The second test selects tomatoes and garlic, enters `29/04` and `14/10`, and chooses `tab:calendrier`.
- **Verify a visible calendar result.** The test asserts the accessible description for `bar:tomatoes:transplant` is `Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 3 juin`.
- **Verify restoration and side effects.** The third test opens a new app process and asserts the calendar and bar are restored. The skill captures `calendar.png`, `calendar-window.xml`, the instrumentation log, and `garden.json`.
- **Check season preview.** For the transient next-year view, use the separate [next-season recipe](./season-preview.md).

## Gotchas

- Without selected crops or frost dates, the calendar intentionally shows the corresponding French prompt rather than a timeline.
- The next-season preview is transient and must not be interpreted as a change to the saved garden.
- `TimelineRenderingTest` verifies low-level timeline geometry by rendering the screen directly. It does not replace the MainActivity user-path and process-restoration proof above.
- The README describes ICS export as part of the vision, but the current app navigation has no export control; do not claim export was verified.
