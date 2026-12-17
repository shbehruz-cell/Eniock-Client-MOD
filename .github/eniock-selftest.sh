#!/usr/bin/env bash
# Starts the game under Xvfb; Eniock's SelfTest opens the ClickGUI and takes screenshots,
# which are printed as base64 into the log.
set -u
M=/tmp/entest
rm -rf $M; mkdir -p $M shots
export DISPLAY=:99
Xvfb :99 -screen 0 1600x900x24 &
sleep 2
# serves real X11 input requests from the in-game self test
( while true; do
    if [ -f $M/req ]; then c=$(cat $M/req); for p in $(pgrep -f "net.fabricmc.devlaunchinjector|KnotClient|fabric.dli"); do D=$(tr "\\0" "\\n" < /proc/$p/environ 2>/dev/null | grep "^DISPLAY=" | cut -d= -f2); [ -n "$D" ] && export DISPLAY=$D; done; export XAUTHORITY=$(for p in $(pgrep -f "fabric.dli|KnotClient"); do tr "\\0" "\\n" < /proc/$p/environ 2>/dev/null | grep "^XAUTHORITY=" | cut -d= -f2; done | head -1); echo "display=$DISPLAY" >> $M/xdo.log; echo "XDO $c" >> $M/xdo.log; W=$(xdotool search --onlyvisible --name "Minecraft" 2>/dev/null | head -1); xdotool getwindowgeometry $W >> $M/xdo.log 2>&1; set -- $c; if [ "$1" = wclick ]; then xdotool mousemove --window $W $2 $3 >> $M/xdo.log 2>&1; sleep 0.3; xdotool click 1 >> $M/xdo.log 2>&1; else xdotool $c >> $M/xdo.log 2>&1; fi; rm -f $M/req; fi
    sleep 0.2
  done ) &
XLOOP=$!
timeout 900 ./gradlew runClient -Pselftest=$M --stacktrace > client.log 2>&1; echo "exit $?" >> client.log; kill $XLOOP 2>/dev/null
echo "===== SELFTEST RESULTS"; grep -E "SELFTEST (PASS|FAIL)" client.log | cut -c1-200; cat $M/xdo.log 2>/dev/null
echo "===== CLIENT LOG (filtered)"
grep -iE "eniock|mixin|SELFTEST|crash|at dev\.|Caused by|Exception|Error|Injection|inject|target|EMIXFAIL" client.log | grep -viE "flite|openal|realms|401|narrator|ALSA" | cut -c1-400 | head -400
tail -5 client.log | cut -c1-300
ls $M
for f in run/screenshots/*.png; do n=$(basename "$f" .png); convert "$f" -quality 88 "shots/$n.jpg"; echo "===== IMG shots/$n.jpg"; base64 -w0 "shots/$n.jpg"; echo; done
test -f /tmp/entest/done || { echo "SELFTEST NOT DONE"; exit 1; }
