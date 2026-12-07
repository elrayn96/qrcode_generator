const MAX=32*1024*1024;
export class ApiError extends Error{constructor(status,retry,id){super(`HTTP ${status}`);this.status=status;this.retry=retry;this.id=id;}}
export function retryTime(value,now=Date.now()){if(!value)return 0;const n=Number(value);return Number.isFinite(n)&&n>=0?now+n*1000:Math.max(now,Date.parse(value)||0);}
export async function request(path,body,signal){
  const timer=AbortSignal.timeout(20000);
  const response=await fetch(path,{method:body?'POST':'GET',headers:body?{'Content-Type':'application/json'}:{},body:body?JSON.stringify(body):undefined,signal:signal?AbortSignal.any([signal,timer]):timer,credentials:'omit',cache:'no-store'});
  if(!response.ok)throw new ApiError(response.status,retryTime(response.headers.get('Retry-After')),response.headers.get('X-Request-ID')?.replace(/[^a-zA-Z0-9-]/g,'').slice(0,80));
  if(Number(response.headers.get('Content-Length'))>MAX)throw new ApiError(413);
  const expected=body?(body.output.format==='svg'?'image/svg+xml':'image/png'):'application/json';
  if(response.headers.get('Content-Type')?.split(';')[0]!==expected)throw new ApiError(502);
  const reader=response.body.getReader();let total=0;const chunks=[];
  try{while(true){const {done,value}=await reader.read();if(done)break;total+=value.length;if(total>MAX){await reader.cancel();throw new ApiError(413)}chunks.push(value)}}finally{reader.releaseLock()}
  const blob=new Blob(chunks,{type:expected});
  if(body&&expected==='image/png'){const bytes=new Uint8Array(await blob.slice(0,8).arrayBuffer());if(bytes.join(',')!=='137,80,78,71,13,10,26,10')throw new ApiError(502)}
  return body?blob:JSON.parse(await blob.text());
}
export class Preview {
  constructor(onChange,send=request,delay=450){Object.assign(this,{onChange,send,delay,revision:0,key:null,until:0});}
  schedule(body,automatic=true,force=false){
    const key=body?JSON.stringify(body):null;if(!force&&key===this.key)return;
    this.key=key;clearTimeout(this.timer);this.controller?.abort();const revision=++this.revision;
    if(!body){this.onChange('empty');return;}
    if(!automatic){this.onChange('pending');return;}
    if(Date.now()<this.until){this.onChange('error',new ApiError(429,this.until));return;}
    this.onChange('pending');this.timer=setTimeout(async()=>{const controller=new AbortController();this.controller=controller;this.onChange('loading');try{const blob=await this.send('/v1/qr/preview',body,controller.signal);if(revision===this.revision)this.onChange('ready',blob)}catch(e){if(revision===this.revision){this.until=e.retry||0;this.onChange('error',e)}}},force?0:this.delay);
  }
}
export function download(blob,name){const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download=name;a.click();setTimeout(()=>URL.revokeObjectURL(url),30000);}
