import test from 'node:test'
import assert from 'node:assert/strict'
import {readFileSync, readdirSync, mkdtempSync, writeFileSync, rmSync} from 'node:fs'
import {tmpdir} from 'node:os'
import {generateKeyPairSync,verify} from 'node:crypto'
import {check} from '../check.mjs'
import {envelope} from '../../tools/sign-news.mjs'
const read=p=>readFileSync(p,'utf8')
test('branding in UI, docs, setup and builds',()=>{
  const bad=[]
  for(const p of readdirSync('.',{recursive:true}).filter(p=>/\.(kt|kts|xml|md|sh|yml|properties)$/.test(p)&&!p.includes('/build/'))){
    const text=read(p).replaceAll('MSX .zsx v2','').replaceAll('MSX_CONNS','')
    if(/MSX|ZedSecure/.test(text)) bad.push(p)
  }
  assert.deepEqual(bad,[])
})
test('Play manifest rejects install, package discovery and missing disclosure metadata',t=>{
  const dir=mkdtempSync(tmpdir()+'/arx-')
  t.after(()=>rmSync(dir,{recursive:true}))
  const file=dir+'/manifest.xml'
  const queries=read('android/src/play/AndroidManifest.xml').match(/<queries>[^]*?<\/queries>/)[0]
  const xml=read('android/src/main/AndroidManifest.xml').replace('<manifest ','<manifest package="app.arx.vpn" ').replace(/<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"[^>]*\/>/,queries)
  writeFileSync(file,xml)
  check(file)
  for(const invalid of ['REQUEST_INSTALL_PACKAGES','QUERY_ALL_PACKAGES'].map(p=>xml.replace('<queries>', '<uses-permission android:name="android.permission.'+p+'"/><queries>')).concat(['LAUNCHER','specialUse','SPECIAL_USE_FGS_SUBTYPE','BIND_VPN_SERVICE'].map(k=>xml.replace(k,'missing')))){
    writeFileSync(file,invalid)
    assert.throws(()=>check(file))
  }
})
test('signed bytes reject changes and unrelated signers',()=>{
  const pair=generateKeyPairSync('ed25519')
  const [data,sig]=envelope(readFileSync('content/feed.json'),pair.privateKey).split('.').map(v=>Buffer.from(v,'base64'))
  assert.ok(verify(null,data,pair.publicKey,sig))
  assert.ok(!verify(null,data,generateKeyPairSync('ed25519').publicKey,sig))
  data[0]^=1
  assert.ok(!verify(null,data,pair.publicKey,sig))
})
test('release matrix and pinned actions',()=>{
  const y=read('.github/workflows/release.yml')
  for(const line of y.split('\n').filter(l=>l.includes('uses:')))assert.match(line,/@[a-f0-9]{40}$/)
  for(const task of ['assembleFullRelease','assemblePlayRelease','bundlePlayRelease','store/check.mjs','arm64-v8a armeabi-v7a x86 x86_64','.msi','.deb','.AppImage','.dmg'])assert.ok(y.includes(task))
})
const common='shared/src/commonMain/kotlin/app/msx/'
test('both import schemes remain registered and readable',()=>{
  for(const scheme of ['msx','arx']){
    assert.ok(read('android/src/main/AndroidManifest.xml').includes('android:scheme="'+scheme+'"'))
    assert.ok(read(common+'domain/config/MsxLink.kt').includes('"'+scheme+'://"'))
    assert.ok(read(common+'domain/config/DeepLinkParser.kt').includes('"'+scheme+'"'))
  }
})
test('Noir home is the original black and white page, stands still and moves extras into a sheet',()=>{
  const home=read(common+'ui/noir/NoirHome.kt')
  const surface=home.slice(home.indexOf('val heroHeight'),home.indexOf('if (extras)'))
  for(const part of ['NoirTunnelHero(','NoirBoardDisplay(','ServerLine(','NoirConnectControl('])assert.ok(surface.includes(part),part)
  assert.doesNotMatch(surface,/Msx(Gate|Tape|Weave)/)
  // the only way to a scrolling page is a window where the connect button itself would not fit
  assert.match(surface,/val standsStill = room >= MinimalHero/)
  assert.equal(surface.match(/VerticalScroll/g).length,1)
  assert.match(surface,/if \(standsStill\) Modifier else Modifier\.appVerticalScroll/)
  assert.match(home,/if \(extras\) \{\s+androidx.compose.material3.ModalBottomSheet/)
})
test('the default look has no colour of its own',()=>{
  const prefs=read(common+'domain/model/NoirPrefs.kt')
  assert.match(prefs,/accent: NoirAccent = NoirAccent\.Chalk/);assert.match(prefs,/ground: NoirGround = NoirGround\.Black/)
  for(const f of ['ui/bento/BentoPalette.kt','ui/noir/NoirTheme.kt'])assert.doesNotMatch(read(common+f),/FFC531/)
  for(const f of ['ic_launcher_background','tv_banner'])assert.doesNotMatch(read('android/src/main/res/drawable/'+f+'.xml'),/FFC531/)
})
test('nothing is added by itself and Auto needs explicit consent',()=>{
  const repo=read(common+'data/config/ConfigRepository.kt')
  // a fresh app is empty: the catalogue is only kept, and one tap of the user adds one source
  const keep=repo.match(/fun keepCatalogue\([^]*?\n    \}/)[0]
  assert.doesNotMatch(keep,/_subscriptions|persistSubscriptions/)
  assert.doesNotMatch(read(common+'data/config/SubscriptionAutoUpdate.kt'),/addSubscription|addFromCatalogue|offerSources/)
  assert.match(repo.match(/fun addFromCatalogue\([^]*?\n    \}/)[0],/lowTrust = source\.lowTrust/)
  assert.match(read(common+'ui/servers/SubscriptionsSheet.kt'),/onClick = \{\s+val sub = repository\.addFromCatalogue\(source\)/)
  const catalogue=JSON.parse(read('content/catalogue.json')).sources
  assert.ok(catalogue.filter(x=>['socks5','http'].includes(x.kind)).every(x=>x.lowTrust))
  assert.ok(catalogue.every(x=>!('on' in x)))
  const feed=JSON.parse(read('content/feed.json'))
  assert.ok(feed.sources.some(x=>x.lowTrust))
  assert.ok(feed.sources.every(x=>!(x.lowTrust&&x.on)))
  assert.match(repo,/!plain \|\| sub\?\.allowPlainAuto == true/)
  assert.match(read(common+'domain/config/Subscription.kt'),/allowPlainAuto: Boolean = false/)
  assert.match(read(common+'domain/model/AppSettings.kt'),/subscriptionUpdateIntervalHours: Int = 6/)
  assert.match(repo,/it.id == _activeId.value \|\| it.subscriptionId !in lists/)
})
test('Play disclosure precedes planning and also guards service starts',()=>{
  const root='android/src/main/java/app/msx/'
  const activity=read(root+'MainActivity.kt')
  assert.match(activity,/vpn_disclosure[^]*?AlertDialog[^]*?planner\.plan\(profile\)/)
  assert.match(read(root+'core/MsxVpnService.kt'),/vpn_disclosure[^]*?return START_NOT_STICKY/)
  assert.match(read(root+'platform/AndroidPlatform.kt'),/FLAVOR == "play"\) Distribution.PlayStore/)
})

test("Iran is shown as a white field with its name, never as a flag", () => {
  for (const file of ["android/src/main/assets/flags/ir.svg", "shared/src/commonMain/composeResources/files/flags/ir.svg"]) {
    const svg = readFileSync(new URL(`../../${file}`, import.meta.url), "utf8");
    assert.deepEqual([...svg.matchAll(/fill="(#[0-9A-F]{6})"/g)].map((m) => m[1]), ["#FFFFFF", "#111111"]);
  }
  assert.match(readFileSync(new URL("../../android/src/main/java/app/msx/core/MsxWidgetProvider.kt", import.meta.url), "utf8"), /cc == "IR"\) return "IRAN"/);
});
