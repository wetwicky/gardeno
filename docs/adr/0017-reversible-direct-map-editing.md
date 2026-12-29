# Use reversible direct manipulation for map edits

## Context and Problem Statement

Editing a Garden Map through forms and coordinates for every change makes arranging and adjusting visible objects indirect. Direct gestures must not silently commit partial changes.

## Considered Options

- Use a touch-first canvas with reversible direct manipulation and exact numeric editing.
- Require form-based coordinate entry for every edit.

## Decision Outcome

Use explicit selection and placement on a touch-first canvas, while retaining exact numeric editing. Completed mutations are atomic, autosaved and undoable; unfinished or invalid previews are discarded.

### Consequences

- Good, because direct gestures do not silently commit partial changes.
- Undo history is session-local and independent per map.

## More Information

See [US-APP-40](https://github.com/wetwicky/gardeno/issues/81) and [US-APP-55](https://github.com/wetwicky/gardeno/issues/98).
