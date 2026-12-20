#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -d build/jdk21 ]]; then export PATH="$PWD/build/jdk21/bin:$PATH";fi
./build.sh
cp='build/java:build/jvm/*:build/signal/client.jar'
javac --release 17 -cp "$cp" -d build/java tests/SignalTest.java
java -ea -Djava.library.path=build/signal -cp "$cp" ai.nubi.secure.SignalTest "$@"
