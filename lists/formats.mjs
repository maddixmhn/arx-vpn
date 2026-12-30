import {isIP} from 'node:net';

export const limit=8*1024*1024;
const scalar=v=>typeof v==='string' && v.length<=2048 && !/[\x00-\x1f\x7f]/.test(v);
const map=v=>v && typeof v==='object' && !Array.isArray(v);
const encode=v=>Buffer.from(v).toString('base64');

function share(n,clash){
 if(!map(n)||n.plugin||n.obfs||n['skip-cert-verify']||n['reality-opts'])return;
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
  if(secure)q.set('security','tls');
  if(sni)q.set('sni',sni);
  if(host)q.set('host',host);
  if(net!=='tcp'){q.set('type',net);q.set(net==='grpc'?'serviceName':'path',path);}
  if(n.flow)q.set('flow',n.flow);
 }
 return proto+'://'+auth+'@'+(isIP(server)===6?'['+server+']':server)+':'+port+(q.size?'?'+q:'');
}

// A narrow YAML subset. Never evaluate tags, merge keys, aliases or includes.
function field(obj,line){
 const m=/^([\w-]+):\s*(.*)$/.exec(line);
 if(!m||Object.hasOwn(obj,m[1])||m[1]==='__proto__')throw Error();
 let v=m[2].trim();
 if(!v)v=Object.create(null);
 else if(v.startsWith('"'))v=JSON.parse(v);
 else if(/^'[^']*'$/.test(v))v=v.slice(1,-1);
 else if(/^[!&*|>{[\x27]|\s#/.test(v))throw Error();
 else if(v==='true'||v==='false')v=v==='true';
 return obj[m[1]]=v;
}
function* clashNodes(text){
 let active=false,node,stack,indent;
 for(const line of text.split(/\r?\n/)){
  const s=line.trim(),i=line.length-line.trimStart().length;
  if(!s||s.startsWith('#'))continue;
  if(!i&&!s.startsWith('-')){
   if(node)yield node;
   node=null;
   active=/^proxies:\s*(#.*)?$/.test(s);
   continue;
  }
  if(!active)continue;
  try{
   if(s.startsWith('- ')){
    if(node)yield node;
    node=Object.create(null);
    indent=i;
    stack=[[i,node]];
    const item=s.slice(2).trim();
    if(item.startsWith('{')&&item.endsWith('}')){
     for(const part of item.slice(1,-1).split(','))field(node,part.trim());
    }else stack.push([i+2,field(node,item)]);
   }else if(node){
    while(stack.length&&stack.at(-1)[0]>=i)stack.pop();
    if(i<=indent||stack.length>4||!map(stack.at(-1)?.[1]))throw Error();
    stack.push([i,field(stack.at(-1)[1],s)]);
   }
  }catch{node=null;}
 }
 if(node)yield node;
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
    if(link&&!inside(new URL(link.replace(/^\w+:/,'http:')).hostname.replace(/^\[|\]$/g,'')))result.push(link);
   }catch{}
  }
 }catch{return [];}
 return result;
}
