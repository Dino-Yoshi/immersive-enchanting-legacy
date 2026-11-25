#!/bin/sh
# Sets up the hand playthrough in docs/playthrough.md: a dedicated server with the mod's own defaults, a
# staged world and a dev client, so nothing has to be spawned or placed by hand.
#
#   scripts/playthrough.sh start          build, start the server and stage the world (first start only)
#   scripts/playthrough.sh client         open the game as Developer (the op) and join the server
#   scripts/playthrough.sh second         open a second player, for the multiplayer step
#   scripts/playthrough.sh config KEY VAL set a server.cfg value and restart the server, e.g. config allowEnchantmentRemoval false
#   scripts/playthrough.sh override on|off  add or remove the Sharpness cost override (2 flint) and restart
#   scripts/playthrough.sh restart | stop | status
#   scripts/playthrough.sh reset          stop and delete the server, world and client folders
#   scripts/playthrough.sh verify [--quick] [--no-run]  run the unit, game and server tests headless and
#                                         report every checklist step. --quick leaves out the slow
#                                         buy-every-level scenarios and shows their steps as skipped;
#                                         --no-run reads the last results instead
#
# The world is flat and peaceful, with a staged shelf station and enchanting station next to the spawn,
# a chest with the whole kit, and 30 levels given on every join. The server listens on 127.0.0.1:25588.
set -eu

here=$(cd "$(dirname "$0")" && pwd)
repo=$(dirname "$here")
root=$repo/run/playthrough
server=$root/server
fifo=$root/server.in
console=$root/server-console.txt
override_source=$repo/src/gameTest/resources/dedicated/config/immersiveenchanting/enchantment_costs/minecraft/sharpness.json
override_target=$server/config/immersiveenchanting/enchantment_costs/minecraft/sharpness.json

running() {
  [ -s "$root/server.pid" ] && kill -0 "$(cat "$root/server.pid")" 2>/dev/null
}

# Sends one console command to the server.
send() {
  running || { echo "the server is not running" >&2; return 1; }
  timeout 5 sh -c 'printf "%s\n" "$1" > "$2"' sh "$1" "$fifo"
}

ancient() { # slot count enchantment-id
  printf '{Slot:%sb,id:"immersiveenchanting:ancient_book",Count:%sb,Damage:0s,tag:{StoredEnchantments:[{id:%ss,lvl:1s}]}}' "$1" "$2" "$3"
}

stage() {
  send "gamerule doDaylightCycle false"
  send "gamerule doMobSpawning false"
  send "time set 6000"
  send "setworldspawn 0 4 0"

  # The shelf station, steps 5 to 10: one empty shelf to fill, break and rebuild.
  send "setblock -6 4 8 immersiveenchanting:chiseled_bookshelf facing=north"

  # The enchanting station, steps 11 onwards: a table with a stocked shelf and an empty one beside it.
  send "setblock 6 4 8 minecraft:enchanting_table"
  send "setblock 8 4 8 immersiveenchanting:chiseled_bookshelf facing=west"
  send "blockdata 8 4 8 {Items:[$(ancient 0 1 16),$(ancient 1 1 34)]}"
  send "setblock 4 4 8 immersiveenchanting:chiseled_bookshelf facing=east"

  # A chest with the whole kit, to refill from.
  send "setblock 1 4 3 minecraft:chest facing=south"
  send "blockdata 1 4 3 {Items:[{Slot:0b,id:\"minecraft:diamond_sword\",Count:1b,Damage:0s},{Slot:12b,id:\"minecraft:diamond_sword\",Count:1b,Damage:0s},{Slot:13b,id:\"minecraft:diamond_sword\",Count:1b,Damage:0s},{Slot:1b,id:\"minecraft:cactus\",Count:64b,Damage:0s},{Slot:2b,id:\"minecraft:dye\",Count:64b,Damage:4s},{Slot:3b,id:\"minecraft:flint\",Count:64b,Damage:0s},{Slot:4b,id:\"minecraft:book\",Count:8b,Damage:0s},{Slot:5b,id:\"minecraft:writable_book\",Count:1b,Damage:0s},{Slot:14b,id:\"minecraft:writable_book\",Count:1b,Damage:0s},{Slot:15b,id:\"minecraft:writable_book\",Count:1b,Damage:0s},{Slot:16b,id:\"minecraft:writable_book\",Count:1b,Damage:0s},$(ancient 6 3 16),$(ancient 7 2 34),$(ancient 8 2 32),{Slot:9b,id:\"minecraft:planks\",Count:12b,Damage:0s},{Slot:10b,id:\"minecraft:wooden_slab\",Count:6b,Damage:0s},{Slot:11b,id:\"immersiveenchanting:chiseled_bookshelf\",Count:2b,Damage:0s},{Slot:17b,id:\"immersiveenchanting:music_disc_arcane_memories\",Count:1b,Damage:0s},{Slot:18b,id:\"immersiveenchanting:music_disc_biblioclasm\",Count:1b,Damage:0s},{Slot:19b,id:\"minecraft:jukebox\",Count:1b,Damage:0s}]}"
}

# What a join gives the player: the staged world and the kit the first time, 30 levels every time.
on_join() {
  # The world's chunks near the player are only loaded once a player is in them, so the stations are
  # placed on the first join, after a teleport to the spawn.
  if [ ! -e "$root/staged" ]; then
    send "tp Developer 0 4 0"
    sleep 5
    stage
    touch "$root/staged"
  fi
  send "xp -100000L Developer"
  send "xp 30L Developer"
  if [ ! -e "$root/kit-given" ]; then
    # Swords and books and quills do not stack, so each one is its own give.
    for _ in 1 2 3; do send "give Developer minecraft:diamond_sword 1"; done
    send "give Developer minecraft:cactus 64"
    send "give Developer minecraft:dye 64 4"
    send "give Developer minecraft:flint 64"
    send "give Developer minecraft:book 8"
    for _ in 1 2 3 4; do send "give Developer minecraft:writable_book 1"; done
    send "give Developer immersiveenchanting:ancient_book 3 0 {StoredEnchantments:[{id:16s,lvl:1s}]}"
    send "give Developer immersiveenchanting:ancient_book 2 0 {StoredEnchantments:[{id:34s,lvl:1s}]}"
    send "give Developer immersiveenchanting:ancient_book 2 0 {StoredEnchantments:[{id:32s,lvl:1s}]}"
    send "give Developer minecraft:planks 12"
    send "give Developer minecraft:wooden_slab 6"
    send "give Developer immersiveenchanting:chiseled_bookshelf 2"
    touch "$root/kit-given"
  fi
  send "tell Developer Shelf station at -6 4 8, enchanting station at 6 4 8, refill chest at 1 4 3."
}

# Runs in the background while the server is up, and reacts to the player joining.
watch_joins() {
  tail -n 0 -F "$console" 2>/dev/null | while read -r line; do
    case "$line" in
      *"Developer joined the game"*) on_join || true ;;
    esac
  done
}

start() {
  if running; then
    echo "the server is already running"
    return 0
  fi
  (cd "$repo" && ./gradlew -q preparePlaythrough)
  rm -f "$fifo"
  mkfifo "$fifo"
  : > "$console"
  # The holder keeps the fifo's write end open, so the server's stdin never sees end of file.
  setsid sleep 2147483647 > "$fifo" 2> /dev/null < /dev/null &
  echo $! > "$root/hold.pid"
  setsid sh "$root/server.sh" < "$fifo" >> "$console" 2>&1 &
  echo $! > "$root/server.pid"
  echo "starting the server, this takes a minute..."
  tries=0
  while ! grep -q 'Done (' "$console"; do
    tries=$((tries + 1))
    if [ "$tries" -gt 300 ] || ! running; then
      echo "the server did not start, see $console" >&2
      stop_quietly
      return 1
    fi
    sleep 1
  done
  # So Many Enchantments has no cost files here, so the server names each of its enchantments.
  sme=$(grep -c 'no cost file for somanyenchantments:' "$console" || true)
  if [ "$sme" -eq 0 ]; then
    echo "So Many Enchantments did not load, see $console" >&2
    stop_quietly
    return 1
  fi
  echo "So Many Enchantments loaded: $sme enchantments"
  setsid sh "$0" watch > /dev/null 2>&1 &
  echo $! > "$root/watch.pid"
  echo "server up on 127.0.0.1:25588. Now run: scripts/playthrough.sh client"
}

stop_quietly() {
  if running; then
    send "stop" || true
    tries=0
    while running && [ "$tries" -lt 60 ]; do
      tries=$((tries + 1))
      sleep 1
    done
    if running; then
      kill "$(cat "$root/server.pid")" 2>/dev/null || true
    fi
  fi
  for name in watch hold; do
    if [ -s "$root/$name.pid" ]; then
      kill -- "-$(cat "$root/$name.pid")" 2>/dev/null || kill "$(cat "$root/$name.pid")" 2>/dev/null || true
      rm -f "$root/$name.pid"
    fi
  done
  rm -f "$root/server.pid" "$fifo"
}

stop() {
  stop_quietly
  echo "server stopped"
}

# Puts the server in the client's server list, so it can rejoin after a restart from the menu.
write_server_list() {
  mkdir -p "$root/$1"
  [ -e "$root/$1/servers.dat" ] && return 0
  python3 -I - "$root/$1/servers.dat" <<'EOF'
import struct, sys
def string(name, value):
    n, v = name.encode(), value.encode()
    return b"\x08" + struct.pack(">H", len(n)) + n + struct.pack(">H", len(v)) + v
entry = string("name", "Playthrough") + string("ip", "127.0.0.1:25588") + b"\x00"
servers = b"\x09" + struct.pack(">H", 7) + b"servers" + b"\x0a" + struct.pack(">i", 1) + entry
open(sys.argv[1], "wb").write(b"\x0a\x00\x00" + servers + b"\x00")
EOF
}

client() { # name folder
  [ -f "$root/client.sh" ] || (cd "$repo" && ./gradlew -q preparePlaythrough)
  running || echo "note: the server is not running, start it with: scripts/playthrough.sh start" >&2
  write_server_list "$2"
  exec sh "$root/client.sh" "$1" "$2"
}

set_config() { # key value
  file=$server/config/immersiveenchanting/server.cfg
  [ -f "$file" ] || { echo "no $file yet, start the server once first" >&2; exit 1; }
  grep -q "^ *B:$1=" "$file" || { echo "no key $1 in $file" >&2; exit 1; }
  stop_quietly
  sed -i "s/^\( *B:$1=\).*/\1$2/" "$file"
  echo "set $1=$2"
  start
}

# The scenarios that buy every level of every enchantment, which the quick run leaves out.
quick_skip=enchant-all-,enchant-other-tools-,enchant-book-direct

# Runs every automated check and reports each checklist step, so only the by-hand looks are left.
verify() {
  run=yes
  skip=
  minutes="about 6 minutes"
  for arg in "$@"; do
    case "$arg" in
      --no-run) run=no ;;
      --quick) skip=$quick_skip; minutes="about 3 minutes" ;;
      *) echo "usage: $0 verify [--quick] [--no-run]" >&2; exit 1 ;;
    esac
  done
  if [ "$run" = yes ]; then
    mkdir -p "$repo/build"
    echo "running the unit, game and server tests headless, $minutes (log: build/playthrough-verify.log)..."
    "$here/run-headless.sh" -q --continue cleanTest test runGameTests runServerTests \
      ${skip:+-PgameTestSkip=$skip} > "$repo/build/playthrough-verify.log" 2>&1 || true
  fi
  python3 -I "$here/playthrough-verify.py" "$repo" "$here/playthrough-steps.tsv" ${skip:+"$skip"}
}

case "${1:-}" in
  start) start ;;
  stop) stop ;;
  restart) stop_quietly; start ;;
  client) client Developer client ;;
  second) client Second client2 ;;
  config)
    [ $# -eq 3 ] || { echo "usage: $0 config KEY VALUE" >&2; exit 1; }
    set_config "$2" "$3"
    ;;
  override)
    stop_quietly
    case "${2:-}" in
      on) mkdir -p "$(dirname "$override_target")" && cp "$override_source" "$override_target"; echo "Sharpness override added" ;;
      off) rm -f "$override_target"; echo "Sharpness override removed" ;;
      *) echo "usage: $0 override on|off" >&2; exit 1 ;;
    esac
    start
    ;;
  status)
    if running; then echo "server running (pid $(cat "$root/server.pid")) on 127.0.0.1:25588"; else echo "server stopped"; fi
    ;;
  reset)
    stop_quietly
    rm -rf "$server" "$root/client" "$root/client2" "$root/staged" "$root/kit-given"
    echo "playthrough folders deleted"
    ;;
  verify) shift; verify "$@" ;;
  watch) watch_joins ;;
  *) sed -n '2,15p' "$0" | sed 's/^# \{0,1\}//'; exit 1 ;;
esac
