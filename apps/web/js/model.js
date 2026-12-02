export const TYPES = ['url','text','wifi','vcard','email','sms','phone','geo'];
export const fields = {
  url:[['url','Endereço do website','url',2048,true,'https://example.com']],
  text:[['text','Texto','textarea',2048,true]],
  wifi:[['ssid','Nome da rede','text',32,true],['security','Segurança','security',0,true],['password','Palavra-passe','password',128,true],['hidden','Rede oculta','checkbox']],
  vcard:[['name','Nome completo','text',256,true],['phone','Telefone','tel',40],['email','Email','email',254],['organization','Organização','text',256]],
  email:[['address','Destinatário','email',254,true],['subject','Assunto','text',256],['body','Mensagem','textarea',2048]],
  sms:[['phone','Telefone','tel',40,true],['message','Mensagem','textarea',1024]],
  phone:[['phone','Telefone','tel',40,true]],
  geo:[['latitude','Latitude','decimal',0,true,'-25.9655'],['longitude','Longitude','decimal',0,true,'32.5832']]
};
export const fresh = () => ({type:'url',drafts:{wifi:{security:'WPA',hidden:false}},style:{modules:{shape:'square',color:'#111111'},eyes:{outer:{shape:'square'},inner:{shape:'square'}},background:{color:'#FFFFFF'}},output:{format:'png',size:1024,margin:4},options:{errorCorrection:'M'}});
export const length = s => [...s].length;
export function validate(type,raw) {
  const data={}, errors={};
  for(const [key,,kind,max,required] of fields[type]) {
    if(key==='password'&&raw.security==='nopass')continue;
    const value=raw[key]??'';
    if(kind==='checkbox'){data[key]=Boolean(value);continue;}
    if(value===''){if(required)errors[key]='required';continue;}
    if(kind==='decimal'){
      const limit=key==='latitude'?90:180;
      const n=Number(String(value).replace(',','.'));
      if(!/^[+-]?(?:\d+(?:[.,]\d*)?|[.,]\d+)$/.test(String(value))||!Number.isFinite(n)||Math.abs(n)>limit)errors[key]='range';else data[key]=n;
      continue;
    }
    if(max&&length(value)>max)errors[key]='length';
    else if(kind==='url'&&(!/^https?:\/\/[^\s]+$/.test(value)||!validURL(value)))errors[key]='url';
    else if(kind==='email'&&!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value))errors[key]='email';
    else if(kind==='security'&&!['WPA','WEP','nopass'].includes(value))errors[key]='invalid';
    else data[key]=value;
  }
  return {data,errors,valid:!Object.keys(errors).length};
}
function validURL(value){try{return Boolean(new URL(value).hostname)}catch{return false}}
export function addHttps(value){const trimmed=String(value).trim();if(!trimmed||/^https?:\/\//i.test(trimmed)||/^[a-z][a-z0-9+.-]*:\/\//i.test(trimmed))return value;const candidate='https://'+trimmed;return validate('url',{url:candidate}).valid?candidate:value;}
export function payload(state,preview=false){
  const result=validate(state.type,state.drafts[state.type]??{});
  if(!result.valid)return null;
  const fills=[state.style.modules,state.style.eyes?.outer,state.style.eyes?.inner,state.style.background];
  if(fills.some((part,i)=>part?.gradient&&!gradientValid(part.gradient,i===3)))return null;
  if(state.style.logo&&state.options.errorCorrection!=='H')return null;
  if(!Number.isInteger(state.output.size)||state.output.size<128||state.output.size>2048||!Number.isInteger(state.output.margin)||state.output.margin<4||state.output.margin>32)return null;
  return structuredClone({type:state.type,data:result.data,style:state.style,output:{...state.output,...(preview?{format:'png',size:256}:{})},options:state.options});
}
export function filename(name,type,format){const safe=String(name||`gqr-${type}`).normalize('NFC').replace(/[^\p{L}\p{N}_-]+/gu,'-').replace(/^-+|-+$/g,'').slice(0,80);return `${safe||`gqr-${type}`}.${format}`;}
export function gradientValid(g,alpha=false){return ['linear','radial'].includes(g.type)&&g.stops.length>=2&&g.stops.length<=8&&g.stops.every((s,i)=>Number.isFinite(s.position)&&s.position>=0&&s.position<=1&&(!i||s.position>g.stops[i-1].position)&&(alpha?/^#[0-9a-f]{6}([0-9a-f]{2})?$/i:/^#[0-9a-f]{6}$/i).test(s.color))&&(g.type==='radial'||Number.isInteger(g.angle)&&g.angle>=0&&g.angle<=360);}
export const presets=[['Clássico','square','#111111','#FFFFFF'],['GQR','rounded',['#6D28D9','#3730A3',45],'#FFFFFF'],['Oceano','dots',['#0E7490','#172554',90],'#ECFEFF'],['Floresta','rounded','#166534','#F0FDF4'],['Elegante','square','#78350F','#FFFBEB'],['Monocromático','dots','#334155','#F1F5F9']].map(([name,shape,color,bg])=>({name,style:{modules:{shape,...(Array.isArray(color)?{gradient:{type:'linear',angle:color[2],stops:[{position:0,color:color[0]},{position:1,color:color[1]}]}}:{color})},background:{color:bg}}}));
// Original Gen QR demonstration mark, generated locally from geometric primitives.
const demoLogo={mediaType:'image/png',base64:'iVBORw0KGgoAAAANSUhEUgAAACgAAAAoCAIAAAADnC86AAAAp0lEQVR4nGP8//8/w0AApgGxdURazILGz9O8RVDPpOtqlOtC8TEx+jGVkadr0AQ1BGAGJgTg9xxJukZeqh61eNRimgHs+ZjIwogSXYMjqHEVPWgATRl5uhhHWyDD3mIqtECwaiGY4qjQAiEPDJqghgDyWiAkgZGXqgdZHJMEiCyrqW8xLuBieRpNZM9xUzh7NI4hgIr5FRcYHEFNXluCPDDaAhn+FgMADQ85N0svDAAAAAAASUVORK5CYII=',scale:.12,padding:1};
presets.push(
  {name:'Corporativo',style:{modules:{shape:'square',color:'#172554'},background:{color:'#FFFFFF'}}},
  {name:'Minimalista',style:{modules:{shape:'square',color:'#111827'},background:{color:'#F8FAFC'}}},
  {name:'Ametista',style:{modules:{shape:'rounded',gradient:{type:'linear',angle:90,stops:[{position:0,color:'#581C87'},{position:1,color:'#312E81'}]}},background:{color:'#FAF5FF'}}},
  {name:'Gen QR · Marca',style:{modules:{shape:'square',color:'#4C1D95'},background:{color:'#FFFFFF'},logo:demoLogo}},
  {name:'Gen QR · Moderno',style:{modules:{shape:'rounded',color:'#312E81'},background:{color:'#FFFFFF'},logo:{...demoLogo,scale:.10}}}
);
