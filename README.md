<p align="center"><img src="desktop/icons/msx.png" width="112" alt=""></p>

# MSX

**One app instead of five.** Every way through that you might need is already inside, so when one closes you switch instead of searching for another app.

[فارسی](README.fa.md)

## Download

| 📱 Android | 🐧 Linux | 🪟 Windows | 🍎 Mac |
|---|---|---|---|
| **[Download](https://github.com/maddixmhn/msx/releases/download/v1.1.0/MSX-1.1.0-arm64-v8a.apk)** | [Download](https://github.com/maddixmhn/msx/releases/download/v1.1.0/MSX-1.1.0-x86_64.AppImage) | [Download](https://github.com/maddixmhn/msx/releases/download/v1.1.0/MSX-1.1.0-x86_64.msi) | [Apple chip](https://github.com/maddixmhn/msx/releases/download/v1.1.0/MSX-1.1.0-macos-arm64.dmg) · [Intel](https://github.com/maddixmhn/msx/releases/download/v1.1.0/MSX-1.1.0-macos-x86_64.dmg) |

Other formats and older phones: [all files](https://github.com/maddixmhn/msx/releases/latest).

![MSX connected](images/app.png)

## Build your own server

Choose **Add server → Build my own server** and enter the address, user and password of any small Linux machine (Ubuntu, Debian, Fedora). MSX logs in over SSH, installs a private VLESS + REALITY server and adds it to your list. The keys are made on that machine, the password is used once and never saved, and running it again gives the same link. The script is [server.sh](shared/src/commonMain/composeResources/files/setup/server.sh); run it with `MSX_REMOVE=1` to remove everything.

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

No app is invisible. MSX sends no statistics, contacts only the servers, subscriptions and checks you use, and does not announce its name to them. The network can still see that you are connected to some address. Which protocol gets through depends on your operator and your server.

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
