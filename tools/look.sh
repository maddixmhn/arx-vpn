#!/bin/bash
# Starts the desktop app on a virtual screen, connects it to a REALITY server made by our own setup script, checks that traffic passes, takes pictures.
# Our own window buttons take the first 44 points of the window (B); only the top of a page moves, sheets hang at the bottom.
# The pictures need a quiet, empty app: public sources stay unreachable here
grep -q 'raw.githubusercontent.com' /etc/hosts || echo '127.0.0.1 raw.githubusercontent.com' | sudo tee -a /etc/hosts >/dev/null
mkdir -p look; export DISPLAY=:9 LIBGL_ALWAYS_SOFTWARE=1 ARX_SOFTWARE_RENDERING=1 XDG_CURRENT_DESKTOP=GNOME
Xvfb :9 -screen 0 1280x940x24 >/dev/null 2>&1 & sleep 2; openbox >/dev/null 2>&1 & sleep 1
mkdir -p /tmp/fake; printf '#!/bin/sh\n[ "$1" = get ] && echo "'"'none'"'"; exit 0\n' > /tmp/fake/gsettings; chmod +x /tmp/fake/gsettings; export PATH=/tmp/fake:$PATH
bin=$(find desktop/build/compose/binaries/main/app -path '*/bin/*' -type f -perm -u+x | head -1)
sudo ARX_ADDRESS=127.0.0.1 bash -s < shared/src/commonMain/composeResources/files/setup/server.sh > /tmp/own.txt 2>&1; grep -E 'STEP|FAIL' /tmp/own.txt; LINK=$(sed -n 's/^ARX-VPN-LINK //p' /tmp/own.txt)
[ -n "$LINK" ] && [ "$LINK" = "$(sudo ARX_ADDRESS=127.0.0.1 bash -s < shared/src/commonMain/composeResources/files/setup/server.sh | sed -n 's/^ARX-VPN-LINK //p')" ] && echo "setup twice: same link"; systemctl is-active arx-vpn-server
PW=$(openssl rand -hex 8); sudo useradd -m -s /bin/bash msxtest; echo "msxtest:$PW" | sudo chpasswd; echo 'msxtest ALL=(ALL) ALL' | sudo tee /etc/sudoers.d/msxtest >/dev/null; echo 'PasswordAuthentication yes' | sudo tee /etc/ssh/sshd_config.d/00-msx.conf >/dev/null; sudo mkdir -p /run/sshd; sudo systemctl restart ssh
RP=$(sed -n 's/.*@127.0.0.1:\([0-9]*\)?.*/\1/p' <<<"$LINK")
"$bin" > look/app.log 2>&1 & sleep 14
W=$(xdotool search --onlyvisible --name '^ARX VPN$' | head -1); [ -n "$W" ] || { import -window root look/none.png; tail -40 look/app.log; exit 1; }
import -window "$W" look/00-opens.png; xdotool windowsize "$W" 420 860; sleep 2; xdotool windowmove "$W" 20 40; sleep 1; eval "$(xdotool getwindowgeometry --shell "$W")"; echo "window $WIDTH x $HEIGHT"
shot(){ import -window "$W" "look/$1.png"; }; B=44; c(){ local y=$2; [ "$y" -lt 200 ] && y=$((y+B)); xdotool mousemove $((X+$1)) $((Y+y)) click 1; sleep "${3:-1.8}"; }; wheel(){ xdotool mousemove $((X+210)) $((Y+400)); for _ in $(seq "$1"); do xdotool click "${2:-5}"; done; sleep 1.2; }
D=$((HEIGHT-50)); shot 01-start; c $((WIDTH-42)) 18; shot 02-home
c 160 $D; shot 03-servers; c 385 36; sleep 1; shot 04-add; c 200 223; sleep 1; shot 05a-form
# the owner's path: address, user, port and password of a machine, typed into the app
c 208 551 .5; xdotool type --delay 40 127.0.0.1; c 132 630 .5; xdotool key ctrl+a; xdotool type --delay 40 msxtest; c 208 706 .5; xdotool type --delay 40 "$PW"; sleep 1; shot 05b-filled
c 208 795 1; shot 05c-building; sleep 14; shot 05d-built; N=$(sudo journalctl -u ssh --no-pager -n 60 | grep -c 'Accepted password for msxtest'); echo "logins from the app over SSH: $N"
if [ "$N" = 0 ]; then echo "logins from the app failed, pasting the link instead"; c 200 60; c 160 $D; printf %s "$LINK" | xclip -selection clipboard -i >/dev/null 2>&1; c 208 690; sleep 1; shot 05e-pasted; fi
c 68 $D; shot 06-ready; c $((WIDTH/2)) $((HEIGHT*545/1000)); shot 07-tap; sleep 6
for p in 10808; do for i in 1 2 3; do curl -s -m 20 -o /dev/null -w "through the app: %{http_code} %{speed_download} B/s\n" -x socks5h://127.0.0.1:$p "https://speed.cloudflare.com/__down?bytes=90000000" & done; done; sleep 0.4; sudo ss -Htn state established "( sport = :$RP )" | wc -l | sed "s/^/connections on the REALITY port: /"; sleep 1.6; shot 08-connected; sleep 1; shot 09-connected; sleep 12; wheel 6; shot 10-below; wheel 20 4
c 346 $D; shot 11-settings; wheel 40; shot 12-settings-end; wheel 60 4; c 254 $D; shot 13-vault; c 346 $D; wheel 60 4; c 200 189; sleep 2; shot 14-about; wheel 6; shot 15-about-pictures
# landscape: the window as it opens on a computer, every tab beside Home
xdotool windowsize "$W" 1180 780; sleep 3; eval "$(xdotool getwindowgeometry --shell "$W")"; echo "wide window $WIDTH x $HEIGHT"; shot 90-wide; i=0; for y in 88 140 192 244; do i=$((i+1)); xdotool mousemove $((X+100)) $((Y+y)) click 1; sleep 2; shot "9$i-wide"; done
pkill -P $$; pkill xclip; exit 0
