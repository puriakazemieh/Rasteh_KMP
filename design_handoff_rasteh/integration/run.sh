#!/bin/sh
set -eu
export EXCHANGE_PROBE="$(cd "$(dirname "$0")" && pwd)"
EXCHANGE_CLASSPATH=$(mktemp)
export EXCHANGE_CLASSPATH
trap 'rm -f "$EXCHANGE_CLASSPATH"' EXIT
cd "$EXCHANGE_PROBE/../.."
./gradlew --max-workers=2 -I "$EXCHANGE_PROBE/probe.gradle" "$@" :core:data:exportExchangeProbe
cd ../Rasteh_Kotlin_Spring_Boot
./gradlew --max-workers=1 -I "$EXCHANGE_PROBE/probe.gradle" test --tests '*ExchangeLocalTest'
