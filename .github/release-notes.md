| Your device | Download |
|---|---|
| 📱 Android phone from 2017 on | **[ARX VPN for Android](https://github.com/maddixmhn/arx-vpn/releases/download/vVERSION/ARX-VPN-VERSION-arm64-v8a.apk)** |
| 📱 Older Android phone (7.0 or newer) | [ARX VPN for any phone](https://github.com/maddixmhn/arx-vpn/releases/download/vVERSION/ARX-VPN-VERSION-universal.apk) |
| 🪟 Windows | [ARX VPN for Windows](https://github.com/maddixmhn/arx-vpn/releases/download/vVERSION/ARX-VPN-VERSION-x86_64.msi) |
| 🍎 Mac, Apple chip | [ARX VPN for Mac](https://github.com/maddixmhn/arx-vpn/releases/download/vVERSION/ARX-VPN-VERSION-macos-arm64.dmg) |
| 🍎 Mac, Intel | [ARX VPN for Intel Mac](https://github.com/maddixmhn/arx-vpn/releases/download/vVERSION/ARX-VPN-VERSION-macos-x86_64.dmg) |
| 🐧 Linux | [ARX VPN for Linux](https://github.com/maddixmhn/arx-vpn/releases/download/vVERSION/ARX-VPN-VERSION-x86_64.AppImage) |

Install over the version you have. Your servers stay.

### What's new

- Steadier: a server gets a full minute before the app gives it up, and servers that are bringing data are never cut off.
- Automatic leaves out servers that failed their test.
- No servers yet? Tap the power button and the app offers free ones.
- A failed test no longer deletes a server.
- Lists that mix links and plain addresses keep all their servers.
- Smaller Android files.
- Tor, Psiphon and WARP are out of the menus until they work well.

### iPhone and iPad

`ARX-VPN-VERSION-iphone-unsigned.ipa` is for developers. Apple opens it only after you sign it with your own paid developer account, because a VPN needs Apple's permission.

### Check your file

`SHA256SUMS` holds the checksum of every file. `gh attestation verify FILE -R maddixmhn/arx-vpn` shows that it came from this repository. Android files carry the owner's signature.
