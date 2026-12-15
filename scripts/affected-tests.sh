#!/usr/bin/env bash
# Prints the Gradle commands that test the paths changed since a base branch, as mapped in
# scripts/affected-tests.tsv. A path the table does not know prints the "run everything" commands.
#
# Usage: scripts/affected-tests.sh [--base <ref>] [--fail-fast] [--self-test] [path...]
#   --base       the branch to diff against (default feature/worldgen-books)
#   --fail-fast  add -PgameTestFailFast=true to the game commands, for merge checks
#   path...      check these paths instead of the diff against the base
#   --self-test  check the mapping for a few sample paths and exit
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
table="$here/affected-tests.tsv"
base=feature/worldgen-books
fail_fast=
self_test=
paths=()
while [ $# -gt 0 ]; do
  case $1 in
    --base) base=$2; shift 2 ;;
    --fail-fast) fail_fast=1; shift ;;
    --self-test) self_test=1; shift ;;
    *) paths+=("$1"); shift ;;
  esac
done

# Prints one gradle command per scenario filter for the given changed paths.
plan() {
  local -a order=()
  local -A tasks_for=()
  local path glob tasks filter task found
  for path in "$@"; do
    found=
    while IFS=$'\t' read -r glob tasks filter; do
      case $glob in ''|'#'*) continue ;; esac
      # shellcheck disable=SC2053 # the table's first column is a glob on purpose
      if [[ $path == $glob ]]; then
        found=1
        break
      fi
    done < "$table"
    if [ -z "$found" ]; then
      echo "unknown path, run everything: $path"
      plan_everything
      return 0
    fi
    [ "$tasks" = "-" ] && continue
    if [ -z "${tasks_for[$filter]+x}" ]; then
      order+=("$filter")
      tasks_for[$filter]=
    fi
    for task in $tasks; do
      case " ${tasks_for[$filter]} " in *" $task "*) ;; *) tasks_for[$filter]+=" $task" ;; esac
    done
  done
  for filter in "${order[@]}"; do
    command_for "${tasks_for[$filter]}" "$filter"
  done
}

plan_everything() {
  command_for "test runGameTestLaunches runServerTests runLootTweakerServerTests" "-"
}

# Prints "./gradlew <tasks> [-PgameTestOnly=<filter>] [-PgameTestFailFast=true]".
command_for() {
  local line="./gradlew${1:+ }${1# }"
  [ "$2" != "-" ] && line="$line -PgameTestOnly=$2"
  [ -n "$fail_fast" ] && line="$line -PgameTestFailFast=true"
  echo "$line"
}

if [ -n "$self_test" ]; then
  failures=0
  check() {
    local expected=$1; shift
    local actual
    actual=$(plan "$@")
    if [ "$actual" = "$expected" ]; then
      echo "ok    $*"
    else
      echo "FAIL  $*"
      echo "      expected: $expected"
      echo "      actual:   $actual"
      failures=$((failures + 1))
    fi
  }
  check "" docs/modpack-cost-files.md
  check "./gradlew runGameTestsSmeStable" src/gameTest/resources/sme-configs/player-stable/somanyenchantments.cfg
  check "./gradlew runGameTestsSmeBeta" src/gameTest/resources/sme-configs/player-beta/somanyenchantments.cfg
  check "./gradlew test runGameTestsSmeStable runGameTestsSmeDefault runGameTestsSmeBeta -PgameTestOnly=sme-fixture" \
    src/test/resources/sme-fixtures/player-stable.tsv
  check "./gradlew runGameTestsSmeStable runGameTestsSmeDefault -PgameTestOnly=mod,filter" \
    src/gameTest/java/com/dinoyoshi/immersiveenchanting/gametest/ModFilterScenarios.java
  check "./gradlew test runGameTestLaunches" \
    src/main/java/com/dinoyoshi/immersiveenchanting/gui/tab/enchanting/EnchantingTab.java
  check "./gradlew test runGameTestLaunches runServerTests runLootTweakerServerTests" \
    src/main/java/com/dinoyoshi/immersiveenchanting/loot/LootInjection.java
  check "./gradlew runLootTweakerServerTests" \
    src/gameTest/java/com/dinoyoshi/immersiveenchanting/gametest/LootTweakerScenarios.java
  check "./gradlew runLootTweakerServerTests" src/gameTest/resources/loottweaker/scripts/loot.zs
  check "./gradlew test runGameTestLaunches runServerTests runLootTweakerServerTests" \
    src/main/java/com/dinoyoshi/immersiveenchanting/loot/GenerationScopes.java
  check "./gradlew test runGameTestLaunches runServerTests runLootTweakerServerTests" \
    src/main/java/com/dinoyoshi/immersiveenchanting/loot/BookSlots.java
  check "./gradlew test runGameTestLaunches runServerTests runLootTweakerServerTests" \
    src/main/java/com/dinoyoshi/immersiveenchanting/loot/GeneratedContainer.java
  check "./gradlew test runGameTestLaunches runServerTests" \
    src/main/java/com/dinoyoshi/immersiveenchanting/event/GeneratedChestHandler.java
  check "./gradlew runServerTests -PgameTestOnly=generated-chest" \
    src/gameTest/java/com/dinoyoshi/immersiveenchanting/gametest/GeneratedChestScenarios.java
  check "./gradlew runServerTests runGameTestsNoSme -PgameTestOnly=generated-chest" \
    src/gameTest/java/com/dinoyoshi/immersiveenchanting/gametest/GeneratedChestRuleScenarios.java
  check "./gradlew runServerTests runGameTestsNoSme -PgameTestOnly=generated-chest" \
    src/gameTest/java/com/dinoyoshi/immersiveenchanting/gametest/GeneratedChestDeferredScenarios.java
  check "./gradlew runServerTests runGameTestsNoSme -PgameTestOnly=generated-chest" \
    src/gameTest/java/com/dinoyoshi/immersiveenchanting/gametest/GeneratedChestStandIns.java
  check "./gradlew runServerTests -PgameTestOnly=generated-chest" \
    src/gameTest/java/com/dinoyoshi/immersiveenchanting/gametest/GeneratedChestSafetyScenarios.java
  check "./gradlew runLootTweakerServerTests" libs/test/LootTweaker-0.3.1+MC1.12.2.jar
  check "./gradlew test runGameTestLaunches runServerTests runLootTweakerServerTests" \
    src/main/java/com/dinoyoshi/immersiveenchanting/event/LootTableWrapHandler.java
  check "./gradlew test runGameTestLaunches runServerTests" \
    src/main/java/com/dinoyoshi/immersiveenchanting/networking/ClientPackets.java
  check "unknown path, run everything: some/new/path.txt
./gradlew test runGameTestLaunches runServerTests runLootTweakerServerTests" some/new/path.txt
  [ "$failures" -eq 0 ] || exit 1
  echo "all sample paths map as expected"
  exit 0
fi

if [ "${#paths[@]}" -eq 0 ]; then
  mapfile -t paths < <(git -C "$here/.." diff --name-only "$base...HEAD")
fi
if [ "${#paths[@]}" -eq 0 ]; then
  echo "no changed paths against $base, nothing to run"
  exit 0
fi
plan "${paths[@]}"
