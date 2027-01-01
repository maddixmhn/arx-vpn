#!/bin/bash
# Opens each edition on the running virtual phone, in English and Persian. Fails when the app crashes or is not on the screen.
mkdir -p phone; bad=0; P=app.arx.vpn
# taps the first thing on the screen with this text
press(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; local b; b=$(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep -m1 -E "(text|content-desc)=\"$1\"" | grep -oE 'bounds="[^"]*"' | grep -oE '[0-9]+' | tr '\n' ' '); set -- $b; [ $# -ge 4 ] || return 1; adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); }
# the address the outside world sees, asked by the phone itself
address(){ adb shell "(printf 'GET / HTTP/1.0\\r\\nHost: api.ipify.org\\r\\n\\r\\n'; sleep 4) | toybox nc -w 8 api.ipify.org 80 2>/dev/null" | tr -d '\r' | tail -1 | grep -oE '^[0-9a-f.:]{7,}$'; }
# waits until the outside world sees the tunnel's address again, twice in a row
back(){ local t0=$SECONDS n=0 now; while [ $((SECONDS-t0)) -lt 150 ]; do now=$(address); if [ -n "$now" ] && [ "$now" != "$before" ]; then n=$((n+1)); [ $n = 2 ] && { took=$((SECONDS-t0)); return 0; }; else n=0; fi; sleep 3; done; return 1; }
adb shell settings put global hide_error_dialogs 1; sleep 30; press Wait   # a slow virtual phone may complain about its own launcher
# is the tunnel there right now? No waiting for a repair: whoever leaves the app must not notice anything
now_on(){ local i now; for i in 1 2 3; do now=$(address); [ -n "$now" ] && { [ "$now" != "$before" ]; return; }; sleep 2; done; return 1; }
stays(){ if now_on; then echo "$e: stays on: $1"; else echo "::error::$e: the VPN went off: $1 (process $(adb shell pidof $P))"; bad=1; adb exec-out screencap -p > "phone/$e-off-${2}.png"; adb shell dumpsys activity exit-info $P 2>/dev/null | head -20 | sed "s/^/  /"; back && echo "$e: came back ${took}s later"; fi; }
for e in ${EDITION:-full play}; do
  outside=
  adb uninstall $P >/dev/null 2>&1; adb install -r -g "test-$e-.apk" || { bad=1; continue; }
  adb logcat -c
  adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 14
  adb exec-out screencap -p > phone/$e-1-start.png
  size=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); W=${size%x*}; H=${size#*x}
  press Skip || adb shell input tap $((W*88/100)) $((H*6/100)); sleep 5
  adb exec-out screencap -p > phone/$e-2-home.png
  adb shell input swipe $((W/2)) $((H*70/100)) $((W/2)) $((H*30/100)) 300; sleep 2
  adb exec-out screencap -p > phone/$e-3-after-swipe.png
  # a fresh app is empty: no source and no server that nobody asked for
  if [ "${CLEAN:-1}" = 1 ]; then
  sleep 20; press Servers; sleep 4
  adb exec-out screencap -p > phone/$e-3-empty.png
  press "Free public sources" || { echo "::error::$e: a fresh app is not empty, or it shows no way to the sources"; bad=1; }; sleep 6
  adb exec-out screencap -p > phone/$e-3-sources.png
  adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | grep -q "Iran 1" || { echo "::error::$e: the free sources are missing"; bad=1; }
  adb shell dumpsys input_method | grep -q "mInputShown=true" && { echo "::error::$e: the keyboard opens by itself over the sources"; bad=1; adb shell input keyevent BACK; sleep 2; }
  adb shell input keyevent BACK; sleep 2
  # what a new user does: Connect on an empty app, yes to the free lists, and the world must see another address
  outside=$(address); adb shell appops set $P ACTIVATE_VPN allow; press Home; sleep 2; press Connect; sleep 3
  adb exec-out screencap -p > phone/$e-3-offer.png
  press "Add and connect" || press "ADD AND CONNECT" || { echo "::error::$e: Connect on an empty app offers no servers"; bad=1; }
  sleep 15; press AGREE || press Agree
  one=0; t0=$SECONDS; while [ $((SECONDS-t0)) -lt 150 ]; do now=$(address); [ -n "$outside" ] && [ -n "$now" ] && [ "$now" != "$outside" ] && { one=1; break; }; sleep 4; done
  adb exec-out screencap -p > phone/$e-3-one-tap.png; echo "$e: one tap from empty to connected=$one after $((SECONDS-t0+15)) s"
  [ "$one" = 1 ] || { echo "::error::$e: one tap did not connect"; bad=1; }
  sleep 3; press Later || press LATER; sleep 2             # the question about background work covers the whole screen
  # off means off: the phone is back on its own address, and the next part starts without the VPN
  if [ "$one" = 1 ]; then press Disconnect || press Connected; off=0; for i in 1 2 3 4 5 6; do sleep 3; [ "$(address)" = "$outside" ] && { off=1; break; }; done
  if [ "$one" = 1 ]; then press Connected; off=0; for i in 1 2 3 4 5 6; do sleep 3; [ "$(address)" = "$outside" ] && { off=1; break; }; done
    adb exec-out screencap -p > phone/$e-3-off.png; echo "$e: turned off=$off"; [ "$off" = 1 ] || { echo "::error::$e: turning the VPN off did not bring the normal internet back"; bad=1; }; fi
  fi
  sleep 90                                                  # the source arrives and is tested
  press Servers || { echo "::error::$e: no way to the servers"; bad=1; }; sleep 4
  adb exec-out screencap -p > phone/$e-4-servers.png
  if [ "${CLEAN:-1}" = 1 ]; then
  press "Lowest ping" || { echo "::error::$e: no button for the lowest ping"; bad=1; }; sleep 60; adb exec-out screencap -p > phone/$e-4-sorted.png   # nothing was tested yet, so the button has to start the test
  adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | grep -qE '[0-9] ms|=" ms"' || { echo "::error::$e: the button for the lowest ping did not test the servers"; bad=1; }
  press "Hide not working.*" || { echo "::error::$e: no button to hide servers that do not work"; bad=1; }; sleep 2; adb exec-out screencap -p > phone/$e-4-all.png; press "Hide not working.*"; sleep 1
  press "Second hop" || { echo "::error::$e: no second hop"; bad=1; }; sleep 3; adb exec-out screencap -p > phone/$e-4-hops.png; adb shell input keyevent BACK; sleep 2
  fi
  before=${outside:-$(address)}; [ -n "$before" ] || { echo "::error::$e: the phone has no internet, so the connection proves nothing"; bad=1; }
  adb shell appops set $P ACTIVATE_VPN allow; press Home; sleep 2; press Connect; sleep 4; press AGREE || press Agree; sleep 3
  # connected means one thing: the world sees another address than before
  on=0; for i in $(seq 1 12); do now=$(address); [ -n "$before" ] && [ -n "$now" ] && [ "$now" != "$before" ] && { on=1; break; }; sleep 5; done
  adb exec-out screencap -p > phone/$e-5-connected.png
  echo "$e: address changed=$on"
  [ "$on" = 1 ] || { echo "::error::$e did not connect"; bad=1; }
  if [ "$on" = 1 ]; then
    sleep 5; adb exec-out screencap -p > phone/$e-keep.png; press Later; sleep 1; press LATER; sleep 1   # the question about background work, once
    # what everybody does all day: leave the app, close it, put the phone away
    adb shell input keyevent HOME; sleep 75; stays "75 seconds after leaving the app" leave
    adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 4
    adb shell input keyevent APP_SWITCH; sleep 3; adb exec-out screencap -p > phone/$e-recents.png
    adb shell input swipe $((W/2)) $((H*55/100)) $((W/2)) $((H*3/100)) 180; sleep 3; adb exec-out screencap -p > phone/$e-swiped.png
    adb shell dumpsys activity recents | grep -q "A=[0-9]*:$P\|cmp=$P/" && echo "$e: note: the window is still in the list of open apps"
    sleep 45; stays "after swiping the app away" swipe
    adb shell input keyevent SLEEP; sleep 5; adb shell dumpsys battery unplug; adb shell dumpsys deviceidle force-idle >/dev/null; adb shell am set-standby-bucket $P rare; sleep 100
    stays "100 seconds asleep, on battery, in deep rest" sleep
    adb shell dumpsys deviceidle unforce >/dev/null; adb shell dumpsys battery reset; adb shell input keyevent WAKEUP; adb shell wm dismiss-keyguard; sleep 3
    adb shell "svc wifi disable; svc data disable"; sleep 25; adb shell "svc wifi enable; svc data enable"
    if back; then echo "$e: came back after the network was gone, ${took}s"; else echo "::error::$e did not come back after the network was gone"; bad=1; fi
    adb exec-out screencap -p > phone/$e-6-after-cut.png
    adb shell input keyevent HOME; sleep 20   # an app that was just on the screen has more rights; this must work without them
    adb shell dumpsys activity services $P > phone/$e-service-before.txt
    old=$(adb shell pidof $P); adb shell su 0 kill -9 $old; sleep 2
    adb shell dumpsys activity services $P > phone/$e-service-after.txt   # does Android plan to start it again?
    if back; then echo "$e: came back after the app was killed, ${took}s (process $old, now $(adb shell pidof $P))"; else echo "::error::$e did not come back after the app was killed"; bad=1
      echo "$e: the notification says: $(adb shell dumpsys notification --noredact | grep -A25 "pkg=$P" | grep -m3 -E 'android.(title|text)=' | tr '\n' ' ')"
      adb shell "(printf 'GET /generate_204 HTTP/1.0\\r\\nHost: www.gstatic.com\\r\\n\\r\\n'; sleep 5) | toybox nc -w 8 www.gstatic.com 80" | head -1 | sed "s/^/$e: another address answers: /"; fi
    adb exec-out screencap -p > phone/$e-7-after-kill.png
    adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 8   # the kill closed the window; it has to open again
  fi
  adb logcat -d > phone/$e.log
  adb logcat -b events -d > phone/$e-events.log
  adb shell dumpsys activity activities | grep -m1 -E 'mResumedActivity|topResumedActivity' | tee phone/$e-top.txt
  adb shell pidof $P >/dev/null || { echo "::error::$e is not running any more"; bad=1; }
  grep -q "$P" phone/$e-top.txt || { echo "::error::$e is not on the screen"; bad=1; }
  if grep -A25 -E 'FATAL EXCEPTION|Fatal signal' phone/$e.log | grep -q "$P\|app.msx"; then echo "::error::$e crashed"; grep -A25 -E 'FATAL EXCEPTION|Fatal signal' phone/$e.log | head -40; bad=1; fi
done
exit $bad
