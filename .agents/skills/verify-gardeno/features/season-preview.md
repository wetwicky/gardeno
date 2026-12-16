# Next-season preview

From the calendar, a gardener can preview the next season and return to the current one without changing the saved crop selections or frost dates.

## Sub-features

- `preview-next` switches the displayed calendar to the next season.
- `preview-return` returns to the current season.
- `preview-transient` keeps the underlying saved garden unchanged.

## How to get to it (user POV)

- Open the `Calendrier` tab (`tab:calendrier`).
- Choose `Saison suivante` (`action:next-season`) to preview the next year.
- Choose `Saison actuelle` (`action:current-season`) to return.

## Driving it with Gardeno's Robolectric Compose UI test

Preconditions:

- Use the repository's JDK 21 and Android SDK environment.
- This test uses a fixed date of 31 December 2026 and a fixture garden so the year-boundary result is deterministic.

- **Preview next season.** Run `.\gradlew.bat :app:testDebugUnitTest --tests 'io.github.wetwicky.gardeno.CalendarSeasonTest.nextSeasonShowsTheSameGardenAndReturningDoesNotChangeIt'`. The test opens the `Calendrier` tab and clicks `action:next-season`.
- **Verify the preview.** `calendar:season` reads `Saison 2027`, and `bar:garlic:plant` exposes the expected autumn planting window.
- **Return to current season.** The test scrolls to and clicks `action:current-season`; `calendar:season` reads `Saison 2026`.
- **Verify no saved-garden mutation.** The test compares the garden state before and after both buttons and asserts it is unchanged.

## Gotchas

- The preview screen is driven through the production `CalendarScreen` controls, but the test uses Robolectric and a fixed fixture clock; it is not a real-device cold-start proof.
- The app resets the preview when the current year changes. Do not persist the preview year as garden data or treat it as a new frost-date choice.
