import test from 'node:test';
import assert from 'node:assert/strict';
import {parse,split} from '../links.mjs';
import {health,download,outputs,collect} from '../collect.mjs';

const base={server:'node.example',server_port:8443,uuid:'sample'};
test('sing-box reads only supported nodes and transport fields',()=>{
 const lines=split(JSON.stringify({outbounds:[{...base,type:'vless',tls:{enabled:true,server_name:'site.example'},transport:{type:'ws',path:'/a',headers:{Host:'front.example'}},extra:'ignored'}, {...base,type:'direct'}, {...base,type:'vmess',server_port:99999}]}));
 assert.equal(lines.length,1);
 const c=parse(lines[0]);
 assert.deepEqual([c.net,c.sni,c.front,c.path,c.security],['ws','site.example','front.example','/a','tls']);
 assert.ok(!c.raw.includes('ignored'));
});
test('Clash block and inline maps stop at other sections',()=>{
 const body=`proxies:
  - type: vmess
    server: a.example
    port: 443
    uuid: sample
    tls: true
    network: ws
    ws-opts:
      path: "/one"
      headers:
        Host: b.example
  - {type: ss, server: c.example, port: 123, cipher: demo, password: sample}
proxy-groups:
  - {type: trojan, server: d.example, port: 443, password: sample}`;
 assert.deepEqual(split(body).map(l=>parse(l).proto),['vmess','ss']);
 assert.equal(parse(split(body)[0]).front,'b.example');
});
test('reject oversized, nested, invalid or unsupported input',()=>{
 for(const obj of [{server:'bad/path'},{uuid:{}},{transport:{type:'unknown'}},{tls:{insecure:true}},{server:'127.0.0.1'}])
 assert.equal(split(JSON.stringify({outbounds:[{...base,type:'vless',...obj}]})).length,0);
 assert.equal(split(' '.repeat(8388609)+'vless://sample@a.example:443').length,0);
 assert.deepEqual(split('proxies:\n  - &alias\n    <<: *alias'),[]);
});
test('download bounds the actual body',async()=>{
 await assert.rejects(download(new Response('abcdef'),4));
 assert.equal(await download(new Response('abcd'),4),'abcd');
});
test('seven days since first failure, reset on recovery',()=>{
 const row={url:'example',links:0}, day=86400000;
 const first=health([row],[],day);
 assert.equal(health([row],first,8*day-1)[0].stale,false);
 const stale=health([{url:'example',error:'timeout'}],first,8*day);
 assert.equal(stale[0].stale,true);
 assert.equal(health([{...row,links:1}],stale,9*day)[0].failedSince,null);
});
test('no empty assets and no proxy published after a single success',async()=>{
 assert.deepEqual(outputs([],[]),{});
 let calls=0;
 const x=await collect({texts:[],clean:[],proxies:[{kind:'http',text:'1.1.1.1:80'}],test:async()=>({level:++calls===1?3:0})});
 assert.equal(x.proxies.length,0);
 const files=outputs([{c:parse('vless://sample@node.example:443'),r:{ms:1}}],[]);
 assert.equal(files['all.txt'],files['fast.txt']);
});
test('UDP links can be read but are never promoted by the TCP probe',async()=>{
 const doc={outbounds:['tuic','hysteria2','trojan'].map(type=>({...base,type,password:'sample'}))};
 const nodes=split(JSON.stringify(doc)).map(parse);
 assert.deepEqual(nodes.map(c=>c.proto),['tuic','hysteria2','trojan']);
 const {probe}=await import('../probe.mjs');
 for(const c of nodes.slice(0,2))assert.equal((await probe(c)).level,0);
});
test('malformed VMess fields cannot reach socket callbacks',()=>{
 const raw='vmess://'+Buffer.from(JSON.stringify({add:'node.example',port:443,id:'sample',path:{}})).toString('base64');
 assert.equal(parse(raw),null);
});
