import test from 'node:test'; import assert from 'node:assert/strict';
import {structured} from '../formats.mjs'; import {inside,parse} from '../links.mjs';
const id='11111111-2222-4333-8444-555555555555',key='A'.repeat(43);
// The shape of a real export: emoji escapes, lists, empty maps and fields we do not know.
const block=`mixed-port: 7890
proxies:
  - client-fingerprint: chrome
    flow: xtls-rprx-vision
    name: "\\U0001F1E9\\U0001F1EA one # not a note"
    network: tcp
    port: 443
    reality-opts:
      public-key: ${key}
      short-id: ab12
    server: one.example
    tls: true
    type: vless
    uuid: ${id}
    servername: site.example
  - name: 'it''s two'
    type: vmess
    server: two.example
    port: 8080
    uuid: ${id}
    cipher: auto
    alpn:
      - h2
      - http/1.1
    network: ws
    ws-opts:
      path: /chat
      headers:
        Host: front.example
  - {name: three, type: ss, server: 9.9.9.9, port: 8388, cipher: aes-256-gcm, password: "p,}w", udp: true}
  - {name: four, type: trojan, server: four.example, port: 443, password: x, sni: four.example, network: ws, ws-opts: {path: /a, headers: {Host: h.example}}, alpn: [h2, http/1.1]}
  - {name: inside, type: ss, server: 192.168.1.5, port: 8388, cipher: aes-256-gcm, password: x}
  - {name: blind, type: trojan, server: five.example, port: 443, password: x, tls: true, skip-cert-verify: true}
proxy-groups:
  - name: group
    type: select
`;
test('a real Clash export',()=>{
 const l=structured(block,inside).map(parse);
 assert.deepEqual(l.map(c=>[c.proto,c.host,c.port,c.net,c.security]),[['vless','one.example',443,'tcp','reality'],['vmess','two.example',8080,'ws','none'],['ss','9.9.9.9',8388,'tcp','none'],['trojan','four.example',443,'ws','tls']]);
 assert.ok(l[0].raw.includes('pbk='+key)&&l[0].raw.includes('sid=ab12')&&l[0].sni==='site.example');
 assert.equal(l[1].path,'/chat');assert.equal(l[1].front,'front.example');assert.equal(Buffer.from(l[2].id,'base64url').toString(),'aes-256-gcm:p,}w');assert.equal(l[3].front,'h.example');
});
test('Reality without a valid key is left out',()=>assert.deepEqual(structured(block.replace(key,'short'),inside).length,3));
test('broken and hostile input ends quietly',()=>{
 for(const t of ['proxies:\n  - {name: a','proxies:\n  - {a: {b: {c: {d: {e: {f: 1}}}}}}','proxies:\n  - __proto__: x\n    type: ss','proxies:\n  - &a {<<: *a}','proxies:\n  - '+'{'.repeat(5000)])assert.deepEqual(structured(t,inside),[]);
 assert.equal({}.type,undefined);
});
