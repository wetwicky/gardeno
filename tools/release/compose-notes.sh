#!/usr/bin/env bash
# US-APP-31, ADR 0012 decision 5: composes the draft release notes.
#   compose-notes.sh <header.md> < release-please-body > notes.md
# Notes = the French header, the marker where Michael writes the gardener paragraph, then release-please's English
# changelog under « Détails techniques ». A body that already starts with the header is printed unchanged (re-runs).
set -euo pipefail
HEADER="${1:?usage: compose-notes.sh <header.md> < body}"
BODY="$(cat)"
if [[ "$BODY" == "$(cat "$HEADER")"* ]]; then
  printf '%s\n' "$BODY"
  exit 0
fi
cat "$HEADER"
printf '\n### Ce qui change pour le jardinier\n\nÀ RÉDIGER EN FRANÇAIS AVANT PUBLICATION\n\n## Détails techniques (anglais)\n\n'
printf '%s\n' "$BODY"
