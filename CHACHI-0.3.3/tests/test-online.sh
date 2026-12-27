#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${HOST_JSON_JAR:?Indica ruta de org.json para JVM de prueba; no se usa en el APK}"
out=$(mktemp -d); trap 'rm -rf "$out"' EXIT
javac -encoding UTF-8 -cp "$HOST_JSON_JAR" -d "$out" src/app/chachi/companero/{Local,Dialogue,AgendaText,PublicQuery,OnlineCall,ChatProvider,GroqProvider,OpenRouterProvider,ProviderChain,ProviderFailure,ChachiController}.java tests/app/chachi/companero/{OnlinePolicyTest,ControllerTest}.java
java -cp "$out:$HOST_JSON_JAR" app.chachi.companero.OnlinePolicyTest

java -cp "$out:$HOST_JSON_JAR" app.chachi.companero.ControllerTest
