// Asks one server how far it lets us in. 0 no answer, 1 port opens, 2 TLS name accepted, 3 the tunnel's own web address answers.
import {connect} from 'node:net';
import {connect as tls} from 'node:tls';
import {lookup} from 'node:dns/promises';
import {randomBytes} from 'node:crypto';
import {isIP} from 'node:net';
import {inside} from './links.mjs';
const UDP=new Set(['hysteria2','tuic']);
export async function probe(c,{timeout=4000,allow=ip=>!inside(ip)}={}){
 const out={level:0,ms:null,ip:null,why:''};
 if(UDP.has(c.proto))return {...out,why:'udp, not tested'};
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
