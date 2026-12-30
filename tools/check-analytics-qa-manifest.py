#!/usr/bin/env python3
"""Fail closed if a merged QA manifest has public config ingress or unsafe SDK defaults."""
import sys
import xml.etree.ElementTree as ET

A = '{http://schemas.android.com/apk/res/android}'
QA_PACKAGE = 'app.arx.vpn.analyticsqa'
FLAGS = {
    'firebase_analytics_collection_enabled',
    'google_analytics_adid_collection_enabled',
    'google_analytics_automatic_screen_reporting_enabled',
    'google_analytics_default_allow_analytics_storage',
    'google_analytics_default_allow_ad_storage',
    'google_analytics_default_allow_ad_user_data',
    'google_analytics_default_allow_ad_personalization_signals',
}
ADS_PERMISSIONS = {
    'com.google.android.gms.permission.AD_ID',
    'android.permission.ACCESS_ADSERVICES_AD_ID',
    'android.permission.ACCESS_ADSERVICES_ATTRIBUTION',
    'android.permission.ACCESS_ADSERVICES_TOPICS',
}


def check(root):
    errors = []
    if root.get('package') != QA_PACKAGE:
        errors.append('wrong QA package')
    if root.attrib.get('{http://schemas.android.com/tools}node') is not None:
        errors.append('not a merged manifest')
    app = root.find('application')
    if app is None:
        return errors + ['no application']
    metas = {m.get(A + 'name'): m.get(A + 'value') for m in app.findall('meta-data')}
    errors.extend('missing false default: ' + flag for flag in sorted(FLAGS) if metas.get(flag) != 'false')
    permissions = {p.get(A + 'name') for p in root if p.tag.startswith('uses-permission')}
    errors.extend('advertising permission present: ' + p for p in sorted(permissions & ADS_PERMISSIONS))
    if any(p.get(A + 'name') == 'com.google.firebase.provider.FirebaseInitProvider' for p in app.findall('provider')):
        errors.append('FirebaseInitProvider still present')
    activities = app.findall('activity')
    main = [a for a in activities if (a.get(A + 'name') or '').endswith('.MainActivity')]
    if len(main) != 1 or main[0].get(A + 'exported') != 'false' or main[0].find('intent-filter') is not None:
        errors.append('MainActivity must be private and have no external intent filters')
    launchers = [a for a in activities if (a.get(A + 'name') or '').endswith('.AnalyticsQaLauncherActivity')]
    if len(launchers) != 1 or launchers[0].get(A + 'exported') != 'true':
        errors.append('missing isolated QA launcher')
    else:
        actions = [a.get(A + 'name') for f in launchers[0].findall('intent-filter') for a in f.findall('action')]
        if actions != ['android.intent.action.MAIN']:
            errors.append('QA launcher has unexpected action')
    for element in activities + app.findall('activity-alias'):
        if element.get(A + 'exported') == 'false':
            continue
        for f in element.findall('intent-filter'):
            actions = {a.get(A + 'name') for a in f.findall('action')}
            categories = {c.get(A + 'name') for c in f.findall('category')}
            if actions & {'android.intent.action.VIEW', 'android.intent.action.SEND', 'android.intent.action.SEND_MULTIPLE'} or 'android.intent.category.BROWSABLE' in categories:
                errors.append('external URI/file ingress: ' + str(element.get(A + 'name')))
    return errors


if __name__ == '__main__':
    if len(sys.argv) != 2:
        sys.exit('Usage: check-analytics-qa-manifest.py MERGED_MANIFEST.xml')
    failures = check(ET.parse(sys.argv[1]).getroot())
    if failures:
        sys.exit('\n'.join(failures))
    print('PASS: isolated QA manifest, private imports and denied collection defaults')
