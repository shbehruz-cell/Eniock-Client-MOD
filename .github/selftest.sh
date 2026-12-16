#!/usr/bin/env bash
# Starts the game under Xvfb; the mod's SelfTest opens menus and takes screenshots.
# Screenshots are printed as base64 into the log.
set -u
M=/tmp/smtest
rm -rf $M; mkdir -p $M shots
export DISPLAY=:99
Xvfb :99 -screen 0 1280x720x24 &
sleep 2
timeout 600 ./gradlew runClient -Pselftest=$M --stacktrace > client.log 2>&1; echo "exit $?" >> client.log
echo "===== CLIENT LOG (filtered)"
grep -iE "smooth|mixin|SELFTEST|crash|at dev\.|Caused by|Exception" client.log | grep -viE "flite|openal|realms|401|narrator|ALSA" | cut -c1-300 | head -80
tail -5 client.log | cut -c1-300
for f in run/screenshots/*.png; do n=$(basename "$f" .png); convert "$f" -resize 800x -quality 80 "shots/$n.jpg"; echo "===== IMG shots/$n.jpg"; base64 -w0 "shots/$n.jpg"; echo; done
