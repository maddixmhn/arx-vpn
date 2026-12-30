# Android Firebase Analytics: isolated internal QA only

Regular full/play release, debug, desktop and iOS builds do not contain the Firebase SDK, read a Firebase config, or collect analytics. The experimental `analyticsQa` build type is created only by an explicit Gradle flag. Its separate application ID is `app.arx.vpn.analyticsqa`; it does not replace `app.arx.vpn`, share its private files or consent, or use the owner's release signing key. The existing release pipeline does not enable this build type. Do not publish QA APKs, add them to normal GitHub Releases, or submit them to Play.

## Build a test app

1. Register a **separate Android app** for `app.arx.vpn.analyticsqa` in a test Firebase project/stream (not the production `app.arx.vpn` app). Enable Analytics only for that QA stream. No service-account key is needed. Disable advertising/personalization/signals, ads links, remarketing and enhanced measurement where applicable; review the property's data-retention and access settings before opting in.
2. Download the matching `google-services.json` into a private location **outside the repository**. Store it in the user's secure configuration store, not public source or logs. The QA build extracts only the selected client resources and rejects any other package. The config is not a service-account secret, and compiled client resource values are recoverable from an APK; don't distribute the QA APK.
3. Have Java 21, the project's Android SDK and engines installed as described in README. Build locally or in an explicitly authorized, secret-injected private QA job; normal release CI intentionally does not run this command. Bash example:

```sh
export ARX_FIREBASE_QA_CONFIG=/private/path/to/qa-google-services.json
./tools/get-cores.sh android
./gradlew -ParxAnalyticsQa=true :app:assembleFullAnalyticsQa
```

PowerShell: set `$env:ARX_FIREBASE_QA_CONFIG` to the private absolute path. Do not paste config contents into a terminal command. QA uses test signing and an isolated app package; use a spare emulator/test device with synthetic inputs only. The Android install/config deep-link and external share filters are removed in QA, not in ordinary releases. Do not connect real VPN servers, import real configuration/credentials, use private browsing or rely on QA to protect real traffic. No change to the VPN engine is required or made.

## Consent and limitations

Before any test, open Settings → Terms & Privacy Policy → Optional Firebase Analytics test. The control is off by default. Only a deliberate opt-in initializes Firebase and permits analytics storage; ad storage, ad user data, ad personalization, advertising ID collection and automatic screen tracking are denied. The integration makes no manual telemetry or custom user-identity events and never reads VPN configs or logs. Google still collects automatic events, device/app metadata and an app-instance identifier once enabled. Google may derive approximate geography from connection IP (Google states it does not log or store the IP). This is **not anonymous** or a guarantee that no third-party SDK metadata is sent. See [Google Analytics data collection](https://support.google.com/analytics/answer/11593727) and [Safeguarding your data](https://support.google.com/analytics/answer/6004245).

Turning consent off attempts to disable collection, deny all consent types including ads, and reset local Analytics data and its app-instance identifier. It records denial locally and does not delete server-side events already collected. If the control reports any failure, stop using the QA app and clear its app data before continuing. No app data or consent is transferred from normal installs. This is a QA experiment; not a claim that vendor SDK behavior has been proven safe for production.

## Required verification before testing on a device

- Run `node --test store/tests/analytics-qa.test.mjs` and compile/run `tools/tests/AnalyticsQaConsentGateTest.java` together with the QA `ConsentGate.java` using Java 17 or later (no Android SDK required for that gate test).
- On an Android SDK-equipped machine, inspect the QA merged manifest and compiled APK. Run `python3 tools/check-analytics-qa-manifest.py PATH_TO_MERGED_MANIFEST.xml`; run `aapt2 dump badging` and confirm **only** `app.arx.vpn.analyticsqa`. Inspect normal release/debug APKs and dependency graphs separately: Firebase Analytics, any Firebase config, and the QA launcher must not be present. Confirm no QA APK is bundled into public release outputs.
- On a disposable test emulator with synthetic config strings only, correlate network traffic and Firebase DebugView. Start from clean app data, deny consent, open/close/restart, attempt incoming synthetic deep links and share intents, and confirm the QA app never delivers diagnostics/events to the test project before consent. Inspect logs without exposing private config. Explicitly enable the switch, confirm only expected automatic analytics events; verify no campaign/source/referrer/deep-link content, internal identifiers from ARX, VPN traffic or connection details, advertising IDs or personalized ads signals. Then withdraw, restart and verify another operation does not produce telemetry. Confirm app-instance data is reset locally and document any already uploaded test data.
- If any unexpected payload/event or pre-consent contact appears, disable analytics and stop. The Android-only SDK has automatic campaign/deep-link, device and usage collection that cannot be eliminated merely by avoiding custom events. Do not add it to the production VPN or enable it in ordinary builds until a security/privacy review and packet-level verification explicitly approve that separate decision. Review actual Play declarations and update public privacy documentation if that decision is ever made.

References: [Firebase collection controls](https://firebase.google.com/docs/analytics/android/configure-data-collection), [Consent Mode for apps](https://developers.google.com/tag-platform/security/guides/app-consent?platform=android), [Automatic events](https://support.google.com/analytics/answer/9234069), [Firebase config](https://firebase.google.com/docs/projects/learn-more).
