import {execFileSync} from 'node:child_process'
import {pathToFileURL} from 'node:url'
export function check(file) {
  execFileSync('python3',['-c',`
import sys, xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
a='{http://schemas.android.com/apk/res/android}'
def names(nodes): return {node.get(a+'name') for node in nodes}
errors=[]
if root.get('package')!='app.arx.vpn': errors.append('Unexpected application ID')
for node in root:
    if node.tag.startswith('uses-permission') and node.get(a+'name') in ('android.permission.REQUEST_INSTALL_PACKAGES','android.permission.QUERY_ALL_PACKAGES'):
        errors.append('Forbidden permission '+node.get(a+'name'))
if not any('android.intent.action.MAIN' in names(i.findall('action')) and 'android.intent.category.LAUNCHER' in names(i.findall('category')) for i in root.findall('queries/intent')):
    errors.append('Missing launcher query')
perms=names(root.findall('uses-permission'))
for p in ['FOREGROUND_SERVICE','FOREGROUND_SERVICE_SPECIAL_USE']:
    if 'android.permission.'+p not in perms: errors.append('Missing '+p)
services=[s for s in root.findall('application/service') if 'android.net.VpnService' in names(s.findall('intent-filter/action'))]
if not services: errors.append('Missing VPN service')
for s in services:
    if s.get(a+'permission')!='android.permission.BIND_VPN_SERVICE' or 'specialUse' not in s.get(a+'foregroundServiceType','').split('|') or not any(p.get(a+'name')=='android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE' and p.get(a+'value','').strip() for p in s.findall('property')):
        errors.append('Missing protected foreground VPN service or reason')
if errors: sys.exit(chr(10).join(errors))
`,file],{stdio:['ignore','pipe','pipe']})
}
if(process.argv[1] && import.meta.url===pathToFileURL(process.argv[1]).href) {
  try { check(process.argv[2]) } catch(e) { console.error(e.stderr?.toString() || 'Missing merged manifest');process.exitCode=1 }
}
