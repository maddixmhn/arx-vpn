#!/bin/bash
# Sets up a private VLESS + REALITY server on the owner's own machine. Keys are made here and never leave except in
# the link printed at the end. Running it again changes nothing and prints the same link. Remove with: ARX_REMOVE=1
set -u; umask 077
main() {
D=/opt/arx-vpn; U=/etc/systemd/system/arx-vpn-server.service; ADDR=${ARX_ADDRESS:-}
say() { echo "ARX-VPN-STEP $1"; }; die() { echo "ARX-VPN-FAIL $1"; exit 1; }
[ "$(id -u)" = 0 ] || die root
[ -d /run/systemd/system ] || die system
if [ "${ARX_REMOVE:-}" = 1 ]; then systemctl disable --now arx-vpn-server >/dev/null 2>&1; rm -f "$U"; rm -rf "$D"; systemctl daemon-reload; say removed; exit 0; fi
[ -n "$ADDR" ] || die address
case "$(uname -m)" in x86_64) A=64;; aarch64|arm64) A=arm64-v8a;; *) die system;; esac
say check
need=; for c in curl unzip openssl ss; do command -v $c >/dev/null 2>&1 || need="$need $c"; done
if [ -n "$need" ]; then
  if command -v apt-get >/dev/null; then export DEBIAN_FRONTEND=noninteractive; apt-get update -qq >/dev/null 2>&1; apt-get install -y -qq curl unzip openssl iproute2 ca-certificates >/dev/null 2>&1
  elif command -v dnf >/dev/null; then dnf install -y -q curl unzip openssl iproute ca-certificates >/dev/null 2>&1
  else die system; fi
  for c in curl unzip openssl ss; do command -v $c >/dev/null 2>&1 || die system; done
fi
mkdir -p "$D"; chmod 755 "$D"
if [ ! -s "$D/config.json" ] || [ ! -s "$D/public" ] || [ ! -x "$D/core" ]; then
  P=; for p in 443 8443 2053 2087; do [ -z "$(ss -Hltn "sport = :$p")" ] && { P=$p; break; }; done; [ -n "$P" ] || die port
  say download
  T=$(mktemp -d); B=https://github.com/XTLS/Xray-core/releases/latest/download/Xray-linux-$A.zip
  curl -fsSL --retry 3 --max-time 240 -o "$T/c.zip" "$B" && curl -fsSL --retry 3 --max-time 60 -o "$T/c.dgst" "$B.dgst" || die download
  want=$(sed -n 's/^SHA2-256= *//p; s/^SHA256= *//p' "$T/c.dgst" | head -1 | tr 'A-F' 'a-f'); have=$(sha256sum "$T/c.zip" | cut -d' ' -f1)
  [ -n "$want" ] && [ "$want" = "$have" ] || die download
  unzip -q -o "$T/c.zip" xray -d "$T" && install -m 755 "$T/xray" "$D/core" || die download; rm -rf "$T"
  say keys
  # REALITY borrows the greeting of a real site; it must speak TLS 1.3 and HTTP/2 when seen from this server.
  S=; for s in dl.google.com www.nvidia.com www.samsung.com www.amd.com www.asus.com www.microsoft.com; do
    r=$(echo | timeout 8 openssl s_client -connect "$s:443" -servername "$s" -tls1_3 -alpn h2 2>/dev/null)
    grep -q 'TLSv1.3' <<<"$r" && grep -q 'ALPN protocol: h2' <<<"$r" && { S=$s; break; }
  done; [ -n "$S" ] || die site
  ID=$("$D/core" uuid); K=$("$D/core" x25519); PRV=$(awk 'tolower($0) ~ /^private ?key:/ {print $NF}' <<<"$K"); PUB=$(awk 'tolower($0) ~ /^(public ?key|password)/ {print $NF; exit}' <<<"$K"); SID=$(openssl rand -hex 8)
  [ -n "$ID" ] && [ ${#PRV} -ge 40 ] && [ ${#PUB} -ge 40 ] || die keys
  id arx-vpn-server >/dev/null 2>&1 || useradd --system --no-create-home --shell /usr/sbin/nologin arx-vpn-server || die system
  cat > "$D/config.json" <<J
{"log":{"access":"none","loglevel":"warning"},
 "inbounds":[{"port":$P,"protocol":"vless","settings":{"clients":[{"id":"$ID","flow":"xtls-rprx-vision"}],"decryption":"none"},
  "streamSettings":{"network":"tcp","security":"reality","realitySettings":{"target":"$S:443","serverNames":["$S"],"privateKey":"$PRV","shortIds":["$SID"]}}}],
 "outbounds":[{"protocol":"freedom"},{"protocol":"blackhole","tag":"block"}],
 "routing":{"rules":[{"type":"field","ip":["127.0.0.0/8","10.0.0.0/8","172.16.0.0/12","192.168.0.0/16","169.254.0.0/16","::1/128","fc00::/7","fe80::/10"],"outboundTag":"block"}]}}
J
  chown root:arx-vpn-server "$D/config.json"; chmod 640 "$D/config.json"
  echo "$ID $P $S $PUB $SID" > "$D/public"
fi
read -r ID P S PUB SID < "$D/public"
say start
cat > "$U" <<J
[Unit]
Description=ARX VPN private server
After=network-online.target
Wants=network-online.target
[Service]
User=arx-vpn-server
AmbientCapabilities=CAP_NET_BIND_SERVICE
CapabilityBoundingSet=CAP_NET_BIND_SERVICE
NoNewPrivileges=yes
ProtectSystem=strict
ProtectHome=yes
PrivateTmp=yes
ExecStart=$D/core run -c $D/config.json
Restart=always
RestartSec=3
LimitNOFILE=65535
[Install]
WantedBy=multi-user.target
J
chmod 644 "$U"; systemctl daemon-reload; systemctl enable arx-vpn-server >/dev/null 2>&1; systemctl restart arx-vpn-server || die start
if command -v ufw >/dev/null && ufw status 2>/dev/null | grep -q '^Status: active'; then ufw allow "$P/tcp" >/dev/null; fi
if command -v firewall-cmd >/dev/null && firewall-cmd --state >/dev/null 2>&1; then firewall-cmd -q --permanent --add-port="$P/tcp"; firewall-cmd -q --reload; fi
ok=; for _ in 1 2 3 4 5 6 7 8; do sleep 1; [ -n "$(ss -Hltn "sport = :$P")" ] && systemctl is-active -q arx-vpn-server && { ok=1; break; }; done; [ -n "$ok" ] || die start
case "$ADDR" in *:*) H="[$ADDR]";; *) H=$ADDR;; esac
echo "ARX-VPN-LINK vless://$ID@$H:$P?encryption=none&flow=xtls-rprx-vision&security=reality&sni=$S&fp=chrome&pbk=$PUB&sid=$SID&type=tcp#My%20server"
}
# The script arrives on standard input: nothing it starts may read from there.
main </dev/null
