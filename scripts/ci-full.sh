#!/usr/bin/env bash
# ci-full.sh <runId> <target>: compiler errors with their symbol lines, deduplicated.
R=joao-pedro-caristeo/ender_compass_waystones
JOB=$(gh api "repos/$R/actions/runs/$1/jobs?per_page=100" --jq ".jobs[]|select(.name|contains(\"($2)\"))|.id")
gh api repos/$R/actions/jobs/$JOB/logs | sed 's/^[0-9TZ:.-]* //' | grep -A3 "error:" | grep -E "error:|symbol:|location:|^\s+\S.*;$" \
 | sed 's|.*/endercompass/||' | grep -v "^--" | awk '!seen[$0]++' | head -${3:-80}
