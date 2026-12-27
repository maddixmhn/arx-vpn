<div align="center">

<img src="./.github/arx-mark-dark.svg#gh-light-mode-only" width="88" alt="ARX">
<img src="./.github/arx-mark-light.svg#gh-dark-mode-only" width="88" alt="ARX">

# ARX VPN

**Get through. Stay hidden.**

One app for hard networks: every major protocol, on every platform.

</div>

---

[فارسی](README.fa.md)

![ARX VPN: servers, connected, settings](docs/images/app.png)

One client for Android, Windows, Linux and macOS. When one route is blocked, the next is already inside.

| Engine | Carries |
|---|---|
| Xray | VLESS with Reality, Vision and XHTTP, VMess, Trojan, Shadowsocks, Hysteria2, WireGuard, AmneziaWG |
| sing-box | TUIC, Naive, AnyTLS, ShadowTLS, OpenVPN files |
| WARP | Cloudflare WARP over MASQUE, registered inside the app |
| Psiphon, Tor | No server of your own needed. Tor with obfs4, Snowflake and Conjure |
| DNS tunnels | DNSTT, VayDNS, MasterDNS |
| OpenConnect, IKEv2, SSH | For servers you already run |

Android has all of them. Computers have Xray, sing-box, the DNS tunnels and SSH. Engines can run through each other, and auto-select moves the connection to the fastest server.

It reads share links, subscriptions, Hiddify and Clash links, Xray and sing-box files, `.ovpn`, Amnezia links and QR codes.

![First start, home, connection details](docs/images/start.png)

## Tested so far

On 27 December 2026: the Android app builds for all four processor types. The Linux app was started, given a link, connected, and carried real traffic. Not tested yet: a phone, Windows, macOS, and a line inside Iran.

## Build

```sh
python3 brand/apply.py           # on a clean checkout: the base becomes ARX VPN
.devcontainer/build.sh           # Android, on any Linux machine with Java 21
```

| Folder | What it is |
|---|---|
| `app/` | The base, kept close to its source so that updates merge cleanly: ZedSecure (AGPL-3.0), release in `app.version` |
| `brand/` | Name, mark, colours, links, version. The build stops if the old name is still visible |
| `lists/` | Collects public servers and tests them |
| `radar/` | Finds projects and changes worth a look |
| `reference/nova-client/` | Nova Client (MIT), for ideas and parts |

## Licence

AGPL-3.0, like its base, [ZedSecure](https://github.com/CluvexStudio/ZedSecure). The complete source is `app/` and `brand/`. Credits: [app/NOTICE](app/NOTICE).
