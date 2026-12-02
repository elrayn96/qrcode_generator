import {request} from './api.js';
import {fresh} from './model.js';
// Only fixed demonstration content; no user content or durable storage.
const cache=new Map(),pending=new Map();let tail=Promise.resolve(),blockedUntil=0;
export function thumbnailPayload(style){return {type:'url',data:{url:'https://example.com'},style:{...fresh().style,...style},output:{format:'png',size:256,margin:4},options:{errorCorrection:style.logo?'H':'M'}};}
export function thumbnail(style,visible=()=>true){
  const body=thumbnailPayload(style),key=JSON.stringify(body);
  if(cache.has(key))return Promise.resolve(cache.get(key));
  if(pending.has(key))return pending.get(key);
  const task=tail.then(async()=>{
    if(!visible())throw new Error('hidden');
    if(Date.now()<blockedUntil)throw new Error('retry');
    try{const blob=await request('/v1/qr/preview',body);if(cache.size>=40)cache.delete(cache.keys().next().value);cache.set(key,blob);return blob;}catch(e){if(e.retry)blockedUntil=e.retry;throw e;}
  });
  tail=task.catch(()=>{});pending.set(key,task);task.finally(()=>pending.delete(key)).catch(()=>{});return task;
}
