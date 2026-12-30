<p align="center"><img src="desktop/icons/arx-vpn.png" width="112" alt=""></p>

# ARX VPN

**One app instead of five.** Every way through that you might need is already inside, so when one closes you switch instead of searching for another app.

[فارسی](README.fa.md)

## Download

| 📱 Android | 🐧 Linux | 🪟 Windows | 🍎 Mac |
|---|---|---|---|
| **[Download](https://github.com/maddixmhn/arx-vpn/releases/download/v1.2.1/ARX-VPN-1.2.1-arm64-v8a.apk)** | [Download](https://github.com/maddixmhn/arx-vpn/releases/download/v1.2.1/ARX-VPN-1.2.1-x86_64.AppImage) | [Download](https://github.com/maddixmhn/arx-vpn/releases/download/v1.2.1/ARX-VPN-1.2.1-x86_64.msi) | [Apple chip](https://github.com/maddixmhn/arx-vpn/releases/download/v1.2.1/ARX-VPN-1.2.1-macos-arm64.dmg) · [Intel](https://github.com/maddixmhn/arx-vpn/releases/download/v1.2.1/ARX-VPN-1.2.1-macos-x86_64.dmg) |

Other formats and older phones: [all files](https://github.com/maddixmhn/arx-vpn/releases/latest).

![ARX VPN connected](images/app.png)

## Build your own server

Choose **Add server → Build my own server** and enter the address, user and password of any small Linux machine (Ubuntu, Debian, Fedora). ARX VPN logs in over SSH, installs a private VLESS + REALITY server and adds it to your list. The keys are made on that machine, the password is used once and never saved, and running it again gives the same link. The script is [server.sh](shared/src/commonMain/composeResources/files/setup/server.sh); run it with `ARX_REMOVE=1` to remove everything.

## Servers from the first start

You can use the app before you have a server. **Sources** holds public server lists; the tested ones are switched on, are read again every six hours, tested, sorted, and dead servers disappear. Your own subscription links go in the same place.

Public servers belong to strangers. They can see which sites you visit, not what you do on a site with https. For anything private, build your own server. Plain SOCKS5 and HTTP proxies are marked "low trust", start switched off, and Auto never picks them unless you allow it.

## What it carries

| Kind | Protocols |
|---|---|
| Proxies | VLESS (Reality, Vision, XHTTP), VMess, Trojan, Shadowsocks, Hysteria2, TUIC, Naive, AnyTLS, ShadowTLS |
| Tunnels | WireGuard, AmneziaWG, OpenVPN, OpenConnect, IKEv2, SSH |
| Free, no server needed | WARP, Psiphon, Tor with bridges |
| Last resort | DNS tunnels |

- **Auto** measures your servers and moves to the fastest one when the current one fails.
- **Chains** send one tunnel through another.
- **Per-app routing**, sites and countries that bypass the tunnel, sharing on your local network.
- Reads links, subscriptions, QR codes, `.ovpn` and JSON files.

Android has every protocol. Computers have the proxies, WireGuard, AmneziaWG, SSH, Tor, Psiphon and DNS tunnels.

## What it does not promise

No app is invisible. Regular Android (full/play) and desktop builds contain no Firebase Analytics SDK. They send no statistics and contact only the servers, sources and checks you use, plus this page on GitHub for the list of sources and new versions; they do not announce their name to them. The network can still see that you are connected to some address. Which protocol gets through depends on your operator and your server.

A separately configured **Analytics QA** Android build is available for internal synthetic-input testing only. It uses a different package, has Firebase Analytics disabled until the tester explicitly opts in, and must not be used for real VPN configurations. It is not a public distribution, is not built by normal releases, and is not anonymous. See [Analytics QA](docs/ANALYTICS-QA.md) for its limitations and verification gates.

## Build

```sh
./tools/get-cores.sh linux && ./gradlew :desktop:run             # also: windows, macos-arm64, macos-x86_64
./tools/get-cores.sh android && ./gradlew :app:assembleRelease
```

Java 21. The [release workflow](.github/workflows/release.yml) builds every system.

| Folder | Contents |
|---|---|
| `shared/` | Interface, settings, configs |
| `android/` | Phone and TV app, VPN service |
| `desktop/` | Windows, macOS and Linux app |
| `tools/` | Engine download, checked against checksums |

[AGPL-3.0](LICENSE) · [Notices](NOTICE) · [Security](SECURITY.md)
