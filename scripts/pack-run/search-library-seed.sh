#!/bin/sh
# Finds a test seed whose nearest village holds a VillageLargeLibrary, for the pack run's village
# area. The real pack runs headless in a copy under run/pack/instance, and the helper mod makes one
# fresh OTG world per try, each with a seed from the try's index.
#
# How a try decides: the helper asks the server for the nearest village with
# getNearestStructurePos(world, "Village", pos, false), the call /locate village makes. It generates
# the square of chunks around that village from the server tick, then reads the village's structure
# start. The village holds a library when one of its Recurrent Complex pieces has a structure ID
# that names VillageLargeLibrary. No coordinate or seed is printed or logged.
#
# Outputs, in run/pack/:
#   library-seed.txt     the first seed that holds a library, one line, mode 600. The pack run
#                        reads it by path. Never printed.
#   library-search.tsv   the tries and seconds of the search that found it. No seed.
#   library-search-pieces.tsv  the Recurrent Complex piece IDs each try's village held. No seed.
# An existing library-seed.txt is reused. Pass --again to search again. A search that reaches its
# try cap prints a message and writes no seed.
#
#   scripts/pack-run/search-library-seed.sh [--again] [candidate.jar]
#   PACKRUN_SEED_START=<n>                   the index of the first try (default 0)
#   PACKRUN_SEED_BATCH=<n>                   tries to a game process (default 8; each world leaves memory)
#   PACKRUN_SEED_TRIES=<n>                   the cap on tries (default 40, from 1 to 1000)
#   PACKRUN_TIMEOUT=<seconds>                the game's limit (default 3600; exit 124 when hit)
#   PACKRUN_OTG_SECONDS=<seconds>            each world's cap (default 480)
#   PACKRUN_GAME_LOCK=<file>                 the game lock (default ${TMPDIR:-/tmp}/ie-worldgen-game.lock)
#   PACKRUN_INSTANCE=<minecraft dir>         use another instance's minecraft folder
#   PACKRUN_PRISM=<dir>                      Prism's data folder
#   PACKRUN_JAVA=<java>                      the Java 8 that runs the pack
#   PACKRUN_STRACE=0                         start sway without strace (default 1)
set -eu

here=$(cd "$(dirname "$0")" && pwd)
repo=$(cd "$here/../.." && pwd)
prism=${PACKRUN_PRISM:-$HOME/.var/app/org.prismlauncher.PrismLauncher/data/PrismLauncher}
instance=${PACKRUN_INSTANCE:-$prism/instances/RLCraft Dregora v1.2.0-beta-3.1/minecraft}
java=${PACKRUN_JAVA:-$prism/java/jre-legacy/bin/java}
timeout_seconds=${PACKRUN_TIMEOUT:-3600}
otg_seconds=${PACKRUN_OTG_SECONDS:-480}
lock=${PACKRUN_GAME_LOCK:-${TMPDIR:-/tmp}/ie-worldgen-game.lock}
run=$repo/run/pack
work=$run/instance
seed=$run/library-seed.txt
result=$run/library-search.tsv

fail() {
  echo "$@" >&2
  exit 1
}

again=0
candidate=
for arg in "$@"; do
  case $arg in
    --again) again=1 ;;
    *) candidate=$arg ;;
  esac
done

tries=$(python3 "$here/library_seed.py" tries "${PACKRUN_SEED_TRIES:-40}") ||
  fail "PACKRUN_SEED_TRIES must be a whole number from 1 to 1000"

if ! python3 "$here/library_seed.py" needs-search "$seed" "$again"; then
  echo "reusing the seed in $seed; pass --again to search again"
  exit 0
fi

# One game at a time: the lock is held until this script exits.
mkdir -p "$(dirname "$lock")"
exec 9>"$lock"
flock 9

# The game must not be open: the copy and the game would compete for memory and the GPU.
if ps -eo comm,args | awk '$1=="java" && / (net.minecraft.launchwrapper.Launch|org.prismlauncher.EntryPoint)( |$)/ { found=1 } END { exit !found }'; then
  fail "Minecraft is running; close it first"
fi
[ -d "$instance/mods" ] || fail "no instance at $instance"

if [ -n "$candidate" ]; then
  [ -f "$candidate" ] || fail "no candidate jar at $candidate"
  candidate=$(cd "$(dirname "$candidate")" && pwd)/$(basename "$candidate")
else
  echo "== building this repo"
  (cd "$repo" && ./gradlew --quiet --console=plain build)
  candidate=$(find "$repo/build/libs" -maxdepth 1 -name 'immersiveenchanting-*.jar' \
    ! -name '*-dev.jar' ! -name '*-sources.jar' | sort | tail -n 1)
  [ -n "$candidate" ] || fail "no production jar in $repo/build/libs"
fi

echo "== building the helper mod"
(cd "$repo" && ./gradlew -p "$here/helper" --quiet --console=plain build)
helper=$here/helper/build/libs/packrun-1.0.0.jar

# The game rewrites some of the instance's files, and a village depends on them. Every batch starts
# from a fresh copy, as the pack run does, so a seed found here gives the same village there.
copy_instance() {
  mkdir -p "$work"
  rsync -a --delete \
    --exclude /saves/ --exclude /logs/ --exclude /crash-reports/ --exclude /screenshots/ \
    --exclude /packrun/ --exclude '/mods/immersiveenchanting-*.jar' --exclude '/mods/packrun-*.jar' \
    "$instance/" "$work/"
}

echo "== copying the instance to run/pack/instance"
copy_instance

echo "== checking the pack's mods under test"
(cd "$work/mods" && sha1sum -c "$here/expected-jars.sha1") ||
  fail "a mod under test differs from expected-jars.sha1; the search did not start"

echo "== preparing the search"
# Nothing from an earlier search can pass this one, and the seed file is only written on success.
rm -rf "$work"/saves/PackRunSearch-* "$work/logs" "$work/crash-reports" "$work/packrun" "$result"
rm -f "$work"/mods/immersiveenchanting-*.jar "$work"/mods/packrun-*.jar
cp "$candidate" "$work/mods/"
cp "$helper" "$work/mods/"
first=1

natives=$run/natives
if [ ! -d "$natives" ]; then
  mkdir -p "$natives"
  for jar in \
    org/lwjgl/lwjgl/lwjgl-platform/2.9.4-nightly-20150209/lwjgl-platform-2.9.4-nightly-20150209-natives-linux.jar \
    net/java/jinput/jinput-platform/2.0.5/jinput-platform-2.0.5-natives-linux.jar; do
    (cd "$natives" && unzip -qo "$prism/libraries/$jar" '*.so')
  done
fi
classpath=$(grep -v '^#' "$here/classpath.txt" | sed "s|^|$prism/libraries/|" | paste -sd: -)

batch=${PACKRUN_SEED_BATCH:-8}
echo "== searching up to $tries seeds, $batch to a game process (output in run/pack/game.log)"
start=${PACKRUN_SEED_START:-0}
began=$(date +%s)
pieces=$run/library-search-pieces.tsv
rm -f "$pieces"
while [ "$start" -lt "$tries" ]; do
  if [ "$first" = 0 ]; then
    copy_instance
    cp "$candidate" "$helper" "$work/mods/"
  fi
  first=0
  rm -rf "$work"/saves/PackRunSearch-* "$work/packrun" "$work/logs" "$work/crash-reports"
  status=0
  # run-headless.sh runs its command from the repo folder, so the game changes into the copy first.
  # shellcheck disable=SC2016 # the inner shell expands $1 and the rest
  IE_HEADLESS_STRACE=${PACKRUN_STRACE:-1} "$repo/scripts/run-headless.sh" -- \
    sh -c 'cd "$1" && shift && exec "$@"' sh "$work" \
    timeout "$timeout_seconds" env -u HYPRLAND_INSTANCE_SIGNATURE -u WAYLAND_DISPLAY -u XDG_SESSION_TYPE \
    "$java" -Xms6400m -Xmx7168m -Dpackrun.otgSeconds="$otg_seconds" \
    -Dpackrun.search=true -Dpackrun.search.tries="$tries" \
    -Dpackrun.search.start="$start" -Dpackrun.search.batch="$batch" \
    -Dpackrun.search.seedFile="$seed" -Dpackrun.search.result="$result" \
    -Djava.library.path="$natives" \
    -Dfml.ignoreInvalidMinecraftCertificates=true -Dfml.ignorePatchDiscrepancies=true \
    -cp "$classpath" net.minecraft.launchwrapper.Launch \
    --username PackRun --uuid 00000000000000000000000000000000 --accessToken 0 --userType legacy \
    --version 1.12.2 --versionType Forge --gameDir "$work" \
    --assetsDir "$prism/assets" --assetIndex 1.12 --width 854 --height 480 \
    --tweakClass net.minecraftforge.fml.common.launcher.FMLTweaker \
    >"$run/game.log" 2>&1 </dev/null || status=$?
  echo "game exited with $status after $(($(date +%s) - began)) s"
  record=$work/packrun/record.tsv
  awk -F'\t' '$1=="search" && $2=="pieces"' "$record" >>"$pieces" 2>/dev/null || true
  [ -s "$seed" ] && break
  next=$(awk -F'\t' '$1=="search" && $2=="batch" {print $3}' "$record" 2>/dev/null | tail -n 1)
  [ -n "$next" ] || break
  start=$next
done
rm -rf "$work"/saves/PackRunSearch-*

if [ -s "$result" ] && [ -s "$seed" ]; then
  sed -i "s/^seconds\t.*/seconds\t$(($(date +%s) - began))/" "$result"
  echo "found a seed in $(awk -F'\t' '$1=="tries" {print $2}' "$result") tries, in $(awk -F'\t' '$1=="seconds" {print $2}' "$result") s; see $result"
  exit 0
fi
if [ -f "$work/packrun/record.tsv" ] && grep -q -E '^search[[:space:]]capped' "$work/packrun/record.tsv"; then
  fail "no village with a VillageLargeLibrary in $tries tries; no seed written"
fi
fail "the search did not find a seed and did not reach its cap; see $run/game.log"
