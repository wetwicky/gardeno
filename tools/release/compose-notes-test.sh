#!/usr/bin/env bash
# US-APP-31: the draft release notes are the French header, the gardener paragraph marker, then release-please's
# changelog under « Détails techniques ». Runs compose-notes.sh on a sample changelog.
set -uo pipefail
DIR="$(cd "$(dirname "$0")" && pwd)"
HEADER="$DIR/../../docs/release-notes-header.fr.md"
WORK="$(mktemp -d)"; trap 'rm -rf "$WORK"' EXIT
failures=0
check() { # check <description> <command...>
  local what="$1"; shift
  if "$@"; then echo "ok   $what"; else echo "FAIL $what"; failures=$((failures + 1)); fi
}
line_of() { grep -nF -m1 -- "$1" "$2" | cut -d: -f1; }

cat > "$WORK/changelog.md" <<'EOF'
## [0.3.0](https://github.com/wetwicky/gardeno/compare/v0.2.0...v0.3.0) (2026-12-15)


### Features

* **app:** make the licence and dataset links of the credits tappable ([d57280c](https://github.com/wetwicky/gardeno/commit/d57280c))
EOF
"$DIR/compose-notes.sh" "$HEADER" < "$WORK/changelog.md" > "$WORK/notes.md"
check "composes the notes" test "$?" -eq 0
check "the header says never to uninstall to update" grep -q "ne désinstallez jamais" "$HEADER"
check "the header links to NOTICE.md" grep -q "NOTICE.md" "$HEADER"
check "the notes start with the French header" \
  test "$(head -c "$(wc -c < "$HEADER")" "$WORK/notes.md")" = "$(cat "$HEADER")"
check "the notes have the marker for the gardener paragraph" grep -q "À RÉDIGER EN FRANÇAIS AVANT PUBLICATION" "$WORK/notes.md"
check "the technical details are under « Détails techniques »" grep -q "^## Détails techniques" "$WORK/notes.md"
check "the marker comes before the technical details" \
  test "$(line_of "À RÉDIGER" "$WORK/notes.md")" -lt "$(line_of "## Détails techniques" "$WORK/notes.md")"
check "the changelog follows « Détails techniques »" \
  test "$(tail -n +"$(line_of "## Détails techniques" "$WORK/notes.md")" "$WORK/notes.md" | tail -n "$(wc -l < "$WORK/changelog.md")")" = "$(cat "$WORK/changelog.md")"
"$DIR/compose-notes.sh" "$HEADER" < "$WORK/notes.md" > "$WORK/again.md"
check "composing notes that are already composed changes nothing (a re-run)" cmp -s "$WORK/notes.md" "$WORK/again.md"

if [ "$failures" -ne 0 ]; then
  echo "$failures check(s) failed"
  exit 1
fi
echo "all checks passed"
