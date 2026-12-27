| System | File |
|---|---|
| Android 7 or newer, Android TV | `arm64-v8a.apk`; `armeabi-v7a.apk` for older 32-bit phones |
| Windows 10 or newer | `.msi`, or the portable `.zip` |
| macOS | `.dmg`: `arm64` for Apple chips, `x86_64` for Intel |
| Linux | `.deb`, `.rpm`, `.AppImage` or `.tar.gz` |

The Windows and macOS files carry no paid developer certificate, so the system asks once before the first start.

The Android files are signed by MSX. Every later version carries the same signature, so it installs over this one. `SHA256SUMS` lists the hash of every file.
