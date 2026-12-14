#!/usr/bin/env bash
# US-APP-32: PR titles must not be Conventional Commit headers (ADR 0012). Runs pr-title-guard.sh on sample titles.
set -uo pipefail
GUARD="$(dirname "$0")/pr-title-guard.sh"
failures=0

expect() { # expect <pass|fail> <head ref> <title>
  local want="$1" head="$2" title="$3" got
  if TITLE="$title" HEAD_REF="$head" "$GUARD" >/dev/null 2>&1; then got=pass; else got=fail; fi
  if [ "$got" = "$want" ]; then
    echo "ok   $want  [$head] $title"
  else
    echo "FAIL want $want, got $got  [$head] $title"
    failures=$((failures + 1))
  fi
}

expect pass feature/US-APP-31 "US-APP-31: add the release workflow"
expect pass feature/US-APP-31 "US-APP-31: feat: add the screen"
expect pass feature/x "Add the About screen"
expect pass feature/x "Fix: capital letter is not a type"
expect fail feature/x "feat: add the About screen"
expect fail feature/x "fix(sync): keep the garden after an update"
expect fail feature/x "feat!: drop Android 7"
expect fail feature/x "refactor(core)!: rename the season type"
expect fail feature/x "chore: tidy"
expect fail feature/x "ci: add the release workflow"
expect fail feature/x "revert: feat: add the About screen"
expect pass release-please--branches--main "chore(main): release 0.3.0"
expect pass dependabot/gradle/org.junit-junit-bom-6.1.3 "build(deps): bump org.junit:junit-bom from 5.14.5 to 6.1.3"

if [ "$failures" -ne 0 ]; then
  echo "$failures case(s) failed"
  exit 1
fi
echo "all cases passed"
