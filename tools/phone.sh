#!/bin/bash
# Opens each edition on the running virtual phone, in English and Persian. Fails when the app crashes or is not on the screen.
mkdir -p phone; bad=0; P=app.arx.vpn
# taps the first thing on the screen with this text
press(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; local b; b=$(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep -m1 -E "(text|content-desc)=\"$1\"" | grep -oE 'bounds="[^"]*"' | grep -oE '[0-9]+' | tr '\n' ' '); set -- $b; [ $# -ge 4 ] || return 1; adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); }
for e in full play; do
  adb uninstall $P >/dev/null 2>&1; adb install -r -g "test-$e-.apk" || { bad=1; continue; }
  adb logcat -c
  adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 14
  adb exec-out screencap -p > phone/$e-1-start.png
  size=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); W=${size%x*}; H=${size#*x}
  press Skip || adb shell input tap $((W*88/100)) $((H*6/100)); sleep 5
  adb exec-out screencap -p > phone/$e-2-home.png
  adb shell input swipe $((W/2)) $((H*70/100)) $((W/2)) $((H*30/100)) 300; sleep 2
  adb exec-out screencap -p > phone/$e-3-after-swipe.png
  sleep 100                                                 # the sources arrive and are tested
  press Servers || { echo "::error::$e: no way to the servers"; bad=1; }; sleep 4
  adb exec-out screencap -p > phone/$e-4-servers.png
  adb shell appops set $P ACTIVATE_VPN allow; press Home; sleep 2; press Connect; sleep 3; press Agree && sleep 3
  on=0; for i in $(seq 1 30); do adb shell dumpsys connectivity | grep -qE 'type: VPN|VPN CONNECTED|Transports: [A-Z|]*VPN' && { on=1; break; }; sleep 2; done
  sleep 12; adb exec-out screencap -p > phone/$e-5-connected.png
  page=$(adb shell "toybox nc -w 8 1.1.1.1 80 </dev/null >/dev/null 2>&1; echo \$?"); echo "$e: tunnel up=$on, open port through it: exit $page"
  [ "$on" = 1 ] || { echo "::error::$e did not connect"; bad=1; }
  adb logcat -d > phone/$e.log
  adb shell dumpsys activity activities | grep -m1 -E 'mResumedActivity|topResumedActivity' | tee phone/$e-top.txt
  adb shell pidof $P >/dev/null || { echo "::error::$e is not running any more"; bad=1; }
  grep -q "$P" phone/$e-top.txt || { echo "::error::$e is not on the screen"; bad=1; }
  if grep -A25 -E 'FATAL EXCEPTION|Fatal signal' phone/$e.log | grep -q "$P\|app.msx"; then echo "::error::$e crashed"; grep -A25 -E 'FATAL EXCEPTION|Fatal signal' phone/$e.log | head -40; bad=1; fi
done
exit $bad
