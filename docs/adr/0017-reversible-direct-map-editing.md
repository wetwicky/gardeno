# Use reversible direct manipulation for map edits

Garden Maps use a touch-first canvas with explicit selection and placement rather than requiring coordinates in a form for every edit; exact numeric editing remains available. Completed mutations are atomic, autosaved and undoable, while unfinished or invalid previews are discarded, so direct gestures do not silently commit partial changes. Undo history is session-local and independent per map. See [US-APP-40](https://github.com/wetwicky/gardeno/issues/81) and [US-APP-55](https://github.com/wetwicky/gardeno/issues/98).
