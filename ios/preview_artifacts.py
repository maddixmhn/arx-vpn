#!/usr/bin/env python3
"""Package CI-only iOS builds and verify their provenance before a draft release."""
import argparse
import hashlib
import json
import os
import plistlib
import re
import shutil
import subprocess
import zipfile
from pathlib import Path, PurePosixPath

KINDS = {
    'simulator-arm64': ('Arx.app', 'iPhoneSimulator', False),
    'device-unsigned': ('Arx.xcarchive', 'iPhoneOS', True),
}
APP_ID = 'app.arx.vpn'
VERSION = re.compile(r'[0-9]+(?:\.[0-9]+){1,3}')
SHA = re.compile(r'[0-9a-f]{40}')
NUMBER = re.compile(r'[0-9]+')


def require(condition, message):
    if not condition:
        raise ValueError(message)


def digest(path):
    h = hashlib.sha256()
    with path.open('rb') as file:
        for block in iter(lambda: file.read(1024 * 1024), b''):
            h.update(block)
    return h.hexdigest()


def app_prefix(kind):
    return 'Arx.app' if kind == 'simulator-arm64' else 'Arx.xcarchive/Products/Applications/Arx.app'


def read_info(app):
    with (app / 'Info.plist').open('rb') as file:
        info = plistlib.load(file)
    executable = info.get('CFBundleExecutable', '')
    require(executable and (app / executable).is_file(), 'Application executable missing')
    return info


def inspect_bundle(kind, source):
    name, platform, provider = KINDS[kind]
    require(source.name == name and source.is_dir(), 'Unexpected bundle path')
    require(not any(source.rglob('embedded.mobileprovision')), 'Preview contains a provisioning profile')
    app = source if not provider else source / 'Products/Applications/Arx.app'
    info = read_info(app)
    require(info.get('CFBundleIdentifier') == APP_ID, 'Unexpected app bundle ID')
    require(info.get('CFBundleSupportedPlatforms') == [platform], 'Unexpected build platform')
    version = info.get('CFBundleShortVersionString', '')
    require(VERSION.fullmatch(version), 'Unexpected version')
    require(bool(info.get('CFBundleVersion')), 'Missing build version')
    extensions = list((app / 'PlugIns').glob('*.appex'))
    if provider:
        require((source / 'Info.plist').is_file(), 'Not an Xcode archive')
        require(len(extensions) == 1 and extensions[0].name == 'Tunnel.appex', 'Missing or unexpected packet tunnel extension')
        tunnel = read_info(extensions[0])
        require(tunnel.get('CFBundleIdentifier') == APP_ID + '.Tunnel', 'Unexpected tunnel bundle ID')
        require(tunnel.get('CFBundleSupportedPlatforms') == [platform], 'Unexpected tunnel platform')
        require(tunnel.get('NSExtension', {}).get('NSExtensionPointIdentifier') == 'com.apple.networkextension.packet-tunnel', 'Unexpected extension point')
    else:
        require(not extensions, 'Simulator preview must not contain an app extension')
    return info


def filename(kind, version, commit):
    require(kind in KINDS and VERSION.fullmatch(version) and SHA.fullmatch(commit), 'Invalid artifact identity')
    suffix = 'simulator-arm64.app.zip' if kind == 'simulator-arm64' else 'device-unsigned.xcarchive.zip'
    return f'ARX-VPN-{version}-ios-{commit[:12]}-{suffix}'


def pack(kind, source, dest):
    info = inspect_bundle(kind, source)
    commit = subprocess.check_output(['git', 'rev-parse', 'HEAD'], text=True).strip()
    run_id = os.environ['GITHUB_RUN_ID']
    attempt = os.environ['GITHUB_RUN_ATTEMPT']
    require(NUMBER.fullmatch(run_id) and NUMBER.fullmatch(attempt), 'Missing CI run identity')
    version = info['CFBundleShortVersionString']
    dest.mkdir(parents=True, exist_ok=False)
    name = filename(kind, version, commit)
    output = dest / name
    subprocess.run(['ditto', '-c', '-k', '--keepParent', str(source), str(output)], check=True)
    manifest = {
        'kind': kind, 'version': version, 'build': str(info['CFBundleVersion']),
        'source_commit': commit, 'run_id': run_id, 'run_attempt': attempt,
        'file': name, 'sha256': digest(output), 'bundle_id': APP_ID,
        'platform': KINDS[kind][1], 'packet_tunnel_included': KINDS[kind][2],
        'device_installable': False,
    }
    (dest / 'manifest.json').write_text(json.dumps(manifest, indent=2) + '\n')


def verify_artifact(kind, directory, commit, run_id, attempt):
    manifest_path = directory / 'manifest.json'
    manifest = json.loads(manifest_path.read_text())
    expected = {
        'kind': kind, 'source_commit': commit, 'run_id': run_id, 'run_attempt': attempt,
        'bundle_id': APP_ID, 'platform': KINDS[kind][1],
        'packet_tunnel_included': KINDS[kind][2], 'device_installable': False,
    }
    require(all(manifest.get(k) == v for k, v in expected.items()), 'Artifact identity or installability mismatch')
    name = filename(kind, manifest['version'], commit)
    require(manifest.get('file') == name, 'Unexpected archive filename')
    archive = directory / name
    require(archive.is_file() and not archive.is_symlink() and not manifest_path.is_symlink(), 'Invalid artifact files')
    require({p.name for p in directory.iterdir()} == {name, 'manifest.json'}, 'Unexpected artifact contents')
    require(digest(archive) == manifest.get('sha256'), 'Archive checksum mismatch')
    with zipfile.ZipFile(archive) as zip_file:
        names = set(zip_file.namelist())
        require(all(not n.startswith('/') and '..' not in PurePosixPath(n).parts for n in names), 'Unsafe archive paths')
        prefix = app_prefix(kind)
        require(prefix + '/Info.plist' in names, 'Missing app bundle in archive')
        require(not any(n.endswith('/embedded.mobileprovision') for n in names), 'Provisioning profile found in preview')
        info = plistlib.loads(zip_file.read(prefix + '/Info.plist'))
        require(info.get('CFBundleIdentifier') == APP_ID and info.get('CFBundleSupportedPlatforms') == [KINDS[kind][1]], 'Archive platform or ID mismatch')
        require(info.get('CFBundleShortVersionString') == manifest['version'] and str(info.get('CFBundleVersion')) == manifest['build'], 'Archive version or build mismatch')
        require(prefix + '/' + info.get('CFBundleExecutable', '') in names, 'Missing app executable')
        tunnel_plist = prefix + '/PlugIns/Tunnel.appex/Info.plist'
        if KINDS[kind][2]:
            require(tunnel_plist in names, 'Expected packet tunnel extension missing')
            tunnel = plistlib.loads(zip_file.read(tunnel_plist))
            require(tunnel.get('CFBundleIdentifier') == APP_ID + '.Tunnel' and tunnel.get('CFBundleSupportedPlatforms') == ['iPhoneOS'], 'Archive tunnel ID or platform mismatch')
            require(tunnel.get('NSExtension', {}).get('NSExtensionPointIdentifier') == 'com.apple.networkextension.packet-tunnel', 'Archive extension point mismatch')
            require(prefix + '/PlugIns/Tunnel.appex/' + tunnel.get('CFBundleExecutable', '') in names, 'Missing tunnel executable')
        else:
            require(not any('/PlugIns/' in n and '.appex/' in n for n in names), 'Unexpected extension in simulator archive')
    return manifest, archive, manifest_path


def prepare_release(commit, run_id, attempt, simulator, device, dest):
    require(SHA.fullmatch(commit) and NUMBER.fullmatch(run_id) and NUMBER.fullmatch(attempt), 'Invalid expected run identity')
    results = [verify_artifact(kind, directory, commit, run_id, attempt) for kind, directory in zip(KINDS, (simulator, device))]
    require(results[0][0]['version'] == results[1][0]['version'] and results[0][0]['build'] == results[1][0]['build'], 'Preview versions or builds do not match')
    dest.mkdir(parents=True, exist_ok=False)
    for manifest, archive, manifest_path in results:
        shutil.copyfile(archive, dest / archive.name)
        shutil.copyfile(manifest_path, dest / ('manifest-' + manifest['kind'] + '.json'))
    (dest / 'SHA256SUMS-ios.txt').write_text(''.join(f'{digest(p)}  {p.name}\n' for p in sorted(dest.iterdir())))


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest='command', required=True)
    p = sub.add_parser('pack')
    p.add_argument('kind', choices=KINDS)
    p.add_argument('source', type=Path)
    p.add_argument('destination', type=Path)
    v = sub.add_parser('verify')
    v.add_argument('commit')
    v.add_argument('run_id')
    v.add_argument('attempt')
    v.add_argument('simulator', type=Path)
    v.add_argument('device', type=Path)
    v.add_argument('destination', type=Path)
    args = parser.parse_args()
    try:
        if args.command == 'pack':
            pack(args.kind, args.source, args.destination)
        else:
            prepare_release(args.commit, args.run_id, args.attempt, args.simulator, args.device, args.destination)
    except (ValueError, KeyError, OSError, zipfile.BadZipFile) as exc:
        parser.exit(1, f'Preview verification failed: {exc}\n')
