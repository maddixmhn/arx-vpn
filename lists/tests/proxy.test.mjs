// Public SOCKS5 and HTTP proxies: found in a list, sent through a real TLS check, ranked only when traffic comes back untouched.
import {test} from 'node:test';import assert from 'node:assert/strict';
import {createServer,connect} from 'node:net';import {createServer as tlsServer} from 'node:tls';
import {execFileSync} from 'node:child_process';import {mkdtempSync,readFileSync} from 'node:fs';import {tmpdir} from 'node:os';import {join} from 'node:path';
import {proxy,parse,rename} from '../links.mjs';import {probe} from '../probe.mjs';
const listen=s=>new Promise(r=>s.listen(0,'127.0.0.1',()=>{s.unref();r(s);}));
const cert=()=>{const d=mkdtempSync(join(tmpdir(),'arx-'));execFileSync('openssl',['req','-x509','-newkey','ec','-pkeyopt','ec_paramgen_curve:P-256','-nodes','-days','2','-subj','/CN=arx-test.local','-addext','subjectAltName=DNS:arx-test.local','-keyout',join(d,'k'),'-out',join(d,'c')],{stdio:'ignore'});return {key:readFileSync(join(d,'k')),cert:readFileSync(join(d,'c'))};};
const good=cert(),bad=cert();
const site=pair=>listen(tlsServer(pair,s=>{s.on('error',()=>{});s.once('data',()=>s.end('HTTP/1.1 200 OK\r\nContent-Length: 4096\r\n\r\n'+'x'.repeat(4096)));}));
// A proxy that relays to wherever the test site is, whatever name it is asked for.
const relay=(kind,to)=>listen(createServer(c=>{c.on('error',()=>{});let step=0;c.on('data',d=>{
 if(kind==='socks'&&step===0){step=1;return c.write(Buffer.from([5,0]));}
 if(step>1)return;step=2;const up=connect(to.address().port,'127.0.0.1',()=>{c.write(kind==='socks'?Buffer.from([5,0,0,1,127,0,0,1,0,0]):'HTTP/1.1 200 Connection established\r\n\r\n');c.pipe(up).pipe(c);});up.on('error',()=>c.destroy());});}));
const at=(kind,s)=>proxy(`127.0.0.1:${s.address().port}`,kind==='socks'?'socks5':'http');
const opts=s=>({allow:()=>true,timeout:2000,target:{host:'arx-test.local',port:443,servername:'arx-test.local',path:'/',ca:good.cert}});

test('reads proxy list lines and marks them low trust',()=>{
 assert.equal(proxy('1.2.3.4:1080','socks5').raw,'socks://1.2.3.4:1080');assert.equal(proxy('http://p.example.com:8080','socks5').proto,'http');
 assert.equal(proxy('[2001:db8::1]:3128','http').raw,'http://[2001:db8::1]:3128');
 for(const bad of ['socks4://1.1.1.1:1','1.2.3.4:0','1.2.3.4:70000','vless://x@y:1','junk'])assert.equal(proxy(bad,'socks5'),null,bad);
 assert.equal(proxy('1.2.3.4:1080','socks5').trust,'low');assert.equal(rename(proxy('1.2.3.4:1080','socks5'),'n'),'socks://1.2.3.4:1080#n');
 assert.equal(parse('socks://1.2.3.4:1080'),null); // only lists marked as proxy lists are read this way
});
for(const kind of ['socks','http']){
 test(`${kind}: a proxy that passes traffic untouched reaches level 3 with a speed`,async()=>{
  const s=await site(good),p=await relay(kind,s);
  try{const r=await probe(at(kind,p),opts());assert.equal(r.level,3,r.why);assert.ok(r.ms>=0&&r.kbps>0);}finally{s.close();p.close();}
 });
 test(`${kind}: a proxy that swaps the certificate is thrown out`,async()=>{
  const s=await site(bad),p=await relay(kind,s);
  try{const r=await probe(at(kind,p),opts());assert.equal(r.level,0);assert.match(r.why,/certificate not trusted/);}finally{s.close();p.close();}
 });
}
test('something that is not a proxy, or a private address, never counts',async()=>{
 const mute=await listen(createServer(c=>{c.on('error',()=>{});c.end('SSH-2.0-x\r\n');}));
 for(const kind of ['socks','http']){const r=await probe(at(kind,mute),opts());assert.equal(r.level,0,r.why);}
 assert.equal((await probe(proxy('127.0.0.1:1080','socks5'))).why,'private address');
 const silent=await listen(createServer(()=>{}));const r=await probe(at('socks',silent),{...opts(),timeout:300});assert.equal(r.why,'timeout');
 mute.close();silent.close();
});
test('collect keeps proxies apart, and only those that passed the TLS check',async()=>{
 const {collect}=await import('../collect.mjs');
 const t=async c=>c.trust==='low'?(c.port===1?{level:3,ms:30,kbps:500,ip:c.host,why:''}:{level:2,ms:10,ip:c.host,why:'certificate not trusted'}):{level:3,ms:40,ip:c.host,why:''};
 const x=await collect({texts:['trojan://p@5.5.5.5:443#t'],clean:[],proxies:[{kind:'socks5',text:'1.1.1.1:1\n2.2.2.2:2\n1.1.1.1:1\njunk'},{kind:'http',text:'3.3.3.3:3'}],seconds:2,test:t});
 assert.equal(x.found,4);assert.deepEqual(x.good.map(g=>g.c.host),['5.5.5.5']);assert.deepEqual(x.proxies.map(g=>g.c.raw),['socks://1.1.1.1:1']);
});
