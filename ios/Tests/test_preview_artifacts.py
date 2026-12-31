import importlib.util
import json
import plistlib
import tempfile
import unittest
import zipfile
from pathlib import Path

spec = importlib.util.spec_from_file_location('preview_artifacts', Path(__file__).resolve().parents[1] / 'preview_artifacts.py')
preview = importlib.util.module_from_spec(spec)
spec.loader.exec_module(preview)
SHA = 'a' * 40


def info(platform, tunnel=False):
    result = {
        'CFBundleIdentifier': preview.APP_ID + ('.Tunnel' if tunnel else ''),
        'CFBundleSupportedPlatforms': [platform], 'CFBundleShortVersionString': '1.2.1',
        'CFBundleVersion': '1', 'CFBundleExecutable': 'Tunnel' if tunnel else 'Arx',
    }
    if tunnel:
        result['NSExtension'] = {'NSExtensionPointIdentifier': 'com.apple.networkextension.packet-tunnel'}
    return result


def write_bundle(directory, plist):
    directory.mkdir(parents=True, exist_ok=False)
    (directory / 'Info.plist').write_bytes(plistlib.dumps(plist))
    (directory / plist['CFBundleExecutable']).write_bytes(b'fixture')


def fixture_zip(directory, kind, commit=SHA, attempt='1'):
    directory.mkdir()
    version = '1.2.1'
    file = preview.filename(kind, version, commit)
    app_prefix = preview.app_prefix(kind)
    _, platform, provider = preview.KINDS[kind]
    with zipfile.ZipFile(directory / file, 'w') as z:
        z.writestr(app_prefix + '/Info.plist', plistlib.dumps(info(platform)))
        z.writestr(app_prefix + '/Arx', b'fixture')
        if provider:
            tunnel_prefix = app_prefix + '/PlugIns/Tunnel.appex'
            z.writestr(tunnel_prefix + '/Info.plist', plistlib.dumps(info(platform, tunnel=True)))
            z.writestr(tunnel_prefix + '/Tunnel', b'fixture')
    manifest = {
        'kind': kind, 'version': version, 'build': '1', 'source_commit': commit, 'run_id': '27', 'run_attempt': attempt,
        'file': file, 'sha256': preview.digest(directory / file), 'bundle_id': preview.APP_ID,
        'platform': platform, 'packet_tunnel_included': provider, 'device_installable': False,
    }
    (directory / 'manifest.json').write_text(json.dumps(manifest))
    return directory / file


class PreviewArtifacts(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.base = Path(self.temp.name)

    def tearDown(self):
        self.temp.cleanup()

    def test_bundle_platforms_and_extension(self):
        simulator = self.base / 'Arx.app'
        write_bundle(simulator, info('iPhoneSimulator'))
        self.assertEqual(preview.inspect_bundle('simulator-arm64', simulator)['CFBundleIdentifier'], preview.APP_ID)
        archive = self.base / 'Arx.xcarchive'
        real_app = archive / 'Products/Applications/Arx.app'
        write_bundle(real_app, info('iPhoneOS'))
        (archive / 'Info.plist').write_bytes(plistlib.dumps({}))
        write_bundle(real_app / 'PlugIns/Tunnel.appex', info('iPhoneOS', tunnel=True))
        self.assertEqual(preview.inspect_bundle('device-unsigned', archive)['CFBundleIdentifier'], preview.APP_ID)
        with self.assertRaisesRegex(ValueError, 'Unexpected build platform'):
            (simulator / 'Info.plist').write_bytes(plistlib.dumps(info('iPhoneOS')))
            preview.inspect_bundle('simulator-arm64', simulator)

    def test_simulator_must_not_carry_extension_or_profile(self):
        simulator = self.base / 'Arx.app'
        write_bundle(simulator, info('iPhoneSimulator'))
        (simulator / 'embedded.mobileprovision').write_bytes(b'fixture')
        with self.assertRaisesRegex(ValueError, 'provisioning profile'):
            preview.inspect_bundle('simulator-arm64', simulator)
        (simulator / 'embedded.mobileprovision').unlink()
        write_bundle(simulator / 'PlugIns/Tunnel.appex', info('iPhoneSimulator', tunnel=True))
        with self.assertRaisesRegex(ValueError, 'must not contain an app extension'):
            preview.inspect_bundle('simulator-arm64', simulator)

    def test_draft_release_files_and_checksums(self):
        fixture_zip(self.base / 'simulator', 'simulator-arm64')
        fixture_zip(self.base / 'device', 'device-unsigned')
        dest = self.base / 'release'
        preview.prepare_release(SHA, '27', '1', self.base / 'simulator', self.base / 'device', dest)
        self.assertEqual(len(list(dest.iterdir())), 5)
        self.assertTrue(any(p.name.endswith('simulator-arm64.app.zip') for p in dest.iterdir()))
        self.assertTrue(any(p.name.endswith('device-unsigned.xcarchive.zip') for p in dest.iterdir()))
        self.assertFalse(any(p.name.endswith('.ipa') for p in dest.iterdir()))
        for line in (dest / 'SHA256SUMS-ios.txt').read_text().splitlines():
            expected, file = line.split('  ')
            self.assertEqual(preview.digest(dest / file), expected)

    def test_rejects_mixed_run_attempt_or_sha(self):
        fixture_zip(self.base / 'simulator', 'simulator-arm64', commit='b' * 40)
        fixture_zip(self.base / 'device', 'device-unsigned', attempt='2')
        for kind, folder in [('simulator-arm64', 'simulator'), ('device-unsigned', 'device')]:
            with self.assertRaisesRegex(ValueError, 'identity'):
                preview.verify_artifact(kind, self.base / folder, SHA, '27', '1')

    def test_rejects_mislabeled_installable_or_corrupt_zip(self):
        archive = fixture_zip(self.base / 'simulator', 'simulator-arm64')
        manifest_file = archive.parent / 'manifest.json'
        manifest = json.loads(manifest_file.read_text())
        manifest['device_installable'] = True
        manifest_file.write_text(json.dumps(manifest))
        with self.assertRaisesRegex(ValueError, 'installability'):
            preview.verify_artifact('simulator-arm64', archive.parent, SHA, '27', '1')
        manifest['device_installable'] = False
        manifest_file.write_text(json.dumps(manifest))
        archive.write_bytes(b'corrupt')
        with self.assertRaisesRegex(ValueError, 'checksum mismatch'):
            preview.verify_artifact('simulator-arm64', archive.parent, SHA, '27', '1')

    def test_rejects_zip_with_missing_extension_even_with_matching_digest(self):
        archive = fixture_zip(self.base / 'device', 'device-unsigned')
        with zipfile.ZipFile(archive, 'w') as z:
            z.writestr(preview.app_prefix('device-unsigned') + '/Info.plist', plistlib.dumps(info('iPhoneOS')))
            z.writestr(preview.app_prefix('device-unsigned') + '/Arx', b'fixture')
        manifest_file = archive.parent / 'manifest.json'
        manifest = json.loads(manifest_file.read_text())
        manifest['sha256'] = preview.digest(archive)
        manifest_file.write_text(json.dumps(manifest))
        with self.assertRaisesRegex(ValueError, 'Expected packet tunnel extension missing'):
            preview.verify_artifact('device-unsigned', archive.parent, SHA, '27', '1')


if __name__ == '__main__':
    unittest.main()
