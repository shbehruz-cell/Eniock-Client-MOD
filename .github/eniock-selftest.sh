#!/usr/bin/env bash
# Starts the game under Xvfb; Eniock's SelfTest opens the ClickGUI and takes screenshots,
# which are printed as base64 into the log.
set -u
M=/tmp/entest
rm -rf $M; mkdir -p $M shots
export DISPLAY=:99
Xvfb :99 -screen 0 1600x900x24 &
sleep 2
timeout 600 ./gradlew runClient -Pselftest=$M --stacktrace > client.log 2>&1; echo "exit $?" >> client.log
echo "===== CLIENT LOG (filtered)"
grep -iE "eniock|mixin|SELFTEST|crash|at dev\.|Caused by|Exception|Error|Injection|inject|target|EMIXFAIL" client.log | grep -viE "flite|openal|realms|401|narrator|ALSA" | cut -c1-400 | head -400
tail -5 client.log | cut -c1-300
ls $M
for f in run/screenshots/*.png; do n=$(basename "$f" .png); convert "$f" -quality 88 "shots/$n.jpg"; echo "===== IMG shots/$n.jpg"; base64 -w0 "shots/$n.jpg"; echo; done
test -f /tmp/entest/done || { echo "SELFTEST NOT DONE"; exit 1; }
