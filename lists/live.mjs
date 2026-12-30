// Sends real traffic through one server with Xray: a checked HTTPS page must come back. Nothing less counts as working.
import {spawn} from 'node:child_process';
import {writeFile,rm} from 'node:fs/promises';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {connect} from 'node:net';
const b64=s=>Buffer.from(s.replace(/-/g,'+').replace(/_/g,'/'),'base64').toString();
/** The Xray outbound of a parsed link, or null when this test does not know the kind. */
export function outbound(c){
 let q=new URLSearchParams(),v={};
 if(c.proto==='vmess')v=JSON.parse(b64(c.raw.slice(8)));
 else{const body=c.raw.split('#')[0],i=body.indexOf('?');if(i>0)q=new URLSearchParams(body.slice(i+1));}
 const g=(a,b='')=>q.get(a)??v[b||a]??'',security=c.security||'none',net=c.net==='raw'?'tcp':c.net==='splithttp'?'xhttp':c.net;
 let settings,protocol=c.proto;
 if(c.proto==='vless')settings={vnext:[{address:c.host,port:c.port,users:[{id:c.id,encryption:g('encryption')||'none',...(g('flow')?{flow:g('flow')}:{})}]}]};
 else if(c.proto==='vmess')settings={vnext:[{address:c.host,port:c.port,users:[{id:c.id,security:v.scy||'auto',alterId:0}]}]};
 else if(c.proto==='trojan')settings={servers:[{address:c.host,port:c.port,password:c.id}]};
 else if(c.proto==='ss'){let id=c.id;if(!id.includes(':'))id=b64(id);const i=id.indexOf(':');if(i<1||q.get('plugin'))return null;protocol='shadowsocks';settings={servers:[{address:c.host,port:c.port,method:id.slice(0,i),password:id.slice(i+1)}]};}
 else return null;
 const stream={network:net,security},sni=c.sni||c.front||c.host,host=c.front||undefined,path=c.path||'/';
 if(!['tcp','ws','grpc','httpupgrade','xhttp'].includes(net)||!['none','tls','reality'].includes(security))return null;
 if(net==='tcp'&&g('headerType','type')==='http')return null;
 if(net==='ws')stream.wsSettings={path,...(host?{host}:{})};
 if(net==='httpupgrade')stream.httpupgradeSettings={path,...(host?{host}:{})};
 if(net==='xhttp')stream.xhttpSettings={path,mode:g('mode')||'auto',...(host?{host}:{})};
 if(net==='grpc')stream.grpcSettings={serviceName:g('serviceName','path')};
 const fingerprint=g('fp')||'chrome';
 if(security==='tls')stream.tlsSettings={serverName:sni,fingerprint,...(g('alpn')?{alpn:g('alpn').split(',')}:{})};
 if(security==='reality'){if(!g('pbk'))return null;stream.realitySettings={serverName:sni,fingerprint,publicKey:g('pbk'),shortId:g('sid'),spiderX:g('spx')||'/'};}
 return {protocol,settings,streamSettings:stream};
}
const run=(cmd,args,ms)=>new Promise(done=>{const p=spawn(cmd,args,{stdio:['ignore','pipe','ignore']});let o='';p.stdout.on('data',d=>o+=d);const t=setTimeout(()=>p.kill('SIGKILL'),ms);p.on('error',()=>{clearTimeout(t);done('');});p.on('close',()=>{clearTimeout(t);done(o);});});
const opens=port=>new Promise(done=>{const s=connect(port,'127.0.0.1');s.once('connect',()=>{s.destroy();done(true);});s.once('error',()=>done(false));});
/** Milliseconds of a real page through the server, or null. */
export async function live(c,port,{xray,url='https://www.gstatic.com/generate_204',seconds=8}={}){
 let out;try{out=outbound(c);}catch{return null;}
 if(!out)return null;
 const file=join(tmpdir(),`arx-${process.pid}-${port}.json`);
 await writeFile(file,JSON.stringify({log:{loglevel:'none'},inbounds:[{listen:'127.0.0.1',port,protocol:'socks',settings:{udp:false}}],outbounds:[out]}));
 const p=spawn(xray,['run','-c',file],{stdio:'ignore'});let dead=false;p.on('exit',()=>dead=true);p.on('error',()=>dead=true);
 try{
  for(let i=0;i<40&&!dead&&!await opens(port);i++)await new Promise(r=>setTimeout(r,75));
  if(dead)return null;
  const get=()=>run('curl',['-s','-o','/dev/null','-m',String(seconds),'-w','%{http_code} %{time_total}','-x',`socks5h://127.0.0.1:${port}`,url],seconds*1000+1500);
  if(!(await get()).startsWith('204 '))return null;
  const [code,time]=(await get()).split(' '); // the second page too: a server that works once is no help
  return code==='204'?Math.round(Number(time)*1000):null;
 }finally{p.kill('SIGKILL');await rm(file,{force:true});}
}
