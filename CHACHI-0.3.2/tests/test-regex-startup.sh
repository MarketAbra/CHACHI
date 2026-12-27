#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac -encoding UTF-8 -d "$out" src/app/chachi/companero/{Local,Dialogue,AgendaText}.java tests/app/chachi/companero/RegexStartupTest.java
java -cp "$out" app.chachi.companero.RegexStartupTest
if [[ "${1:-}" == '--icu' ]]; then
  java -cp "$out" app.chachi.companero.RegexStartupTest --patterns | python3 tests/test-regex-icu.py
fi
