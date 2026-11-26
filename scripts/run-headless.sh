#!/bin/sh
# Runs a Gradle command with the game on a private headless sway instead of the desktop, so the
# window is always displayed at the size it asks for and never takes focus, input or a workspace.
# It still renders on the GPU. Needs sway and Xwayland.
# Usage: scripts/run-headless.sh runGameTests      (a Gradle command)
#        scripts/run-headless.sh -- <command...>   (any other command, for example scripts/playthrough.sh client)
# IE_HEADLESS_STRACE=1 runs sway under strace, which some machines need for sway to survive startup.
set -eu
here=$(cd "$(dirname "$0")" && pwd)
runtime=${XDG_RUNTIME_DIR:-/run/user/$(id -u)}/immersiveenchanting-headless-$$
rm -rf "$runtime"
mkdir -p "$runtime"
chmod 700 "$runtime"

sway_bin=sway
if [ "${IE_HEADLESS_STRACE:-}" = 1 ]; then
  sway_bin="strace -f -o $runtime/strace.txt sway"
fi

# setsid puts sway, strace and Xwayland in a new process group, so the whole group can be killed.
setsid env -i PATH="$PATH" HOME="$HOME" XDG_RUNTIME_DIR="$runtime" WLR_BACKENDS=headless \
  WLR_LIBINPUT_NO_DEVICES=1 WLR_RENDERER=gles2 \
  $sway_bin --unsupported-gpu -c "$here/headless-sway.conf" >"$runtime/sway.log" 2>&1 &
sway_pid=$!
cleanup() {
  kill -TERM -- "-$sway_pid" 2>/dev/null || true
  sleep 1
  kill -KILL -- "-$sway_pid" 2>/dev/null || true
  rm -rf "$runtime"
}
trap cleanup EXIT INT TERM

tries=0
while [ ! -s "$runtime/display" ]; do
  tries=$((tries + 1))
  if [ "$tries" -gt 40 ] || ! kill -0 "$sway_pid" 2>/dev/null; then
    echo "headless sway did not start; see $runtime/sway.log" >&2
    exit 1
  fi
  sleep 0.5
done

cd "$here/.."
if [ "${1:-}" = "--" ]; then
  shift
else
  set -- ./gradlew "$@"
fi
env -u HYPRLAND_INSTANCE_SIGNATURE -u WAYLAND_DISPLAY -u XDG_SESSION_TYPE \
  DISPLAY="$(cat "$runtime/display")" "$@" </dev/null
