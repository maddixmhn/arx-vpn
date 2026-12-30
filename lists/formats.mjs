import {isIP} from 'node:net';

export const limit=8*1024*1024;
const scalar=v=>typeof v==='string' && v.length<=2048 && !/[\x00-\x1f\x7f]/.test(v);
const map=v=>v && typeof v==='object' && !Array.isArray(v);
const encode=v=>Buffer.from(v).toString('base64');

function share(n,clash){
 if(!map(n)||n.plugin||n.obfs||n['skip-cert-verify'])return;
 const {type,server}=n, port=clash?n.port:n.server_port;
 if(!scalar(server)||!server||server.length>253||(!isIP(server)&&!/^[a-z0-9.-]+$/i.test(server)))return;
 if(!/^\d{1,5}$/.test(String(port))||+port<1||+port>65535||typeof port==='object')return;
 const proto=type==='shadowsocks'?'ss':type;
 if(!['vmess','vless','ss','trojan','hysteria2','tuic'].includes(proto))return;
 const tls=n.tls??(clash?false:{}), tr=n.transport??{};
 if((clash?typeof tls!=='boolean':!map(tls))||!map(tr)||tls.insecure||tls.reality||tls.ech)return;
 const net=(clash?n.network:tr.type)??'tcp';
 if(!['tcp','ws','grpc','httpupgrade'].includes(net))return;
 const opts=clash?(n[net+'-opts']??{}):tr;
 const host=opts.headers?.Host??opts.headers?.host??'',sni=n.servername??n.sni??tls.server_name??'';
 const path=net==='grpc'?(opts.service_name??opts['grpc-service-name']??''):(opts.path??'/');
 const id=['vmess','vless','tuic'].includes(proto)?n.uuid:n.password;
 if(!map(opts)||!id||![id,host,sni,path,n.flow??''].every(scalar))return;
 const secure=clash?tls:tls.enabled;
 if(secure!==undefined&&typeof secure!=='boolean')return;
 if(proto==='vmess'){
  const scy=(clash?n.cipher:n.security)??'auto';
  if(!scalar(scy))return;
  return 'vmess://'+encode(JSON.stringify({v:'2',add:server,port:+port,id,net,host,sni,path,scy,tls:secure?'tls':''}));
 }
 const q=new URLSearchParams();
 let auth=encodeURIComponent(id);
 if(proto==='ss'){
  const method=clash?n.cipher:n.method;
  if(!scalar(method)||!method||method.includes(':')||secure||net!=='tcp')return;
  auth=encode(method+':'+id).replaceAll('+','-').replaceAll('/','_').replace(/=+$/,'');
 }else{
  if(proto==='tuic'){
   if(!scalar(n.password)||!n.password)return;
   auth+=':'+encodeURIComponent(n.password);
  }
  const real=clash?n['reality-opts']:null;
  if(real){ // Reality: the server's public key and short id travel in the link
   const key=real['public-key'],short=real['short-id']??'';
   if(proto!=='vless'||!/^[\w-]{43}$/.test(key??'')||!/^[0-9a-f]{0,16}$/i.test(short)||!sni)return;
   q.set('security','reality');q.set('pbk',key);if(short)q.set('sid',short);
   q.set('fp',scalar(n['client-fingerprint'])&&n['client-fingerprint']||'chrome');
  }else if(secure)q.set('security','tls');
  if(sni)q.set('sni',sni);
  if(host)q.set('host',host);
  if(net!=='tcp'){q.set('type',net);q.set(net==='grpc'?'serviceName':'path',path);}
  if(n.flow)q.set('flow',n.flow);
 }
 return proto+'://'+auth+'@'+(isIP(server)===6?'['+server+']':server)+':'+port+(q.size?'?'+q:'');
}

// A narrow YAML subset. Tags, merge keys, aliases and includes are never evaluated. A field that cannot be
// read is left out; the server it belongs to stays.
const none=Symbol('unread');
function value(v){
 if(v.startsWith('"')){
  const plain=v.replace(/\\U([0-9a-f]{8})/gi,(_,h)=>parseInt(h,16)<=0x10ffff?String.fromCodePoint(parseInt(h,16)):'').replace(/\\x([0-9a-f]{2})/gi,'\\u00$1');
  try{return JSON.parse(plain);}catch{return none;}
 }
 if(v.startsWith("'"))return /^'(?:[^']|'')*'$/.test(v)?v.slice(1,-1).replaceAll("''","'"):none;
 if(/^[!&*|>[\]{}%@`]/.test(v))return none;
 v=v.replace(/\s+#.*$/,'');
 return v==='true'?true:v==='false'?false:v;
}
function put(obj,key,v){
 if(v!==none&&/^[\w-]+$/.test(key)&&key!=='__proto__'&&!Object.hasOwn(obj,key))obj[key]=v;
}
// {name: a, ws-opts: {path: /, headers: {Host: b}}}
function flow(text){
 let at=1;
 const read=depth=>{
  const obj=Object.create(null);
  if(depth>4)throw Error('too deep');
  for(;;){
   while(/[\s,]/.test(text[at]??''))at++;
   if(text[at]==='}'){at++;return obj;}
   const key=/^["']?([\w-]+)["']?\s*:\s*/.exec(text.slice(at,at+80));
   if(!key)throw Error('no key');
   at+=key[0].length;
   if(text[at]==='{'){at++;put(obj,key[1],read(depth+1));continue;}
   if(text[at]==='['){const end=text.indexOf(']',at);if(end<0)throw Error('open list');at=end+1;continue;}
   const v=/^(?:"(?:[^"\\]|\\.)*"|'(?:[^']|'')*'|[^,}]*)/.exec(text.slice(at,at+4096))[0];
   at+=v.length;put(obj,key[1],value(v.trim()));
  }
 };
 return read(0);
}
function* clashNodes(text){
 let active=false,node=null,stack=[],indent=null;
 for(const line of text.split(/\r?\n/)){
  const s=line.trim(),i=line.length-line.trimStart().length;
  if(!s||s.startsWith('#'))continue;
  if(!i&&!s.startsWith('-')){
   if(node)yield node;
   node=null;indent=null;
   active=/^proxies:\s*(#.*)?$/.test(s);
   continue;
  }
  if(!active)continue;
  const item=/^-\s+(.*)$/.exec(s);
  if(item&&(indent===null||i===indent)){
   if(node)yield node;
   indent=i;node=Object.create(null);
   if(item[1].startsWith('{')){try{node=flow(item[1]);}catch{node=null;}continue;}
   stack=[[i,node]];
   pair(node,item[1],i+s.length-item[1].length,stack);
   continue;
  }
  if(!node||s.startsWith('-')||i<=indent)continue;
  while(stack.length>1&&stack.at(-1)[0]>=i)stack.pop();
  if(stack.length<=4)pair(stack.at(-1)[1],s,i,stack);
 }
 if(node)yield node;
}
function pair(obj,s,i,stack){
 const m=/^["']?([\w-]+)["']?:(?:\s+(.*))?$/.exec(s);
 if(!m)return;
 const v=(m[2]??'').trim();
 if(v&&!v.startsWith('#')&&!v.startsWith('{'))return put(obj,m[1],value(v));
 let child=Object.create(null);
 if(v.startsWith('{'))try{child=flow(v);}catch{return;}
 else stack.push([i,child]);
 put(obj,m[1],child);
}
export function structured(text,inside){
 const json=text.startsWith('{')||text.startsWith('[');
 if(!json&&!/^proxies:\s*(?:#.*)?$/m.test(text))return null;
 const result=[];
 try{
  const doc=json?JSON.parse(text):null;
  const nodes=json?(Array.isArray(doc)?doc:doc?.outbounds):clashNodes(text);
  if(json&&!Array.isArray(nodes))return [];
  for(const n of nodes){
   if(result.length>=20000)break;
   try{
    const link=share(n,!json);
    if(link&&!(isIP(n.server)&&inside(n.server)))result.push(link);
   }catch{}
  }
 }catch{return [];}
 return result;
}
