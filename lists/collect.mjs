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
 const res=await pool(all,parallel,c=>test(c),Date.now()+seconds*700);
 all.forEach((c,i)=>{if(res[i])tested.push({c,r:res[i]});});
 const dead=tested.filter(x=>revivable(x.c,x.r));
 if(clean.length)await pool(dead,parallel,async x=>{for(const ip of shuffle([...clean]).slice(0,2)){const c=through(x.c,ip),r=await test(c);if(r.level===3){revived.push({c,r});return;}}},until);
 const low=x=>x.c.trust==='low';
 const good=[...tested.filter(x=>!low(x)&&(x.r.level===3||x.r.level>=1&&x.c.net!=='ws'&&x.c.net!=='httpupgrade')),...revived].sort((a,b)=>b.r.level-a.r.level||a.r.ms-b.r.ms);
 const open=tested.filter(x=>low(x)&&x.r.level===3).sort((a,b)=>a.r.ms-b.r.ms||b.r.kbps-a.r.kbps);
 return {found:seen.size,tested:tested.length,revived:revived.length,good,proxies:open};
}
if(process.argv[1]?.endsWith('collect.mjs')){
 const at=f=>new URL(f,import.meta.url),lines=async f=>(await readFile(at(f),'utf8')).split('\n').map(l=>l.split('#')[0].trim()).filter(Boolean);
 const all=await lines('./sources.txt'),kinds=/^(clean|socks5|http) /,urls=all.filter(l=>!kinds.test(l)),report=[];
 const clean=[...new Set((await Promise.all(all.filter(l=>l.startsWith('clean ')).map(l=>fetch(l.slice(6).trim(),{signal:AbortSignal.timeout(15000)}).then(r=>r.ok?r.text():'').catch(()=>'')))).join('\n').match(/\b(?:\d{1,3}\.){3}\d{1,3}\b/g)||[])].filter(ip=>isIP(ip)&&cloudflare(ip));
 const texts=await Promise.all(urls.map(async u=>{try{const r=await fetch(u,{signal:AbortSignal.timeout(15000)});if(!r.ok)throw Error(r.status);const t=await r.text();report.push({url:u,links:split(t).length});return t;}catch(e){report.push({url:u,error:String(e.message)});return '';}}));
 const fetchList=async u=>{try{const r=await fetch(u,{signal:AbortSignal.timeout(15000)});if(!r.ok)throw Error(r.status);const t=await r.text();report.push({url:u,lines:t.split('\n').length});return t;}catch(e){report.push({url:u,error:String(e.message)});return '';}};
 const proxies=await Promise.all(all.filter(l=>/^(socks5|http) /.test(l)).map(async l=>({kind:l.split(' ')[0],text:await fetchList(l.slice(l.indexOf(' ')+1).trim())})));
 const x=await collect({texts,clean,proxies,seconds:Number(process.argv[2]||50)});
 // With an engine at hand (XRAY), "fast" means: a real page came through, twice.
 let fast=x.good.filter(g=>g.r.level===3);
 if(process.env.XRAY){const ends=Date.now()+Number(process.argv[3]||300)*1000,ok=[];await pool(x.good.slice(0,1500),32,async(g,i)=>{const ms=await live(g.c,20000+i,{xray:process.env.XRAY});if(ms!=null)ok.push({c:g.c,r:{...g.r,level:3,ms}});},ends);fast=ok.sort((a,b)=>a.r.ms-b.r.ms);console.log(`real traffic: ${fast.length} of ${Math.min(1500,x.good.length)}`);}
 const write=l=>l.map((g,i)=>rename(g.c,`ARX ${i+1} ${g.c.proto} ${g.r.ms}ms${g.r.level===3?'':' port only'}`)).join('\n')+'\n';
 await mkdir(at('./out'),{recursive:true});await writeFile(at('./out/proxies.txt'),x.proxies.slice(0,300).map((g,i)=>rename(g.c,`ARX low trust ${i+1} ${g.c.proto} ${g.r.ms}ms ${g.r.kbps}kB/s`)).join('\n')+'\n');await writeFile(at('./out/fast.txt'),write(fast.slice(0,150)));await writeFile(at('./out/all.txt'),write(x.good));
 const summary={at:new Date().toISOString(),found:x.found,clean:clean.length,tested:x.tested,answered:x.good.length,full:fast.length,revived:x.revived,proxies:x.proxies.length,sources:report};
 await writeFile(at('./out/report.json'),JSON.stringify(summary,null,1)+'\n');console.log(JSON.stringify({...summary,sources:undefined}));for(const r of report)console.log(r.links??r.lines??r.error,r.url);
}
