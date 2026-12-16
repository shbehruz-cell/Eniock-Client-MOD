#!/usr/bin/env bash
# Starts the game under Xvfb, waits for SelfTest markers and prints small screenshots (base64) into the log.
set -u
M=/tmp/smtest
rm -rf $M; mkdir -p $M shots
export DISPLAY=:99
Xvfb :99 -screen 0 1280x720x24 &
sleep 2
(timeout 600 ./gradlew runClient -Pselftest=$M --stacktrace > client.log 2>&1; echo "exit $?" >> client.log) &
SS=run/screenshots
shot() {
  before=$(ls $SS 2>/dev/null | wc -l)
  W=$(xdotool search --name "Minecraft" | head -1)
  xdotool windowactivate --sync $W 2>/dev/null; xdotool windowfocus $W 2>/dev/null
  xdotool key --window $W F2
  for i in $(seq 1 40); do [ "$(ls $SS 2>/dev/null | wc -l)" -gt "$before" ] && break; sleep 0.05; done
  f=$(ls -t $SS/*.png 2>/dev/null | head -1)
  [ -n "$f" ] && convert "$f" -resize 640x -quality 75 "shots/$1.jpg"
  echo "SHOT $1 ($f)"
}
wait_for() { for i in $(seq 1 2400); do [ -f "$M/$1" ] && return 0; [ -f "$M/failed" ] && return 1; grep -q "^exit " client.log 2>/dev/null && return 1; sleep 0.25; done; return 1; }
wait_for_any() { for i in $(seq 1 1200); do [ -f "$M/first" ] || [ -f "$M/title" ] && return 0; sleep 0.25; done; }
wait_for_any; [ -f "$M/first" ] && shot first
if wait_for title; then shot title
  wait_for settings && { sleep 0.25; shot settings_mid; sleep 1.5; shot settings_end; }
  wait_for zoom && { sleep 0.2; shot zoom_mid; sleep 1.5; shot zoom_end; }
  wait_for done
fi
sleep 5
echo "===== CLIENT LOG (filtered)"
grep -iE "smooth|mixin|error|exception|SELFTEST|crash|at dev\.|Caused by" client.log | grep -v "^\s*$" | head -150
tail -30 client.log
for f in shots/*.jpg; do echo "===== IMG $f"; base64 -w0 "$f"; echo; done
