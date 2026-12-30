import {readFileSync, existsSync} from 'node:fs'
import {test} from 'node:test'
import assert from 'node:assert/strict'
const read = path => readFileSync(path, 'utf8')
const manifest = 'android/src/analyticsQa/AndroidManifest.xml'
const sdk = 'android/src/analyticsQa/kotlin/app/msx/analytics/FirebaseAnalyticsQa.kt'

test('ordinary release and debug cannot include the QA Firebase SDK or config', () => {
  const gradle = read('android/build.gradle.kts')
  assert.match(gradle, /gradleProperty\("arxAnalyticsQa"\)/)
  assert.match(gradle, /applicationIdSuffix = "\.analyticsqa"/)
  assert.match(gradle, /add\("analyticsQaImplementation", "com\.google\.firebase:firebase-analytics:24\.0\.0"\)/)
  assert.doesNotMatch(gradle, /(?:implementation|releaseImplementation|debugImplementation)\("com\.google\.firebase:/)
  assert.match(gradle, /ARX_FIREBASE_QA_CONFIG/)
  assert.match(gradle, /sourceSets\.getByName\("debug"\)\.kotlin\.srcDir\("src\/noAnalyticsQa\/kotlin"\)/)
  assert.match(gradle, /sourceSets\.getByName\("release"\)\.kotlin\.srcDir\("src\/noAnalyticsQa\/kotlin"\)/)
  assert.match(read('.gitignore'), /^google-services\.json$/m)
  assert.ok(!existsSync('android/google-services.json'))
})

test('QA manifest disables collection, automatic screen tracking, advertising and auto-init', () => {
  const xml = read(manifest)
  for (const flag of ['firebase_analytics_collection_enabled','google_analytics_adid_collection_enabled','google_analytics_automatic_screen_reporting_enabled','google_analytics_default_allow_analytics_storage','google_analytics_default_allow_ad_storage','google_analytics_default_allow_ad_user_data','google_analytics_default_allow_ad_personalization_signals']) {
    assert.match(xml, new RegExp(`android:name="${flag}" android:value="false"`))
  }
  assert.match(xml, /android:name="com\.google\.firebase\.provider\.FirebaseInitProvider"\s+tools:node="remove"/)
  assert.match(xml, /android:name="com\.google\.android\.gms\.permission\.AD_ID" tools:node="remove"/)
  assert.match(xml, /android:name="\.MainActivity"\s+android:exported="false"[\s\S]*?<intent-filter tools:node="removeAll"\s*\/>/)
  assert.doesNotMatch(xml, /android\.intent\.action\.(VIEW|SEND)/)
})

test('QA adapter does not add custom telemetry, user IDs, ad consent or VPN data access', () => {
  const kotlin = read(sdk)
  assert.match(kotlin, /FirebaseAnalytics\.ConsentType\.ANALYTICS_STORAGE to analyticsStorage/)
  for (const flag of ['AD_STORAGE','AD_USER_DATA','AD_PERSONALIZATION']) {
    assert.match(kotlin, new RegExp(`FirebaseAnalytics\\.ConsentType\\.${flag} to FirebaseAnalytics\\.ConsentStatus\\.DENIED`))
  }
  assert.match(kotlin, /resetAnalyticsData\(\)/)
  assert.doesNotMatch(kotlin, /logEvent\(|setUserId\(|setUserProperty\(|getAppInstanceId\(|ConfigRepository|VpnManager|Intent\.getData/)
})
