import {readFileSync,readdirSync} from 'node:fs'
import {createPublicKey, verify} from 'node:crypto'
import assert from 'node:assert/strict'
import {test} from 'node:test'
const read = path => readFileSync(path, 'utf8')
test('Apple builds use the same trust anchor as the signed catalog', () => {
  const pin = read('shared/src/jvmMain/'+readdirSync('shared/src/jvmMain',{recursive:true}).find(f => f.endsWith('/SignedFeed.jvm.kt'))).match(/PUBLIC_PIN = "([^"]+)"/)[1]
  const publicKey = createPublicKey({format:'jwk', key:{kty:'OKP', crv:'Ed25519', x:Buffer.from(pin,'base64').toString('base64url')}})
  const [body, signature] = read('content/feed.signed').trim().split('.').map(s => Buffer.from(s,'base64'))
  assert.ok(verify(null,body,publicKey,signature))
  body[0] ^= 1
  assert.ok(!verify(null,body,publicKey,signature))
  assert.match(read('ios/base.yml'), /path: Feed[.]der\s+buildPhase: resources/)
  assert.match(read('ios/prepare.sh'), /SignedFeed\.jvm\.kt/)
})
test('simulator excludes the provider and requires no signing material', () => {
  for (const path of ['ios/base.yml','ios/simulator.yml']) {
    assert.doesNotMatch(read(path), /Engine\.xcframework|VPN\.entitlements|target: Tunnel/)
  }
  assert.match(read('ios/project.yml'), /target: Tunnel/)
  assert.match(read('ios/project.yml'), /Engine\.xcframework/)
  assert.equal(read('ios/project.yml').match(/CODE_SIGN_ENTITLEMENTS: VPN.entitlements/g).length, 2)
})
test('release runs only by hand and checks secrets before building', () => {
  const flow = read('.github/workflows/ios-release.yml')
  assert.match(flow,/^on: workflow_dispatch$/m)
  assert.match(flow,/engine:\s+needs: check/)
  assert.match(flow,/upload:\s+needs: engine/)
})
test('engine rejects a different module or checksum after dependency resolution', () => {
  const build = read('ios/Engine/build.sh')
  assert.match(build, /go mod download -json .*@\$revision/)
  assert.match(build, /cmp .*expected.*resolved/)
  assert.ok(build.indexOf('cmp ') < build.indexOf('gomobile bind'))
})
test('simulator verifies each destination and exercises local settings', () => {
  const ui = read('ios/Screens/Screens.swift')
  assert.match(ui, /No servers yet/)
  assert.match(ui, /هنوز سروری ندارید/)
  assert.match(ui, /XCTAssertTrue\(.*isHittable/)
  assert.match(ui, /Kill switch/)
})
