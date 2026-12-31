import test from 'node:test';
import assert from 'node:assert/strict';
import {parse} from '../links.mjs';
import {outbound,live} from '../live.mjs';
test('links become Xray outbounds',()=>{
 const r=outbound(parse('vless://11111111-1111-1111-1111-111111111111@a.example:443?security=reality&pbk=KEY&sid=ab&sni=b.example&flow=xtls-rprx-vision&fp=firefox#x'));
 assert.equal(r.streamSettings.realitySettings.publicKey,'KEY');assert.equal(r.settings.vnext[0].users[0].flow,'xtls-rprx-vision');
 const w=outbound(parse('trojan://pw@1.2.3.4:443?type=ws&path=%2Fp&host=h.example&sni=s.example#x'));
 assert.deepEqual(w.streamSettings.wsSettings,{path:'/p',host:'h.example'});assert.equal(w.streamSettings.tlsSettings.serverName,'s.example');
 assert.equal(w.streamSettings.tlsSettings.allowInsecure,undefined);
 const s=outbound(parse('ss://'+Buffer.from('aes-256-gcm:se:cret').toString('base64')+'@1.2.3.4:8388#x'));
 assert.deepEqual(s.settings.servers[0],{address:'1.2.3.4',port:8388,method:'aes-256-gcm',password:'se:cret'});
 const v=outbound(parse('vmess://'+Buffer.from(JSON.stringify({add:'1.2.3.4',port:'443',id:'u',net:'ws',tls:'tls',host:'h.example',path:'/v'})).toString('base64')));
 assert.equal(v.streamSettings.wsSettings.path,'/v');
 assert.equal(outbound(parse('tuic://u:p@1.2.3.4:443#x')),null);
});
test('a server without an engine never counts as working',async()=>{
 assert.equal(await live(parse('trojan://pw@1.2.3.4:443#x'),45999,{xray:'/does/not/exist',seconds:1}),null);
});
