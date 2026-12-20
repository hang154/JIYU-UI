#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
umask 077
tools="$PWD/../../../../toolchains/nubi-build-tools"
if [[ -x build/jdk21/bin/java ]];then export JAVA_HOME="$PWD/build/jdk21";fi
export JAVA_HOME="${JIYU_JDK:-${JAVA_HOME:-$tools/jdk}}"
export ANDROID_HOME="${ANDROID_HOME:-$tools/sdk}"
export PATH="$JAVA_HOME/bin:$PATH"
mkdir -p build/{signal,jvm,java}
exec 8>build/signal.lock
flock 8
ver=0.110.0
fetch() {
    local url=$1 path=$2 sha=$3
    if ! test -s "$path"; then
        curl --retry 5 --retry-all-errors -fsSL "$url" -o "$path.part"
        echo "$sha  $path.part" | sha256sum -c -
        mv "$path.part" "$path"
    fi
    echo "$sha  $path" | sha256sum -c -
}
for lib in client android; do
    file="libsignal-$lib-$ver"
    if [[ $lib == client ]];then
        file+=.jar
        sum=00dfa25701212d82dae1e9f42341a856190d9316e36433124dcacedfe28854e8
    else
        file+=.aar
        sum=e1befd95c7f77a991d0b39238348d12f16b74530bafb376d6add9b4070c5e73d
    fi
    fetch "https://build-artifacts.signal.org/libraries/maven/org/signal/libsignal-$lib/$ver/$file" "build/signal/$file" "$sum"
done
# Preserve official classes and production JNI. Exclude desktop/test binaries on Android.
if [[ ! -s build/signal/client.jar || ! -s build/signal/android.aar || ! -s build/signal/libsignal_jni.so || ! -e build/signal/prepared-$ver || $0 -nt build/signal/prepared-$ver || prepare.py -nt build/signal/prepared-$ver ]];then
    rm -f "build/signal/prepared-$ver"
    python3 prepare.py "$ver"
    touch "build/signal/prepared-$ver"
fi
if [[ ${1:-} == android ]];then exit;fi
mvn=https://repo.maven.apache.org/maven2
fetch "$mvn/org/json/json/20240303/json-20240303.jar" build/jvm/json.jar 3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed
fetch "$mvn/org/jetbrains/kotlin/kotlin-stdlib/2.2.20/kotlin-stdlib-2.2.20.jar" build/jvm/kotlin.jar 8836ccffd3585fadda9901244b20d42901d2f3cd581058d8434e2ffabcf3a3e7
fetch "$mvn/org/jetbrains/kotlinx/kotlinx-coroutines-core-jvm/1.10.2/kotlinx-coroutines-core-jvm-1.10.2.jar" build/jvm/coroutines.jar 5ca175b38df331fd64155b35cd8cae1251fa9ee369709b36d42e0a288ccce3fd
javac --release 17 -encoding UTF-8 -cp 'build/jvm/*:build/signal/client.jar' -d build/java core/*.java pc/Bridge.java
