#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${JAVA_HOME_17:?Set JAVA_HOME_17 to a JDK 17 installation}"
: "${JAVA_HOME_21:?Set JAVA_HOME_21 to a JDK 21 installation}"
: "${JAVA_HOME_25:?Set JAVA_HOME_25 to a JDK 25 installation}"
export JAVA_HOME_17 JAVA_HOME_21 JAVA_HOME_25
version=$(sed -n 's/^mod_version=//p' gradle.properties)
mkdir -p dist
JAVA_HOME="$JAVA_HOME_21" ./gradlew build --console=plain
cp "build/libs/endercompass-$version.jar" "dist/endercompass-neoforge-1.21.1-$version.jar"
targets=(
    forge-1.20.1 fabric-1.20.1
    fabric-1.21.1
    forge-1.21.11 fabric-1.21.11 neoforge-1.21.11
    forge-26.2 fabric-26.2 neoforge-26.2
    forge-26.3 fabric-26.3 neoforge-26.3
    forge-26.4 fabric-26.4 neoforge-26.4
)
for target in "${targets[@]}"; do
    JAVA_HOME="$JAVA_HOME_25" ./targets/gradlew -p targets -Ptarget="$target" ":$target:build" --console=plain
    if [[ "$target" == forge-1.20.1 ]]; then
        source="targets/$target/build/libs/endercompass-$target-$version-srg.jar"
    else
        source="targets/$target/build/libs/endercompass-$target-$version.jar"
    fi
    cp "$source" "dist/endercompass-$target-$version.jar"
done
(cd dist && for jar in endercompass-*"$version".jar; do shasum -a 256 "$jar" > "$jar.sha256"; done)
