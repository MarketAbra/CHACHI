#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d); trap 'rm -rf "$out"' EXIT
javac -encoding UTF-8 -d "$out" src/app/chachi/companero/VoiceFlow.java tests/app/chachi/companero/VoiceFlowTest.java
java -cp "$out" app.chachi.companero.VoiceFlowTest
