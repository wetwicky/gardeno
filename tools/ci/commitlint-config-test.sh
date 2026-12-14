#!/usr/bin/env bash
# US-APP-32: runs commitlint with the repo's commitlint.config.mjs on sample commit messages.
# Uses the commitlint versions bundled in wagoid/commitlint-github-action v6.2.1 (the CI check). Needs Node and npm;
# the packages go to a temporary folder, or to COMMITLINT_HOME when it is set (reused between runs).
set -uo pipefail
REPO="$(cd "$(dirname "$0")/../.." && pwd)"
HOME_DIR="${COMMITLINT_HOME:-$(mktemp -d)}"
if [ ! -x "$HOME_DIR/node_modules/.bin/commitlint" ]; then
  npm install --silent --no-save --no-audit --no-fund --prefix "$HOME_DIR" \
    @commitlint/cli@19.2.1 @commitlint/config-conventional@19.1.0 >/dev/null || exit 1
fi
# commitlint resolves "extends" from the config's folder, so the config is linted from a copy next to node_modules.
lint() { cp "$REPO/commitlint.config.mjs" "$HOME_DIR/" && (cd "$HOME_DIR" && printf '%s' "$1" | node_modules/.bin/commitlint --config commitlint.config.mjs); }
failures=0

expect() { # expect <pass|fail> <message>
  local want="$1" message="$2" got
  if lint "$message" >/dev/null 2>&1; then got=pass; else got=fail; fi
  if [ "$got" = "$want" ]; then
    echo "ok   $want  $(printf '%s' "$message" | head -n 1)"
  else
    echo "FAIL want $want, got $got  $(printf '%s' "$message" | head -n 1)"
    failures=$((failures + 1))
  fi
}

expect fail "fixed stuff"
expect fail "US-APP-27: credit the sources"
expect fail "Feat: add the About screen"
expect fail "feat add the About screen"
expect fail "feat: "
expect fail "feature: add the About screen"
expect pass "feat: add the About screen"
expect pass "fix(sync): keep the garden after an update"
expect pass "test(app): the licence and dataset links of each credit are links"
expect pass "feat(app): À propos screen with the credits of the bundled data"
expect pass "build(deps): bump org.junit:junit-bom from 5.14.5 to 6.1.3"
expect pass "feat!: drop Android 7"
expect pass "chore(main): release 0.3.0"
expect pass "$(printf 'docs: say which columns are used\n\nThis body line is deliberately much longer than one hundred characters, because bots and links write long lines.')"
expect pass "$(printf 'Merge pull request #37 from wetwicky/feature/US-APP-27\n\nfeat: add the about screen')"
expect pass "Merge branch 'main' into feature/x"

report="$(lint "fixed stuff" 2>&1)"
if [[ "$report" == *"https://www.conventionalcommits.org/"* ]]; then
  echo "ok   a failure links to the expected format"
else
  echo "FAIL a failure does not link to the expected format"
  failures=$((failures + 1))
fi

if [ "$failures" -ne 0 ]; then
  echo "$failures case(s) failed"
  exit 1
fi
echo "all cases passed"
