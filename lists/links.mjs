// Reads share links, tells which are the same server, and writes one back with another address.
import {isIP,BlockList} from 'node:net';
const b64=s=>Buffer.from(s.replace(/-/g,'+').replace(/_/g,'/'),'base64').toString();
const dec=s=>{try{return decodeURIComponent(s);}catch{return s;}};
export function parse(line){
 const raw=line.trim();
 try{
  if(raw.startsWith('vmess://')){
   const v=JSON.parse(b64(raw.slice(8))),port=Number(v.port);if(!v.add||!v.id||!Number.isInteger(port)||port<1||port>65535)return null;
   if([v.add,v.id,v.net,v.path,v.host,v.sni,v.tls].some(x=>x!=null&&typeof x!=='string'))return null;
   return {raw,proto:'vmess',host:String(v.add),port,id:String(v.id),net:v.net||'tcp',security:v.tls==='tls'?'tls':'none',sni:v.sni||v.host||'',front:v.host||'',path:v.path||'/',name:String(v.ps||'')};
  }
  const m=/^(vless|trojan|ss|hysteria2|hy2|tuic):\/\//.exec(raw);if(!m)return null;
  let s=raw;
  if(m[1]==='ss'&&!s.slice(5).split('#')[0].includes('@')){const [a,n]=s.slice(5).split('#');s=`ss://${encodeURIComponent(b64(a.split('?')[0])).replace(/%40(?=[^%]*%3A\d+$)/,'@').replace(/%3A(\d+)$/,':$1')}${n?'#'+n:''}`;}
  const u=new URL(s.replace(/^[a-z0-9]+:/,'http:')),q=u.searchParams,host=u.hostname.replace(/^\[|\]$/g,''),port=Number(u.port||(/^http:[^/]*\/\/[^/?#]*:80(\D|$)/.test(s.replace(/^[a-z0-9]+:/,'http:'))?80:443));
  if(!host||!u.username)return null;
  const proto=m[1]==='hy2'?'hysteria2':m[1];
  return {raw,proto,host,port,id:dec(u.username)+(u.password?':'+dec(u.password):''),net:q.get('type')||'tcp',security:q.get('security')||(proto==='trojan'?'tls':'none'),sni:q.get('sni')||q.get('peer')||q.get('host')||'',front:q.get('host')||'',path:q.get('path')||'/',name:dec(u.hash.slice(1))};
 }catch{return null;}
}
import {structured,limit} from './formats.mjs';
export function split(text){
 if(Buffer.byteLength(text)>limit)return [];
 const t=text.trim();
 const body=/^[A-Za-z0-9+/=_\s-]+$/.test(t)&&!t.includes('://')?b64(t.replace(/\s/g,'')):t;
 return structured(body.trim(),inside)??body.split(/[\r\n]+/).filter(l=>/^[a-z0-9]+:\/\//.test(l.trim()));
}
/** One line of a public proxy list: "ip:port", or the same with a socks5://, socks4:// or http:// in front. */
export function proxy(line,kind){
 const m=/^(?:(socks5|socks4|socks|http|https):\/\/)?(\[[0-9a-f:]+\]|[0-9.]+|[a-z0-9.-]+\.[a-z]{2,}):(\d{1,5})\s*$/i.exec(line.trim().split(/\s+/)[0]||'');
 if(!m)return null;
 const scheme=(m[1]||kind).toLowerCase(),proto=scheme.startsWith('socks')?'socks':'http',host=m[2].replace(/^\[|\]$/g,''),port=Number(m[3]);
 if(scheme==='socks4'||port<1||port>65535)return null; // SOCKS4 cannot resolve names or carry IPv6; nobody should start on it
 return {raw:`${proto}://${host.includes(':')?`[${host}]`:host}:${port}`,proto,host,port,id:'',net:'tcp',security:'none',sni:'',front:'',path:'/',name:'',trust:'low'};
}
export const same=c=>[c.proto,c.host.toLowerCase(),c.port,c.id,c.net,c.path].join('|');
export function rename(c,name){
 if(c.proto==='vmess')return 'vmess://'+Buffer.from(JSON.stringify({...JSON.parse(b64(c.raw.slice(8))),ps:name})).toString('base64');
 return c.raw.split('#')[0]+'#'+encodeURIComponent(name);
}
/** The same server through another address. The name it is known by stays in SNI and Host. */
export function through(c,ip){
 const sni=c.sni||c.front||c.host,front=c.front||c.sni||c.host;let raw;
 if(c.proto==='vmess')raw='vmess://'+Buffer.from(JSON.stringify({...JSON.parse(b64(c.raw.slice(8))),add:ip,sni,host:front})).toString('base64');
 else{const [a,n]=c.raw.split('#'),at=a.lastIndexOf('@'),tail=a.slice(at+1),i=tail.search(/[/?]/),q=new URLSearchParams(i<0?'':tail.slice(i).replace(/^\/?\??/,''));q.set('sni',sni);q.set('host',front);raw=`${a.slice(0,at)}@${isIP(ip)===6?`[${ip}]`:ip}:${c.port}?${q}${n?'#'+n:''}`;}
 return {...c,raw,host:ip,sni,front};
}
const list=(v4,v6)=>{const b=new BlockList();for(const x of v4)b.addSubnet(...x.split('/').map((p,i)=>i?Number(p):p),'ipv4');for(const x of v6)b.addSubnet(...x.split('/').map((p,i)=>i?Number(p):p),'ipv6');return ip=>b.check(ip,isIP(ip)===6?'ipv6':'ipv4');};
// https://www.cloudflare.com/ips
export const cloudflare=list(['173.245.48.0/20','103.21.244.0/22','103.22.200.0/22','103.31.4.0/22','141.101.64.0/18','108.162.192.0/18','190.93.240.0/20','188.114.96.0/20','197.234.240.0/22','198.41.128.0/17','162.158.0.0/15','104.16.0.0/13','104.24.0.0/14','172.64.0.0/13','131.0.72.0/22'],['2400:cb00::/32','2606:4700::/32','2803:f800::/32','2405:b500::/32','2405:8100::/32','2a06:98c0::/29','2c0f:f248::/32']);
/** Addresses a public list must never make us connect to. */
const reserved=list(['0.0.0.0/8','10.0.0.0/8','100.64.0.0/10','127.0.0.0/8','169.254.0.0/16','172.16.0.0/12','192.0.0.0/24','192.168.0.0/16','198.18.0.0/15','224.0.0.0/3'],['::/127','fc00::/7','fe80::/10','ff00::/8']);
export const inside=ip=>/^::ffff:/i.test(ip)||reserved(ip); // an IPv4 address written as IPv6 is never needed
