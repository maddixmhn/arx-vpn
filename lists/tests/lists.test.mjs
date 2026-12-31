import {test} from 'node:test';import assert from 'node:assert/strict';import {createServer} from 'node:net';
import {parse,split,same,rename,through,cloudflare,inside} from '../links.mjs';import {probe} from '../probe.mjs';import {collect,revivable} from '../collect.mjs';
const V='vless://11111111-1111-4111-8111-111111111111@example.com:8443?type=ws&security=tls&sni=a.example&host=b.example&path=%2Fx%3Fed%3D2048#one';
const vm=o=>'vmess://'+Buffer.from(JSON.stringify({v:'2',ps:'n',add:'1.2.3.4',port:'443',id:'u',net:'ws',host:'h.example',path:'/p',tls:'tls',...o})).toString('base64');
test('reads each kind of link',()=>{
 const c=parse(V);assert.deepEqual([c.proto,c.host,c.port,c.net,c.sni,c.front,c.path,c.name],['vless','example.com',8443,'ws','a.example','b.example','/x?ed=2048','one']);
 assert.equal(parse(vm({})).sni,'h.example');assert.equal(parse('trojan://pw@t.example:443').security,'tls');
 assert.equal(parse('ss://'+Buffer.from('aes-256-gcm:pw@9.9.9.9:8388').toString('base64')+'#x').port,8388);
 assert.equal(parse('ss://'+Buffer.from('aes-256-gcm:pw').toString('base64')+'@9.9.9.9:80').port,80);assert.equal(parse('hy2://pw@h.example:443').proto,'hysteria2');
 assert.equal(parse('vless://u@[2606:4700::1]:443?type=ws').host,'2606:4700::1');
 for(const bad of ['','vless://','vmess://%%%','http://a.b','vless://@x:1','vmess://e30='])assert.equal(parse(bad),null,bad);
});
test('plain and base64 lists give the same links',()=>{assert.deepEqual(split(Buffer.from(V+'\n'+V).toString('base64')),[V,V]);assert.equal(split('# title\n'+V+'\r\n\r\n').length,1);});
test('the name does not make a server different',()=>assert.equal(same(parse(V)),same(parse(rename(parse(V),'two')))));
test('another address keeps the name the server is known by',()=>{
 for(const l of [V,vm({})]){const c=parse(through(parse(l),'104.16.1.1').raw),o=parse(l);assert.equal(c.host,'104.16.1.1');assert.equal(c.port,o.port);assert.equal(c.sni,o.sni);assert.equal(c.front,o.front);assert.equal(c.path,o.path);assert.equal(c.id,o.id);}
 assert.equal(parse(through(parse(V),'2606:4700::1').raw).host,'2606:4700::1');
});
test('address ranges',()=>{assert.ok(cloudflare('104.16.0.1'));assert.ok(!cloudflare('8.8.8.8'));for(const p of ['127.0.0.1','10.1.1.1','192.168.1.1','169.254.169.254','::1','::ffff:127.0.0.1'])assert.ok(inside(p),p);assert.ok(!inside('1.1.1.1'));});
test('never connects to a private address',async()=>assert.equal((await probe(parse('trojan://p@127.0.0.1:443'))).why,'private address'));
test('a web tunnel must really accept the upgrade',async()=>{
 const srv=answer=>new Promise(r=>{const s=createServer(k=>{k.on('error',()=>{});k.once('data',()=>k.end(`HTTP/1.1 ${answer}\r\n\r\n`));}).listen(0,'127.0.0.1',()=>r(s));});
 const yes=await srv('101 Switching Protocols'),no=await srv('404 Not Found'),at=s=>parse(`vless://u@127.0.0.1:${s.address().port}?type=ws&path=/`),allow=()=>true;
 assert.equal((await probe(at(yes),{allow})).level,3);const bad=await probe(at(no),{allow});assert.equal(bad.level,0);assert.match(bad.why,/404/);
 yes.close();no.close();const p=at(yes.address()?yes:{address:()=>({port:1})});assert.equal((await probe(p,{allow,timeout:500})).level,0);
});
test('collect: duplicates once, dead ones revived through a clean address, best first',async()=>{
 const other='trojan://p@5.5.5.5:443#t',t=async c=>c.host==='104.17.0.1'?{level:3,ms:20,ip:c.host,why:''}:c.host==='5.5.5.5'?{level:2,ms:5,ip:c.host,why:''}:{level:0,ms:null,ip:'104.16.9.9',why:'timeout'};
 const x=await collect({texts:[V+'\n'+V+'\n'+other],clean:['104.17.0.1'],seconds:2,test:t});
 assert.deepEqual([x.found,x.tested,x.revived],[2,2,1]);assert.equal(x.good[0].c.host,'104.17.0.1');assert.equal(x.good.length,2);
});
test('only encrypted web tunnels behind Cloudflare are revived',()=>{const d={level:0,ip:'104.16.0.1',why:'timeout'};assert.ok(revivable(parse(V),d));assert.ok(!revivable(parse(V),{...d,ip:'8.8.8.8'}));assert.ok(!revivable(parse('trojan://p@x.example:443'),d));});
