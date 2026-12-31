# ARX VPN on iPhone and iPad

## Port inventory

The 30 Kotlin files in shared/src/jvmMain have 2,596 lines including comments and blank lines (wc -l). The existing UI also depends on Android and desktop services outside this directory.

| Work | Lines | iOS decision |
|---|---:|---|
| Http, HttpConnections, CappedBody | 175 | URLSession with a size limit |
| SignedFeed, Digest, SecureToken, ZsxCrypto | 220 | CryptoKit verifies the same signed bytes. No SSH or custom crypto UI. |
| GeoCodeReader, GeoOrigins | 155 | No geographic files needed |
| Profile persistence | 0 | Platform storage lives elsewhere. Use the local Keychain. |
| Zlib, Yaml, QR | 62 | Plain and base64 subscriptions only |
| Other network tools, scans, SSH, logging and platform helpers | 1984 | Excluded from the phone interface |

The Apple build selects a small shared source set with its own Compose entry point. It avoids linking the entire JVM-dependent application or supplying dummy implementations. Normal Gradle invocations keep the existing project graph.

## Without an Apple account

Run the **iOS** workflow on an Apple silicon macOS runner. The simulator job has no engine dependency. It builds the Compose framework, runs the Swift import checks and the shared simulator tests, then uses XCTest to tap through Home, Servers, Sources and Settings in English and Persian. Download **ios-screens** and inspect all 16 pictures. Check that the entire Home fits on the SE, Persian reads right to left and the large phone has the same controls. The simulator cannot prove a tunnel. The device job verifies the engine archive and builds an unsigned archive separately. On a successful run, **ios-simulator-arm64-preview** contains the tested ARM64 simulator app ZIP and **ios-device-unsigned-preview** contains the unsigned device Xcode archive ZIP, with build identity manifests and SHA-256 digests. Neither is installable on a physical iPhone or iPad as it stands. The same job also makes **ios-unsigned-ipa**: an unsigned IPA of that archive, for people who sign it themselves with Sideloadly, AltStore, TrollStore or their own developer account. Apple allows the packet tunnel extension only with a paid developer account (or TrollStore), so with a free Apple ID the app installs but cannot connect.

From the repository root on an Apple silicon Mac with Xcode, an iOS runtime, Java 17 and XcodeGen, run:

```sh
bash ios/test.sh
bash ios/build.sh simulator
./gradlew -PappleOnly :shared:iosSimulatorArm64Test
bash ios/screens.sh
```

For a device build, put Engine.zip and Engine.zip.sha256 from the same **apple-engine** artifact in ios/ and run `bash ios/build.sh device`. Open ios/Arx.xcodeproj. Use the archive command in ios.yml for an unsigned build. The simulator and device scripts regenerate the same project for different architectures.

The engine job resolves the [official Xray revision](https://github.com/XTLS/Xray-core/commit/cb0b20ee851d7fd68a903756b0c6ae3cd6486349) through Go's checksum database, compares its authenticated version and checksum with the final dependency graph, verifies the module cache and saves go.sum. The zip checksum checks transport within the run. An independently reviewed, committed module checksum is still needed for offline pin verification. The build extracts the existing public feed verification material. It never needs a feed signing credential.

## Draft a GitHub engineering preview

After the iOS changes and preview workflow are reviewed and merged, manually run **iOS** from `main`. Record that successful run ID and its exact 40-character commit SHA. Then, if you want to prepare a GitHub Releases preview, manually run **iOS engineering preview draft** from `main` with those two values. The publisher accepts only a successful manually dispatched iOS run from this repository's `main`, verifies both ZIPs and their build manifests against that run and attempt, and creates a draft prerelease using a dedicated `ios-preview-` tag. It never publishes or replaces a release, touches a regular `v*` release, signs an app, or uploads to TestFlight. Review the draft before choosing whether to publish.

The simulator ZIP is for Xcode on an Apple silicon Mac and omits the packet tunnel. The unsigned device `.xcarchive.zip` is a developer build output. The unsigned IPA must be signed before it installs. Do not describe any of them as an iPhone download that works as is. The existing **iOS TestFlight** workflow remains separate and needs an authorized Apple organization account, app and extension identifiers, signing permissions, provisioning and the real-device checks described below.

## What to try

Paste a VLESS, VMess, Trojan or Shadowsocks link in Sources. Import an HTTPS list as plain lines or base64, or load the signed catalog and choose a provider. The catalog excludes low-trust entries. Imports are snapshots. Repeat the import to pick up new servers. Exact duplicates are skipped. The first 500 lines are considered and the saved list is limited to 500 profiles. There is no removal screen or timed refresh yet. Choose a server before connecting. Changes to the kill switch apply at the next connection.

The design uses pattern 1, “One living scene, few words”. The central ring shows the available action. Home has no scroll container. Profiles stay in the device Keychain. Preferences store only selection, language and the kill switch. The extension receives one configuration through the shared Keychain. It requests IPv4 and IPv6 default routes and uses Cloudflare DNS.

## When the organization has an account

1. Copy ios/Signing.xcconfig.example to ios/Signing.xcconfig. Enter the organization team ID once in ARX_TEAM. Choose a unique ARX_BUNDLE. Keep the filled file out of Git.
2. Register that bundle and the same identifier ending in .Tunnel. Enable Network Extensions with Packet Tunnel, App Groups and Keychain Sharing for both. Register the group and access group shown in Base.xcconfig after expanding the two values. Check both provisioning profiles.
3. Test a signed build on a real iPhone and iPad. Verify each protocol, Reality, Vision and XHTTP separately, DNS and IPv6 routing, reconnects, stop, and loss of the link with includeAllNetworks on and off. Check for traffic outside the tunnel. Inspect the provider in Instruments during sustained transfers and repeated starts. The 28 MiB Go heap target is soft. It cannot establish a process footprint below 50 MB. Block release until measured.
4. Resolve the license and privacy items in store/ios. Create the app record in App Store Connect. Allow automatic signing and distribution for the CI team. Set IOS_SIGNING_XCCONFIG to the filled file in repository secrets. Add ASC_ISSUER_ID, ASC_KEY_ID and ASC_PRIVATE_KEY from the organization's App Store Connect API credentials. Never put those values in the project.
5. After checking the simulator artifacts and device results, run **iOS TestFlight** manually from a reviewed revision. It signs the app and provider and uploads to TestFlight. It does not submit for review.

## Review before merging

Check the Apple-only Gradle graph, simulator accessibility labels, provider descriptor selection and lifetime, memory footprint, signing groups and the privacy declarations. Confirm that unsupported links never fall back to a direct connection.
