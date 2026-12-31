// node lists/health.mjs [previous health.json]   Does each source of the catalogue still give servers that carry real traffic?
// Writes out/health.json. The app may only hide a source because of it; the file can never add one, so it needs no signature.
import {readFile,writeFile,mkdir} from 'node:fs/promises';
import {parse,split,proxy} from './links.mjs';
import {pool,download} from './collect.mjs';
import {probe} from './probe.mjs';
import {live} from './live.mjs';

const TRY=24;
export const sample=(a,n,r=Math.random)=>{const x=[...a];for(let i=x.length-1;i>0;i--){const j=Math.floor(r()*(i+1));[x[i],x[j]]=[x[j],x[i]];}return x.slice(0,n);};
/** state: works, silent (hide it), unsure (not enough proof to hide it) */
export function judge(now,before={},at=Date.now()){
 const none=now.error||now.tried>=5&&now.works===0||now.empty;
 const row={url:now.url,servers:now.servers,tried:now.tried,works:now.works};
 if(now.works>0)return {...row,state:'works'};
 if(!none)return {...row,state:'unsure'};
 const since=before.since||new Date(at).toISOString();
 // One bad look can be our own network. Hide only what failed at least twice, five hours apart or more.
 return {...row,since,state:at-Date.parse(since)>=5*36e5?'silent':'unsure'};
}
async function look(s,i){
 let text;try{text=await download(await fetch(s.url,{signal:AbortSignal.timeout(20000)}));}catch{return {url:s.url,servers:0,tried:0,works:0,error:true};}
 const low=s.kind==='socks5'||s.kind==='http',all=low?text.split('\n').map(l=>proxy(l,s.kind)).filter(Boolean):split(text).map(parse).filter(Boolean);
 if(!all.length)return {url:s.url,servers:0,tried:0,works:0,empty:!text.trim()};
 let works=0;const some=sample(all,TRY);
 await pool(some,8,async(c,k)=>{try{if(low?(await probe(c)).level===3:Number.isFinite(await live(c,30000+i*TRY+k,{xray:process.env.XRAY})))works++;}catch{/* counts as not working */}});
 return {url:s.url,servers:all.length,tried:some.length,works};
}
if(process.argv[1]?.endsWith('health.mjs')){
 const list=JSON.parse(await readFile(new URL('../content/catalogue.json',import.meta.url),'utf8')).sources;
 const old=process.argv[2]?JSON.parse(await readFile(process.argv[2],'utf8')).sources:[];
 const rows=(await pool(list,4,look)).map(r=>judge(r,old.find(o=>o.url===r.url)));
 await mkdir(new URL('out/',import.meta.url),{recursive:true});
 await writeFile(new URL('out/health.json',import.meta.url),JSON.stringify({at:new Date().toISOString(),sources:rows},null,1)+'\n');
 for(const r of rows)console.log(`${r.state}\t${r.works}/${r.tried}\t${r.servers}\t${list.find(s=>s.url===r.url).name}`);
}
