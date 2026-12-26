#!/usr/bin/env bash
# ci-errors.sh <runId>: waits for a port run and prints each failed target's compiler errors.
R=joao-pedro-caristeo/ender_compass_waystones
timeout 590 gh run watch "$1" --repo $R >/dev/null 2>&1
gh api "repos/$R/actions/runs/$1/jobs?per_page=100" --jq '.jobs[] | select(.name|startswith("build")) | "\(.conclusion) \(.name) \(.id)"' | while read c n1 n2 id; do
  echo "== $c $n2"
  [ "$c" = failure ] && gh api "repos/$R/check-runs/$id/annotations" --jq '.[] | select(.annotation_level=="failure") | .message' | grep -v "Process completed with exit code" | sed 's|/home/runner/work/ender_compass_waystones/ender_compass_waystones/targets/||' | head -40
done
