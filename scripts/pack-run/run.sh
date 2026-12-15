#!/bin/sh
# Starts the real Dregora beta 3.1 pack headless with a candidate jar of this mod, has the pack-run
# helper roll the dungeon chest, fishing and zombie loot tables and kill champions under each loot
# source and book mode, and checks that the pack kept its original loot, its added loot and its
# books. The instance itself is only read: the game runs in a copy under run/pack/instance.
#
#   scripts/pack-run/run.sh                    build this repo and run its production jar
#   scripts/pack-run/run.sh <candidate.jar>    run that jar (a relative path is from your folder)
#   PACKRUN_INSTANCE=<minecraft dir>           use another instance's minecraft folder
#   PACKRUN_SEED_SAVE=<save dir>               the save whose seed the OTG world uses
#                                              (default: the instance's saves/DregoraRL)
#   PACKRUN_PRISM=<dir>                        Prism's data folder
#   PACKRUN_JAVA=<java>                        the Java 8 that runs the pack
#   PACKRUN_TIMEOUT=<seconds>                  game's limit (default 1800; exit 124 when hit)
#   PACKRUN_OTG_SECONDS=<seconds>              each OTG world's cap (default 480)
#   PACKRUN_STRACE=0                            start sway without strace (default 1)
#   PACKRUN_SPEED=1                             one fresh generation timing with the book option
#                                               on, result in run/pack/speed-1.tsv
#   PACKRUN_SPEED=OFF                           the same timing with the option off, result in
#                                               run/pack/speed-OFF.tsv
#
# The first run copies the whole instance (about 3 GB); later runs copy only what changed. Prints the
# elapsed seconds for the copy and for the game. Its exit code is the verifier's: 0 when the pack passed.
set -eu

here=$(cd "$(dirname "$0")" && pwd)
repo=$(cd "$here/../.." && pwd)
prism=${PACKRUN_PRISM:-$HOME/.var/app/org.prismlauncher.PrismLauncher/data/PrismLauncher}
instance=${PACKRUN_INSTANCE:-$prism/instances/RLCraft Dregora v1.2.0-beta-3.1/minecraft}
seed_save=${PACKRUN_SEED_SAVE:-$instance/saves/DregoraRL}
java=${PACKRUN_JAVA:-$prism/java/jre-legacy/bin/java}
timeout_seconds=${PACKRUN_TIMEOUT:-1800}
speed=${PACKRUN_SPEED:-0}
if [ "$speed" != 0 ]; then
  otg_seconds=${PACKRUN_OTG_SECONDS:-1800}
else
  otg_seconds=${PACKRUN_OTG_SECONDS:-480}
fi
run=$repo/run/pack
work=$run/instance

fail() {
  echo "$@" >&2
  exit 1
}

case $speed in
  0 | 1 | OFF) ;;
  *) fail "PACKRUN_SPEED must be 0, 1 or OFF" ;;
esac

candidate=
if [ -n "${1:-}" ]; then
  [ -f "$1" ] || fail "no candidate jar at $1"
  candidate=$(cd "$(dirname "$1")" && pwd)/$(basename "$1")
fi

# The game must not be open: the copy and the game would compete for memory and the GPU.
if ps -eo comm,args | awk '$1=="java" && / (net.minecraft.launchwrapper.Launch|org.prismlauncher.EntryPoint)( |$)/ { found=1 } END { exit !found }'; then
  fail "Minecraft is running; close it first"
fi
[ -d "$instance/mods" ] || fail "no instance at $instance"
[ -f "$seed_save/level.dat" ] || fail "no save at $seed_save (set PACKRUN_SEED_SAVE)"

if [ -z "$candidate" ]; then
  echo "== building this repo"
  (cd "$repo" && ./gradlew --quiet --console=plain build)
  candidate=$(find "$repo/build/libs" -maxdepth 1 -name 'immersiveenchanting-*.jar' \
    ! -name '*-dev.jar' ! -name '*-sources.jar' | sort | tail -n 1)
  [ -n "$candidate" ] || fail "no production jar in $repo/build/libs"
fi

echo "== building the helper mod"
(cd "$repo" && ./gradlew -p "$here/helper" --quiet --console=plain build)
helper=$here/helper/build/libs/packrun-1.0.0.jar

echo "== copying the instance to run/pack/instance"
copy_start=$(date +%s)
mkdir -p "$work"
rsync -a --delete \
  --exclude /saves/ --exclude /logs/ --exclude /crash-reports/ --exclude /screenshots/ \
  --exclude /packrun/ --exclude '/mods/immersiveenchanting-*.jar' --exclude '/mods/packrun-*.jar' \
  "$instance/" "$work/"
echo "copy took $(($(date +%s) - copy_start)) s"

echo "== checking the pack's mods under test"
(cd "$work/mods" && sha1sum -c "$here/expected-jars.sha1") ||
  fail "a mod under test differs from expected-jars.sha1; the pack run did not start"

echo "== preparing the run"
# The seed is read here, not printed: the game reads it from the file by path.
mkdir -p "$run"
python3 "$here/read_seed.py" "$seed_save/level.dat" "$run/seed.txt" ||
  fail "could not read the seed from $seed_save/level.dat"
# Nothing from an earlier run can pass this one: the record, the logs and the crash reports go first.
if [ "$speed" != 0 ]; then
  rm -rf "$work/saves/PackRun-REPLACE" "$work/logs" "$work/crash-reports" \
    "$work/packrun" "$run/record.tsv" "$run/latest.log" "$run/game.log" \
    "$run/speed-$speed.tsv"
else
  rm -rf "$work/saves/packrun" "$work/saves/DregoraRL" \
    "$work/saves/PackRun-REPLACE" "$work/saves/PackRun-REMOVE" "$work/saves/PackRun-OFF" \
    "$work/logs" "$work/crash-reports" "$work/packrun" "$run/record.tsv" \
    "$run/latest.log" "$run/game.log"
fi
rm -f "$work"/mods/immersiveenchanting-*.jar "$work"/mods/packrun-*.jar
cp "$candidate" "$work/mods/"
cp "$helper" "$work/mods/"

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

echo "== starting the game (output in run/pack/game.log)"
if [ "$speed" != 0 ]; then
  echo "== one fresh OTG world: generation timing only (PACKRUN_SPEED=$speed)"
else
  echo "== one game process: REPLACE, REMOVE and option-off fresh OTG worlds"
fi
start=$(date +%s)
status=0
# run-headless.sh runs its command from the repo folder, so the game changes into the copy first.
# shellcheck disable=SC2016 # the inner shell expands $1 and the rest
IE_HEADLESS_STRACE=${PACKRUN_STRACE:-1} "$repo/scripts/run-headless.sh" -- \
  sh -c 'cd "$1" && shift && exec "$@"' sh "$work" \
  timeout "$timeout_seconds" env -u HYPRLAND_INSTANCE_SIGNATURE -u WAYLAND_DISPLAY -u XDG_SESSION_TYPE \
  PACKRUN_SPEED="$speed" "$java" -Xms6400m -Xmx7168m -Dpackrun.otgSeconds="$otg_seconds" \
  -Dpackrun.seedFile="$run/seed.txt" \
  -Djava.library.path="$natives" \
  -Dfml.ignoreInvalidMinecraftCertificates=true -Dfml.ignorePatchDiscrepancies=true \
  -cp "$classpath" net.minecraft.launchwrapper.Launch \
  --username PackRun --uuid 00000000000000000000000000000000 --accessToken 0 --userType legacy \
  --version 1.12.2 --versionType Forge --gameDir "$work" \
  --assetsDir "$prism/assets" --assetIndex 1.12 --width 854 --height 480 \
  --tweakClass net.minecraftforge.fml.common.launcher.FMLTweaker \
  >"$run/game.log" 2>&1 </dev/null || status=$?
echo "game exited with $status after $(($(date +%s) - start)) s"

echo "== verifying"
for kept in packrun/record.tsv logs/latest.log; do
  [ -f "$work/$kept" ] && cp "$work/$kept" "$run/$(basename "$kept")"
done
set +e
if [ "$speed" != 0 ]; then
  speed_record=$run/speed-$speed.tsv
  [ -f "$work/packrun/record.tsv" ] && cp "$work/packrun/record.tsv" "$speed_record"
  python3 "$here/verify.py" --speed "$speed_record" "$status"
  exit $?
fi
python3 "$here/verify.py" "$run/latest.log" "$run/record.tsv" "$status" "$work/crash-reports" \
  "$work/scripts"
exit $?
