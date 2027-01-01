// node lists/collect.mjs [seconds]   reads sources.txt, tests, revives, writes out/fast.txt, out/all.txt, out/proxies.txt, out/report.json
import {readFile,writeFile,mkdir} from 'node:fs/promises';
import {isIP} from 'node:net';
import {parse,split,same,rename,through,cloudflare,proxy} from './links.mjs';
import {probe} from './probe.mjs';
import {live} from './live.mjs';
export async function pool(items,n,work,until=Infinity){const out=[];let i=0;await Promise.all(Array.from({length:n},async()=>{while(i<items.length&&Date.now()<until){const k=i++;out[k]=await work(items[k],k);}}));return out;}
const shuffle=(a,r=Math.random)=>{for(let i=a.length-1;i>0;i--){const j=Math.floor(r()*(i+1));[a[i],a[j]]=[a[j],a[i]];}return a;};
/** Dead, encrypted web tunnels behind Cloudflare may still work through another Cloudflare address. */
export const revivable=(c,r)=>r.level<3&&c.security==='tls'&&(c.net==='ws'||c.net==='httpupgrade')&&(c.sni||c.front)&&(!r.ip||cloudflare(r.ip)||r.why==='name not found');
export async function collect({texts,clean,proxies=[],seconds=50,parallel=200,test=probe}){
 const until=Date.now()+seconds*1000,seen=new Map();
 for(const t of texts)for(const l of split(t)){const c=parse(l);if(c&&!seen.has(same(c)))seen.set(same(c),c);}
 // Public SOCKS5 and HTTP proxies can read or change what passes through them; they are kept apart and only a
 // proxy that carried a checked HTTPS download untouched is listed, marked low trust.
 for(const {text,kind} of proxies)for(const l of text.split(/\r?\n/)){const c=proxy(l,kind);if(c&&!seen.has(same(c)))seen.set(same(c),c);}
 const all=shuffle([...seen.values()]),tested=[],revived=[];
 const res=await pool(all,parallel,async c=>{
  const r=await test(c);
  return c.trust==='low'&&r.level===3?test(c):r;
 },Date.now()+seconds*700);
 all.forEach((c,i)=>{if(res[i])tested.push({c,r:res[i]});});
 const dead=tested.filter(x=>revivable(x.c,x.r));
 if(clean.length)await pool(dead,parallel,async x=>{for(const ip of shuffle([...clean]).slice(0,2)){const c=through(x.c,ip),r=await test(c);if(r.level===3){revived.push({c,r});return;}}},until);
 const low=x=>x.c.trust==='low';
 const good=[...tested.filter(x=>!low(x)&&(x.r.level===3||x.r.level>=1&&x.c.net!=='ws'&&x.c.net!=='httpupgrade')),...revived].sort((a,b)=>b.r.level-a.r.level||a.r.ms-b.r.ms);
 const open=tested.filter(x=>low(x)&&x.r.level===3).sort((a,b)=>a.r.ms-b.r.ms||b.r.kbps-a.r.kbps);
 return {found:seen.size,tested:tested.length,revived:revived.length,good,proxies:open};
}
import {limit} from './formats.mjs';
import {appendFile} from 'node:fs/promises';

export async function download(response,max=limit){
 if(!response.ok||Number(response.headers.get('content-length'))>max)throw Error('invalid response');
 const chunks=[];
 let size=0;
 for await(const part of response.body){
  size+=part.length;
  if(size>max)throw Error('oversize');
  chunks.push(part);
 }
 return Buffer.concat(chunks).toString();
}

export function health(rows,previous,now=Date.now()){
 return rows.map(row=>{
  const prior=previous.find(p=>p.url===row.url)?.failedSince;
  const failedSince=row.links>0?null:(Number.isFinite(prior)?prior:now);
  return {...row,failedSince,stale:failedSince!==null&&now-failedSince>=7*86400000};
 });
}

export function outputs(fast,proxies){
 const files={};
 const write=items=>items.map(({c,r},i)=>rename(c,`Public ${c.trust==='low'?'low trust ':''}${i+1} ${c.proto} ${r.ms}ms${c.trust==='low'?' '+r.kbps+'kB/s':''}`)).join('\n')+'\n';
 if(fast.length){
  files['fast.txt']=write(fast.slice(0,150));
  files['all.txt']=write(fast);
 }
 if(proxies.length)files['proxies.txt']=write(proxies.slice(0,300));
 return files;
}

const at=f=>new URL(f,import.meta.url);
async function source(line){
 const [kind,url]=line.includes(' ')?line.split(/\s+/):['share',line];
 try{
  const text=await download(await fetch(url,{signal:AbortSignal.timeout(15000)}));
  const ips=kind==='clean'?[...new Set(text.match(/\b(?:\d{1,3}\.){3}\d{1,3}\b/g))].filter(ip=>isIP(ip)&&cloudflare(ip)):[];
  const links=kind==='clean'?ips.length:kind==='share'?split(text).filter(parse).length:text.split('\n').filter(l=>proxy(l,kind)).length;
  return {kind,text,ips,row:{url,links}};
 }catch{return {kind,text:'',ips:[],row:{url,links:0,error:'download failed'}};}
}

if(process.argv[1]?.endsWith('collect.mjs')){
 const lines=(await readFile(at('sources.txt'),'utf8')).split('\n').map(l=>l.split('#')[0].trim()).filter(Boolean);
 const data=await pool(lines,5,source);
 const previous=process.argv[4]?JSON.parse(await readFile(process.argv[4],'utf8')).sources:[];
 const sources=health(data.map(d=>d.row),previous);
 const stale=sources.filter(s=>s.stale);
 if(process.env.GITHUB_STEP_SUMMARY)await appendFile(process.env.GITHUB_STEP_SUMMARY,
  '### Sources empty or unreachable for at least 7 days\n'+(stale.map(s=>'- '+s.url).join('\n')||'None')+'\n');
 const clean=[...new Set(data.flatMap(d=>d.ips))];
 const texts=data.filter(d=>d.kind==='share').map(d=>d.text);
 const proxies=data.filter(d=>['http','socks5'].includes(d.kind));
 const x=await collect({texts,clean,proxies,seconds:Number(process.argv[2]||50)});
 const fast=[];
 if(process.env.XRAY){
  const ends=Date.now()+Number(process.argv[3]||300)*1000;
  await pool(x.good.slice(0,1500),32,async(g,i)=>{
   const ms=await live(g.c,20000+i,{xray:process.env.XRAY});
   if(Number.isFinite(ms))fast.push({c:g.c,r:{ms}});
  },ends);
  fast.sort((a,b)=>a.r.ms-b.r.ms);
 }
 const files=outputs(fast,x.proxies);
 await mkdir(at('out/'),{recursive:true});
 for(const [name,body] of Object.entries(files))await writeFile(at('out/'+name),body);
 const summary={at:new Date().toISOString(),found:x.found,clean:clean.length,tested:x.tested,answered:x.good.length,full:fast.length,revived:x.revived,proxies:x.proxies.length,sources};
 await writeFile(at('out/report.json'),JSON.stringify(summary,null,1)+'\n');
 console.log(JSON.stringify({...summary,sources:undefined}));
}
