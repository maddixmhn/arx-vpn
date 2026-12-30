// Asks one server how far it lets us in. 0 no answer, 1 port opens, 2 TLS name accepted, 3 the tunnel's own web address answers.
import {connect} from 'node:net';
import {connect as tls} from 'node:tls';
import {lookup} from 'node:dns/promises';
import {randomBytes} from 'node:crypto';
import {isIP} from 'node:net';
import {inside} from './links.mjs';
const UDP=new Set(['hysteria2','tuic']);
export async function probe(c,{timeout=4000,allow=ip=>!inside(ip),...rest}={}){
 const out={level:0,ms:null,ip:null,why:''};
 if(UDP.has(c.proto))return {...out,why:'udp, not tested'};
 if(c.proto==='socks'||c.proto==='http')return viaProxy(c,{timeout:timeout*2,allow,...rest});
 try{out.ip=isIP(c.host)?c.host:(await lookup(c.host)).address;}catch{return {...out,why:'name not found'};}
 if(!allow(out.ip))return {...out,why:'private address'};
 const start=performance.now(),wantsTls=c.security==='tls'||c.security==='reality',web=c.net==='ws'||c.net==='httpupgrade';
 return new Promise(done=>{
  let s;const end=why=>{clearTimeout(t);s?.destroy();done({...out,why});},t=setTimeout(()=>end('timeout'),timeout);
  const open=()=>{out.level=wantsTls?2:1;out.ms=Math.round(performance.now()-start);if(!web)return end('');
   const path=(c.path.startsWith('/')?c.path:'/'+c.path).replace(/[\r\n ]/g,''),host=(c.front||c.sni||c.host).replace(/[\r\n ]/g,'');
   s.write(`GET ${path} HTTP/1.1\r\nHost: ${host}\r\nConnection: Upgrade\r\nUpgrade: websocket\r\nSec-WebSocket-Version: 13\r\nSec-WebSocket-Key: ${randomBytes(16).toString('base64')}\r\nUser-Agent: Mozilla/5.0\r\n\r\n`);
   s.once('data',d=>{const code=/^HTTP\/1\.1 (\d{3})/.exec(d.toString('latin1'))?.[1];if(code==='101'){out.level=3;out.ms=Math.round(performance.now()-start);return end('');}out.level=0;end(`web address answered ${code||'nothing useful'}`);});};
  // Reality and self-signed servers are normal here, so the certificate is not judged; the tunnel has its own keys.
  s=wantsTls?tls({host:out.ip,port:c.port,servername:isIP(c.sni||c.host)?undefined:c.sni||c.host,ALPNProtocols:['http/1.1'],rejectUnauthorized:false},open):connect({host:out.ip,port:c.port},open);
  s.once('error',e=>end(e.code||'refused'));s.once('close',()=>end('closed'));
 });
}

/** Where a public proxy is sent: a real HTTPS site whose certificate is checked, so a proxy that reads or
 * changes traffic fails instead of ranking high. The download size gives a rough speed. */
export const TARGET={host:'speed.cloudflare.com',port:443,servername:'speed.cloudflare.com',path:'/__down?bytes=65536',ca:undefined};
const readUntil=(s,enough)=>new Promise((ok,bad)=>{let buf=Buffer.alloc(0);const on=d=>{buf=Buffer.concat([buf,d]);if(enough(buf)){s.off('data',on);ok(buf);}};s.on('data',on);s.once('error',bad);s.once('close',()=>bad(new Error('closed')));});
/** Levels for proxies: 1 the proxy answers its own protocol, 2 it opens the way to the target, 3 a checked HTTPS download went through untouched. */
async function viaProxy(c,{timeout,allow,target=TARGET}){
 const out={level:0,ms:null,ip:null,why:'',kbps:null};
 try{out.ip=isIP(c.host)?c.host:(await lookup(c.host)).address;}catch{return {...out,why:'name not found'};}
 if(!allow(out.ip))return {...out,why:'private address'};
 const start=performance.now();let s,secure;
 const timer=new Promise((_,bad)=>setTimeout(()=>bad(new Error('timeout')),timeout).unref());
 const steps=(async()=>{
  s=connect({host:out.ip,port:c.port});await new Promise((ok,bad)=>{s.once('connect',ok);s.once('error',bad);});
  if(c.proto==='socks'){
   s.write(Buffer.from([5,1,0]));const hello=await readUntil(s,b=>b.length>=2);
   if(hello[0]!==5||hello[1]!==0)throw Object.assign(new Error('not an open SOCKS5 proxy'),{level:0});
   out.level=1;const name=Buffer.from(target.host);
   s.write(Buffer.concat([Buffer.from([5,1,0,3,name.length]),name,Buffer.from([target.port>>8,target.port&255])]));
   const reply=await readUntil(s,b=>b.length>=10);if(reply[1]!==0)throw new Error(`proxy refused the target (${reply[1]})`);
  }else{
   s.write(`CONNECT ${target.host}:${target.port} HTTP/1.1\r\nHost: ${target.host}:${target.port}\r\n\r\n`);
   const head=(await readUntil(s,b=>b.includes('\r\n\r\n'))).toString('latin1');
   if(!/^HTTP\/1\.[01] /.test(head))throw new Error('not an HTTP proxy');out.level=1;
   if(!/^HTTP\/1\.[01] 200/.test(head))throw new Error(`proxy refused the target (${head.slice(9,12)})`);
  }
  out.level=2;out.ms=Math.round(performance.now()-start);
  secure=tls({socket:s,servername:target.servername,ca:target.ca,rejectUnauthorized:true,ALPNProtocols:['http/1.1']});
  await new Promise((ok,bad)=>{secure.once('secureConnect',ok);secure.once('error',e=>bad(Object.assign(new Error(`certificate not trusted: ${e.code||e.message}`),{tampered:true})));});
  const t0=performance.now();
  secure.write(`GET ${target.path} HTTP/1.1\r\nHost: ${target.servername}\r\nUser-Agent: Mozilla/5.0\r\nConnection: close\r\n\r\n`);
  const body=await new Promise((ok,bad)=>{const parts=[];secure.on('data',d=>parts.push(d));secure.once('end',()=>ok(Buffer.concat(parts)));secure.once('close',()=>ok(Buffer.concat(parts)));secure.once('error',bad);});
  if(!/^HTTP\/1\.[01] 200/.test(body.toString('latin1',0,16)))throw new Error('download refused');
  out.level=3;out.kbps=Math.round(body.length/1024/Math.max((performance.now()-t0)/1000,0.001));
 })();
 steps.catch(()=>{}); // after a timeout the closed socket still ends this; nothing to report
 try{await Promise.race([steps,timer]);return out;}
 catch(e){return {...out,level:e.tampered?0:out.level,why:e.message};}
 finally{secure?.destroy();s?.destroy();}
}
