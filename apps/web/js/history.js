const DB='gqr-history-v1';
function open(){return new Promise((resolve,reject)=>{const req=indexedDB.open(DB,1);req.onupgradeneeded=()=>req.result.createObjectStore('qr',{keyPath:'id'});req.onsuccess=()=>resolve(req.result);req.onerror=()=>reject(req.error);});}
async function transaction(mode,fn){const db=await open();try{return await new Promise((resolve,reject)=>{const tx=db.transaction('qr',mode);const result=fn(tx.objectStore('qr'));tx.oncomplete=()=>resolve(result?.result);tx.onabort=tx.onerror=()=>reject(tx.error||new Error('storage'));})}finally{db.close()}}
export const list=()=>transaction('readonly',s=>s.getAll());
export const remove=id=>transaction('readwrite',s=>s.delete(id));
export const removeMany=ids=>transaction('readwrite',s=>{for(const id of ids)s.delete(id)});
export const clear=()=>transaction('readwrite',s=>s.clear());
export const update=record=>transaction('readwrite',s=>s.put(record));
export async function save(payload,blob,name){
  if(payload.type==='wifi'||payload.style?.logo)return false;
  const db=await open();try{return await new Promise((resolve,reject)=>{const tx=db.transaction('qr','readwrite');const store=tx.objectStore('qr');const req=store.getAll();let saved=false;req.onsuccess=()=>{const records=req.result;if(records.some(r=>r.name===name&&JSON.stringify(r.payload)===JSON.stringify(payload))){saved=true;return}const size=blob.size+JSON.stringify(payload).length*2;if(records.length>=50||records.reduce((n,r)=>n+r.size,0)+size>25*1024*1024){tx.abort();return}store.add({id:crypto.randomUUID(),version:1,name,payload,blob,size,date:Date.now()});saved=true};tx.oncomplete=()=>resolve(saved);tx.onabort=tx.onerror=()=>reject(new Error('storage limit'));})}finally{db.close()}
}
