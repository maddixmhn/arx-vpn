<img src="brand/icons/arx-vpn.png" width="84" alt="">

# ARX VPN

[فارسی](README.fa.md)

Connect through a server you control or import a subscription. No app account is required.

## Downloads

Check [Releases](../../releases) for published files. Only install a signed build.

| System | File |
| --- | --- |
| Android | Full APK for your processor, or the universal ARM APK |
| Windows | MSI or ZIP |
| Linux | DEB or AppImage |
| macOS | DMG for Apple silicon or Intel |

## Your server

Choose **Add server → Build my own server**. Use a Linux machine you administer. The app connects over SSH, installs a system service and imports the connection. Review the [setup script](shared/src/commonMain/composeResources/files/setup/server.sh) first.

## Sources

Paste a subscription URL in **Sources**. Enable only lists you trust. The default refresh interval is six hours. A successful test means the server responded at that moment.

The public catalog needs a signed feed. Plain proxies are low trust. The operator can see unencrypted traffic. A VPN cannot guarantee anonymity, uninterrupted access or a trustworthy server.

[License](LICENSE) · [Credits](NOTICE) · [Security](SECURITY.md)
