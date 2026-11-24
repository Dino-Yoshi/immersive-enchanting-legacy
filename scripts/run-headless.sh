#!/bin/sh
# Runs a Gradle command with the game on a private headless sway instead of the desktop, so the
# window is always displayed at the size it asks for and never takes focus, input or a workspace.
# It still renders on the GPU. Needs sway and Xwayland.
# Usage: scripts/run-headless.sh runGameTests      (a Gradle command)
#        scripts/run-headless.sh -- <command...>   (any other command, for example scripts/playthrough.sh client)
set -eu
here=$(cd "$(dirname "$0")" && pwd)
runtime=${XDG_RUNTIME_DIR:-/run/user/$(id -u)}/immersiveenchanting-headless
rm -rf "$runtime"
mkdir -p "$runtime"
chmod 700 "$runtime"

env -i PATH="$PATH" HOME="$HOME" XDG_RUNTIME_DIR="$runtime" WLR_BACKENDS=headless \
  WLR_LIBINPUT_NO_DEVICES=1 WLR_RENDERER=gles2 \
  sway --unsupported-gpu -c "$here/headless-sway.conf" >"$runtime/sway.log" 2>&1 &
sway_pid=$!
trap 'kill "$sway_pid" 2>/dev/null || true; wait "$sway_pid" 2>/dev/null || true; rm -rf "$runtime"' EXIT INT TERM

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
  DISPLAY="$(cat "$runtime/display")" "$@"
