#!/usr/bin/env bash
# new-target.sh <loader> <mc> <loaderVersion> <java> <packFormat> [sharedDir] [mcRange]
# Copies the 1.20.1 target of the same loader and swaps the version numbers.
set -euo pipefail
cd "$(dirname "$0")/../targets"
loader=$1 mc=$2 lv=$3 java=$4 pack=$5 shared=${6:-forge-1.20.1/shared} range=${7:-[$2]}
t="$loader-$mc"; src="$loader-1.20.1"
rm -rf "$t"; mkdir -p "$t"; cp -r "$src/src" "$t/src"
sed -e "s|forge-1.20.1/shared|$shared|" -e "s|JavaLanguageVersion.of(17)|JavaLanguageVersion.of($java)|" \
    -e "s|forge:1.20.1-47.4.32|forge:$mc-$lv|" -e "s|minecraft:1.20.1'|minecraft:$mc'|" \
    -e "s|fabric-api:0.92.13+1.20.1|fabric-api:$lv|" "$src/build.gradle" > "$t/build.gradle"
sed -i "s|\"pack_format\": 15|\"pack_format\": $pack|" "$t/src/main/resources/pack.mcmeta"
if [[ $loader == forge ]]; then
  major=${lv%%.*}
  sed -i -e "s|\[47,)|[$major,)|g" -e "s|versionRange=\"\[1.20.1\]\"|versionRange=\"$range\"|" "$t/src/main/resources/META-INF/mods.toml"
else
  sed -i -e "s|\"minecraft\": \"1.20.1\"|\"minecraft\": \"$mc\"|" -e "s|\"java\": \">=17\"|\"java\": \">=$java\"|" "$t/src/main/resources/fabric.mod.json"
fi
echo "$t"
