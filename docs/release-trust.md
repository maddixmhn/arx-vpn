# GitHub release trust

The owner retains the Android signing key offline. Do not commit or rotate it during this process. A release signature is not a guarantee that a file is free of vulnerabilities, and provenance is not an OS-trusted publisher certificate.

## Staging and verification

1. When approved, manually dispatch the existing `release` workflow on `main` or `dev`. It must finish successfully, including every desktop matrix job.
2. Sign the two Android ARM APKs using the existing release key. Commit the detached signatures and the completed workflow run ID as before.
3. The publishing workflow requires all fourteen desktop packages, verifies their build SHA-256 manifests, joins both ARM signatures and verifies each exact APK with Android SDK apksigner against the repository's certificate fingerprint. The pin in the selected build source must match the publishing checkout.
4. The workflow inventories dependencies at the build source revision (SPDX), then generates checksums and a GitHub provenance attestation of the assembled publication bytes. Source SBOM coverage is incomplete for native engines and runtime dependencies; it is not a binary SBOM. The attestation identifies the publication workflow, not an independent attestation of the upstream compilation.
5. **Only a private GitHub release draft is staged.** Do not publish it, mark it latest, or advertise it as signed until its native signatures and notarization are independently verified. If signing changes any bytes, generate fresh checksums and attest those final bytes. Existing releases are untouched.

User-side verification after publication:

```sh
sha256sum -c SHA256SUMS
gh attestation verify ARX-VPN-VERSION-arm64-v8a.apk --repo maddixmhn/arx-vpn --signer-workflow maddixmhn/arx-vpn/.github/workflows/publish.yml
apksigner verify --print-certs ARX-VPN-VERSION-arm64-v8a.apk
```

On macOS use `shasum -a 256 -c SHA256SUMS`. The APK certificate SHA-256 should be `417cc516d9bf3e7c5b1130656ad239deec87eb8424d976e851d9197f17ac1279`. Never substitute a debug or unrelated signing key.

## Native OS trust (not provisioned)

- Windows: [SignPath Foundation](https://signpath.org/) may provide an OSS signing certificate for eligible projects, subject to their [terms](https://signpath.org/terms) and acceptance. No application or account has been created. Once accepted, use its approved pipeline and verify the Authenticode signatures on final MSI and app-owned executables before zipping. Check them with `Get-AuthenticodeSignature` or `signtool verify /pa /all /v`. Signing alone does not guarantee [SmartScreen reputation](https://learn.microsoft.com/en-us/windows/apps/package-and-deploy/smartscreen-reputation).
- macOS: [Developer ID and notarization](https://developer.apple.com/macos/distribution/) are Apple trust mechanisms, not replaced by GitHub attestations. Use approved Developer ID signing and Apple's notary service once valid credentials are available, validate with `codesign --verify --deep --strict`, `spctl --assess --type execute` and `xcrun stapler validate`. Verify both architectures and the final distribution package. Do not disable Gatekeeper.
- Android: keep the same [app signing identity](https://developer.android.com/studio/publish/app-signing). Separate Google developer verification and Play requirements still apply.
- Linux: checksums and GitHub provenance are portable; native repository/package signatures are separate. Verify final .rpm signatures with rpm tooling if a separately managed signing key is available.
- iOS: an unsigned simulator build/archive is not a device-installable app. Apple's signing, provisioning and Network Extension entitlements are required for device distribution via supported channels. No claimed iOS distribution or certificate.

Provider credentials, signing keys and API tokens belong in approved secret managers or GitHub encrypted environment secrets; never write plaintext credentials into Git history, even in private repositories.
