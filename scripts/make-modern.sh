#!/usr/bin/env bash
# make-modern.sh <mc> <neo> <forge> <fabricApi> <pack> <base>: clone the three loaders and adapt them.
set -e; D=$(dirname "$0")
"$D/clone-target.py" neoforge $1 $2 $5 $6 >/dev/null
[ "$3" != - ] && "$D/clone-target.py" forge $1 $3 $5 ${7:-$6} >/dev/null
[ "$4" != - ] && "$D/clone-target.py" fabric $1 $4 $5 $6 >/dev/null
f=targets/forge-$1/src/main/resources/META-INF/mods.toml
[ -f $f ] && sed -i "s/loaderVersion=\"\[[0-9]*,)\"/loaderVersion=\"[${3%%.*},)\"/" $f
"$D/modern-adapt.py" $1
