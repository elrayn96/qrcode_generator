import {newIdentity} from './model.js';
const DB='gqr-history-v1';
function open(){return new Promise((resolve,reject)=>{const req=indexedDB.open(DB,1);req.onupgradeneeded=()=>req.result.createObjectStore('qr',{keyPath:'id'});req.onsuccess=()=>resolve(req.result);req.onerror=()=>reject(req.error);});}
async function transaction(mode,fn){const db=await open();try{return await new Promise((resolve,reject)=>{const tx=db.transaction('qr',mode);const result=fn(tx.objectStore('qr'));tx.oncomplete=()=>resolve(result?.result);tx.onabort=tx.onerror=()=>reject(tx.error||new Error('storage'));})}finally{db.close()}}
export const list=()=>transaction('readonly',s=>s.getAll());
export const remove=id=>transaction('readwrite',s=>s.delete(id));
export const removeMany=ids=>transaction('readwrite',s=>{for(const id of ids)s.delete(id)});
export const clear=()=>transaction('readwrite',s=>s.clear());
export const update=record=>transaction('readwrite',s=>s.put(record));
export function canSave(payload){return ['url','text'].includes(payload.type)&&!payload.style?.logo;}
export function mergeRecord(previous,payload,blob,name,id,date=Date.now()){
  const item={name,format:payload.output.format,resolution:payload.output.size,date};
  const prior=previous?.exports??(previous?[{name:previous.name,format:previous.payload.output.format,resolution:previous.payload.output.size,date:previous.date}]:[]);
  const exports=[item,...prior].filter((r,i,all)=>all.findIndex(x=>x.name===r.name&&x.format===r.format&&x.resolution===r.resolution)===i).slice(0,30);
  return {id,version:2,name,payload,blob,exports,created:previous?.created??previous?.date??date,date,
    size:blob.size+JSON.stringify({payload,exports}).length*2};
}
export async function save(payload,blob,name,id=newIdentity()){
  if(!canSave(payload))return false;
  const db=await open();try{return await new Promise((resolve,reject)=>{
    const tx=db.transaction('qr','readwrite'),store=tx.objectStore('qr'),req=store.getAll();
    req.onsuccess=()=>{
      const records=req.result,previous=records.find(r=>r.id===id);
      const entry=mergeRecord(previous,payload,blob,name,id);
      if((!previous&&records.length>=50)||records.filter(r=>r.id!==id).reduce((n,r)=>n+r.size,0)+entry.size>25*1024*1024){tx.abort();return}
      store.put(entry);
    };
    tx.oncomplete=()=>resolve(true);tx.onabort=tx.onerror=()=>reject(new Error('storage limit'));
  })}finally{db.close()}
}
