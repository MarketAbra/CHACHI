#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac -encoding UTF-8 -d "$out" src/app/chachi/companero/{Local,Dialogue,AgendaText}.java tests/app/chachi/companero/{PolicyTest,DialogueTest,PatchTest}.java
java -cp "$out" app.chachi.companero.PolicyTest
java -cp "$out" app.chachi.companero.DialogueTest

java -cp "$out" app.chachi.companero.PatchTest
