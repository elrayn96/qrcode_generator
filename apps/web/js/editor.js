import {el,btn,field,select,icon,modal,closeModal,toast} from './ui.js';
import {TYPES,fields,validate,payload,fresh,presets,filename,length,gradientValid,addHttps,normalizeURL,newIdentity} from './model.js';
import {Preview,request,download} from './api.js';
import {colorButton} from './colors.js';
import {save,canSave} from './history.js';
import {internationalField} from './phone.js';
import {tr} from './i18n.js';
import {thumbnail} from './thumbnails.js';
import {interpolateColor} from './color-math.js';
export let state=fresh();
export function restore(p,id){undoStyles.length=0;state=fresh();if(id)state.id=id;state.type=p.type;state.drafts[p.type]=structuredClone(p.data);state.style=structuredClone(p.style||state.style);state.output={...state.output,...p.output};state.options={...state.options,...p.options};lastStyle=snapshot();controller.schedule(null,true,true);changed();}
const names=['Link','Texto','Wi-Fi','Contacto','Email','SMS','Telefone','Localização'];
let refs={},url=null,blob=null,status='empty',error=null,openSection='',settings={},exporting=false,exportUntil=0;
const touched=new Set();const priorFills=new Map();
const undoStyles=[];
const snapshot=()=>structuredClone({style:state.style,options:state.options,margin:state.output.margin});
let lastStyle=snapshot();
function remember(){const next=snapshot();if(JSON.stringify(next)===JSON.stringify(lastStyle))return;undoStyles.push(lastStyle);if(undoStyles.length>20)undoStyles.shift();lastStyle=next;}
function undo(){if(!undoStyles.length)return;const prev=undoStyles.pop();state.style=prev.style;state.options=prev.options;state.output.margin=prev.margin;lastStyle=snapshot();priorFills.clear();rerender();changed()}
function sectionHeading(n,label){return el('h2',{class:'section-title'},el('span',{class:'section-number','aria-hidden':'true'},n),label)}
const groupVisuals={'Modelos rápidos':['star','Escolha um design pré-definido'],'Formas e olhos':['shape','Defina os módulos e os marcadores'],'Cores e gradientes':['palette','Personalize as cores do código'],'Logótipo':['image','Adicione a sua identidade'],'Moldura e etiqueta':['frame','Enquadre o seu código'],'Opções avançadas':['settings','Ajuste a leitura e a margem']};
function summary(label){const [symbol,description]=groupVisuals[label];return el('summary',{},el('span',{class:'accordion-symbol'},icon(symbol)),el('span',{class:'accordion-label'},label,el('small',{},description)),el('span',{class:'accordion-chevron'},icon('chevron')))}
const controller=new Preview((next,value)=>{status=next;error=next==='error'?value:null;if(next==='ready'){if(url)URL.revokeObjectURL(url);blob=value;url=URL.createObjectURL(value)}if(next==='empty'){if(url)URL.revokeObjectURL(url);url=null;blob=null}paint()});
export function applyStyle(style){state.style=structuredClone({...fresh().style,...style});state.options.errorCorrection=style.logo?'H':'M';state.output.margin=4;priorFills.clear();changed();}
function changed(force=false){remember();controller.schedule(payload(state,true),settings.auto!==false,force);paint();}
function errorText(e){if(!navigator.onLine)return 'Sem ligação. Tente novamente quando estiver online.';if(e?.name==='TimeoutError'||e?.status===504)return 'Tempo de espera excedido.';return ({400:'Verifique os campos.',422:'O motor rejeitou esta configuração. Reveja o conteúdo ou estilo.',413:'Pedido ou resposta demasiado grande.',415:'Formato não suportado.',401:'Credencial inválida.',403:'Permissão insuficiente.',429:'Limite de pedidos atingido.',503:'Serviço ocupado ou indisponível.'})[e?.status]||'Não foi possível gerar o QR.';}
const statusLabels={empty:'Introduza o conteúdo para pré-visualizar o QR',pending:'Alterações pendentes',loading:'A actualizar…',ready:'Pré-visualização actualizada'};
function paint(){if(!refs.stage?.isConnected)return;const valid=!!payload(state);refs.stage.replaceChildren(url?el('img',{src:url,alt:'Pré-visualização do código QR'}):el('div',{class:'placeholder'},el('img',{class:'empty-brand',src:'assets/brand/genqr-symbol.png',alt:''}),el('p',{},statusLabels.empty)));refs.status.textContent=!navigator.onLine?tr('Sem ligação. Tente novamente quando estiver online.'):state.style.logo&&state.options.errorCorrection!=='H'?tr('O logótipo exige correcção H.'):status==='error'?tr(errorText(error))+(error?.retry>Date.now()?` · ${new Date(error.retry).toLocaleTimeString()}`:''):status==='empty'&&Object.entries(state.drafts[state.type]||{}).some(([k,v])=>!['security','hidden'].includes(k)&&v!=='')?tr('Corrija o conteúdo para actualizar a pré-visualização.'):tr(statusLabels[status]||'');if(url&&status!=='ready')refs.status.append(` · ${tr('imagem desactualizada')}`);refs.status.dataset.error=String(status==='error');refs.status.dataset.state=status;refs.retry.hidden=!['error','pending'].includes(status);refs.download.disabled=!valid||exporting||!navigator.onLine||error?.retry>Date.now()||exportUntil>Date.now();refs.copy.disabled=status!=='ready'||!navigator.clipboard?.write||!globalThis.ClipboardItem;refs.expand.disabled=!url;const undoButton=document.querySelector('#undo-style');if(undoButton)undoButton.disabled=!undoStyles.length;const mobile=document.querySelector('#mobile-download');if(mobile)mobile.disabled=refs.download.disabled;}
window.addEventListener('online',paint);window.addEventListener('offline',paint);
const errLabels={required:'Campo obrigatório.',range:'Valor fora do intervalo.',length:'Limite de caracteres excedido.',url:'Introduza um endereço HTTP ou HTTPS válido.',email:'Email inválido.',invalid:'Valor inválido.'};
function content(){const draft=state.drafts[state.type]??(state.drafts[state.type]={});const controls=[];const finalURL=el('small',{class:'hint',role:'status'});const form=el('div',{class:'fields'});function check(){const {errors}=validate(state.type,draft);const normalized=state.type==='url'?normalizeURL(draft.url??''):null;finalURL.textContent=normalized&&normalized!==draft.url?tr('Endereço final:')+' '+normalized:'';for(const [key,input,msg] of controls){const show=touched.has(`${state.type}:${key}`)&&errors[key];input.setAttribute('aria-invalid',String(!!show));msg.textContent=show?tr(errLabels[show]):''}changed()}
  for(const [key,label,kind,max,required,placeholder] of fields[state.type]){if(key==='password'&&draft.security==='nopass')continue;let input;const international=kind==='tel'&&['phone','sms'].includes(state.type);const value=draft[key]??'';if(kind==='security')input=select([['WPA','WPA/WPA2'],['WEP','WEP (antigo)'],['nopass','Sem palavra-passe']],value,v=>{draft.security=v;if(v==='nopass')delete draft.password;rerender();changed()});else if(kind==='checkbox')input=el('input',{type:'checkbox',checked:value,onchange:e=>{draft[key]=e.target.checked;check()}});else input=el(kind==='textarea'?'textarea':'input',{type:kind==='decimal'?'text':kind,inputmode:kind==='decimal'?'decimal':undefined,placeholder,value,autocomplete:kind==='password'?'off':kind==='url'?'url':undefined,oninput:e=>{if(international)return;draft[key]=e.target.value;if(max)count.textContent=`${length(e.target.value)} / ${max}`;check()},onblur:()=>{touched.add(`${state.type}:${key}`);check()}});const count=el('small',{class:'hint'},max?`${length(String(value))} / ${max}`:'');const msg=el('small',{class:'error',id:`error-${key}`});input.id=`content-${key}`;input.setAttribute('aria-describedby',msg.id);const group=kind==='checkbox'?el('label',{class:'check'},input,label):el('div',{class:`field ${['textarea','url','name','password'].includes(kind)||key==='name'?'wide':''}`},el('label',{for:input.id},label+(required?' *':'')),kind==='password'?passwordControl(input):international?internationalField(input,draft,()=>{count.textContent=`${length(input.value)} / ${max}`;check()}):input,kind==='url'?btn('Adicionar https://',()=>{const next=addHttps(input.value);input.value=next;draft[key]=next;count.textContent=`${length(next)} / ${max}`;touched.add(`${state.type}:${key}`);input.focus();check()},'ghost'):null,kind==='url'?finalURL:null,count,msg);controls.push([key,input,msg]);form.append(group);}
  return el('section',{class:'panel content'},sectionHeading('1','Conteúdo'),el('p',{},'Preencha os campos do tipo seleccionado. * Obrigatório.'),form,state.type==='wifi'?el('p',{class:'hint'},'O QR Wi-Fi contém a palavra-passe. Não será guardado no histórico.'):null);}
function passwordControl(input){const toggle=btn(icon('eye'),()=>{const show=input.type==='password';input.type=show?'text':'password';toggle.replaceChildren(icon(show?'eyeOff':'eye'));toggle.setAttribute('aria-label',tr(show?'Ocultar palavra-passe':'Mostrar palavra-passe'));toggle.setAttribute('aria-pressed',String(show))},'password-toggle',{'aria-label':'Mostrar palavra-passe','aria-pressed':'false'});return el('div',{class:'password-control'},input,toggle)}
function shapeGroup(label,part,variant){return el('div',{class:'stack'},el('h3',{},label),el('div',{class:'choice-grid'},['square','rounded','dots'].map((shape,i)=>el('label',{class:'choice'},el('span',{class:`shape ${shape} ${variant||''}`}),el('input',{type:'radio',name:`shape-${variant||'modules'}`,checked:part.shape===shape,onchange:()=>{part.shape=shape;changed()}}),['Quadrado','Arredondado','Circular'][i]))));}
function number(label,min,max,value,fn,step=1){return field(label,el('input',{type:'number',min,max,step,value,onchange:e=>{const n=Number(e.target.value);if(e.target.value!==''&&Number.isInteger(n)&&n>=min&&n<=max){fn(n);changed()}else e.target.value=value;}}));}
function fillGroup(label,part,key){
  const mode=part.transparent?'transparent':part.gradient?'gradient':part.color?'solid':'inherit';
  const modes=[['solid','Sólido'],['gradient','Gradiente'],...(key==='background'?[['transparent','Transparente']]:key!=='modules'?[['inherit','Herdar']]:[])];
  const body=el('div',{class:'stack'},el('h3',{},label),field('Preenchimento',select(modes,mode,v=>{
    priorFills.set(`${key}:${mode}`,structuredClone(part));delete part.color;delete part.gradient;delete part.transparent;
    const prior=priorFills.get(`${key}:${v}`);
    if(v==='solid')part.color=prior?.color||'#111111';
    if(v==='gradient')part.gradient=prior?.gradient||{type:'linear',angle:45,stops:[{position:0,color:'#6D28D9'},{position:1,color:'#3730A3'}]};
    if(v==='transparent')part.transparent=true;rerender();changed();
  })));
  const alpha=key==='background';
  if(mode==='solid')body.append(colorButton('Cor',part.color,c=>{part.color=c;rerender();changed()},alpha));
  if(mode==='gradient')body.append(gradientEditor(part.gradient,alpha));
  return body;
}
function gradientEditor(g,alpha){
  const edit=()=>{rerender();changed()};
  const track=el('div',{class:'gradient-track'});
  const bar=el('div',{class:'gradient-bar'});
  const markerLayer=el('div',{class:'gradient-markers'});
  const updateBar=()=>{bar.style.background=`linear-gradient(90deg,${g.stops.map(s=>`${s.color} ${s.position*100}%`).join(',')})`};
  function addAt(pos){
    if(g.stops.length>=8)return;
    const i=g.stops.findIndex(s=>s.position>pos);if(i<=0||g.stops.some(s=>Math.abs(s.position-pos)<.005))return;
    const a=g.stops[i-1],b=g.stops[i];g.stops.splice(i,0,{position:pos,color:interpolateColor(a.color,b.color,(pos-a.position)/(b.position-a.position))});edit();
  }
  function addLargest(){let i=0;for(let j=1;j<g.stops.length-1;j++)if(g.stops[j+1].position-g.stops[j].position>g.stops[i+1].position-g.stops[i].position)i=j;addAt((g.stops[i].position+g.stops[i+1].position)/2)}
  const fraction=e=>{const rect=bar.getBoundingClientRect();return Math.round(Math.max(0,Math.min(1,(e.clientX-rect.left)/rect.width))*100)/100};
  bar.addEventListener('click',e=>addAt(fraction(e)));
  g.stops.forEach((s,i)=>{
    const fixed=i===0||i===g.stops.length-1;
    const marker=btn(el('span',{style:`background:${s.color}`}),()=>{},'gradient-marker',{'aria-label':`Ponto ${i+1} · ${Math.round(s.position*100)}%`,title:`${Math.round(s.position*100)}%`});
    marker.style.left=`${s.position*100}%`;
    function move(pos){if(fixed)return;const low=g.stops[i-1].position+.01,high=g.stops[i+1].position-.01;if(high<low)return;s.position=Math.max(low,Math.min(high,pos));marker.style.left=`${s.position*100}%`;updateBar()}
    marker.addEventListener('pointerdown',e=>{if(!fixed){marker.setPointerCapture(e.pointerId);move(fraction(e))}});
    marker.addEventListener('pointermove',e=>{if(marker.hasPointerCapture(e.pointerId))move(fraction(e))});
    marker.addEventListener('pointerup',()=>{if(!fixed)edit()});
    marker.addEventListener('keydown',e=>{if(!fixed&&['ArrowLeft','ArrowRight'].includes(e.key)){e.preventDefault();move(s.position+(e.key==='ArrowLeft'?-1:1)*(e.shiftKey?.05:.01));changed();marker.setAttribute('aria-label',`Ponto ${i+1} · ${Math.round(s.position*100)}%`)}});
    markerLayer.append(marker);
  });
  track.append(bar,markerLayer);updateBar();
  return el('div',{class:'stack'},
    field('Tipo de gradiente',select([['linear','Linear'],['radial','Radial']],g.type,v=>{g.type=v;if(v==='radial')delete g.angle;else g.angle=45;edit()})),
    track,g.type==='linear'?number('Ângulo',0,360,g.angle??0,n=>g.angle=n):null,
    g.stops.map((s,i)=>el('div',{class:'stop-row'},colorButton('Cor',s.color,c=>{s.color=c;edit()},alpha),
      i===0||i===g.stops.length-1?field('Posição %',el('input',{type:'number',value:Math.round(s.position*100),readonly:true})):number('Posição %',Math.floor(g.stops[i-1].position*100)+1,Math.ceil(g.stops[i+1].position*100)-1,Math.round(s.position*100),n=>{s.position=n/100;updateBar()}),
      btn('×',()=>{g.stops.splice(i,1);edit()},'ghost',{'aria-label':'Remover ponto',disabled:i===0||i===g.stops.length-1}))),
    el('div',{class:'row'},btn('Adicionar ponto',addLargest,'',{disabled:g.stops.length>=8}),btn('Inverter cores',()=>{g.stops=g.stops.map((s,i)=>({...s,color:g.stops[g.stops.length-1-i].color}));edit()})));
}
async function logoFile(file){if(!file||file.size>524288)throw new Error('Seleccione uma imagem até 512 KiB.');const bytes=new Uint8Array(await file.arrayBuffer());const png=bytes.slice(0,8).join(',')==='137,80,78,71,13,10,26,10',jpeg=bytes[0]===255&&bytes[1]===216&&bytes[2]===255;if(!png&&!jpeg)throw new Error('Use PNG ou JPEG válido.');const image=await createImageBitmap(file);try{if(image.width>2048||image.height>2048)throw new Error('Imagem demasiado grande.')}finally{image.close()}if(png&&new TextDecoder().decode(bytes).includes('acTL'))throw new Error('PNG animado não suportado.');let data='';for(let i=0;i<bytes.length;i+=8192)data+=String.fromCharCode(...bytes.slice(i,i+8192));return {mediaType:png?'image/png':'image/jpeg',base64:btoa(data),scale:.15,padding:1};}
function logoScale(l){const numberInput=el('input',{type:'number',min:5,max:20,step:1,value:Math.round(l.scale*100),'aria-label':'Escala %'});const slider=el('input',{type:'range',min:5,max:20,step:1,value:Math.round(l.scale*100),'aria-label':'Tamanho do logótipo'});slider.oninput=()=>{numberInput.value=slider.value};slider.onchange=()=>{l.scale=Number(slider.value)/100;changed()};numberInput.onchange=()=>{const n=Number(numberInput.value);if(Number.isInteger(n)&&n>=5&&n<=20){slider.value=n;l.scale=n/100;changed()}else numberInput.value=slider.value};return el('div',{class:'field'},el('strong',{},'Tamanho do logótipo'),el('div',{class:'logo-scale'},slider,numberInput),el('small',{class:'hint'},'5%–20%'))}
let logoMeta=null;
function logoPanel(){
  const msg=el('p',{class:'error',role:'status'});
  async function upload(files){try{
    if(files.length!==1)throw new Error('Seleccione apenas um ficheiro.');
    const file=files[0],logo=await logoFile(file);logoMeta={base64:logo.base64,name:file.name};state.style.logo=logo;
    state.options.errorCorrection='H';rerender();changed();
  }catch(e){msg.textContent=tr(e.message)}}
  const input=el('input',{type:'file',accept:'image/png,image/jpeg',class:'sr-only',onchange:e=>upload(e.target.files),'aria-label':'Escolher imagem'});
  const l=state.style.logo;
  const choose=btn([icon('image'),l?'Substituir':'Escolher imagem'],()=>input.click(),'outline');
  const box=l?el('div',{class:'logo-card'},el('img',{class:'logo-thumb',src:`data:${l.mediaType};base64,${l.base64}`,alt:'Logótipo'}),el('div',{class:'logo-name'},logoMeta?.base64===l.base64?document.createTextNode(logoMeta.name):'Logótipo',el('small',{},'PNG ou JPEG')),choose,btn('Remover',()=>{delete state.style.logo;logoMeta=null;rerender();changed()},'danger')):el('div',{class:'logo-upload'},icon('image',30),el('div',{},el('strong',{},'Adicionar logótipo'),el('small',{},'PNG ou JPEG · Até 512 KiB')),choose);
  box.addEventListener('dragover',e=>e.preventDefault());box.addEventListener('drop',e=>{e.preventDefault();upload(e.dataTransfer.files)});
  return el('div',{class:'stack'},input,box,msg,l?el('div',{class:'logo-options'},logoScale(l),number('Margem (módulos)',0,Math.max(1,l.padding),l.padding,n=>l.padding=n)):null,l?el('p',{class:'hint'},'A correcção H protege melhor o QR com logótipo. Confirme a leitura antes de imprimir.'):null,l&&state.options.errorCorrection!=='H'?btn('Usar H',()=>{state.options.errorCorrection='H';rerender();changed()}):null);
}
let frameDraft={color:'#6D28D9',textColor:'#FFFFFF',position:'bottom',padding:4};
function framePanel(){let f=state.style.frame;return el('div',{class:'stack'},el('label',{class:'check'},el('input',{type:'checkbox',checked:!!f,onchange:e=>{if(e.target.checked)state.style.frame=structuredClone(frameDraft);else{frameDraft=f;delete state.style.frame}rerender();changed()}}),'Activar moldura'),f?el('div',{class:'frame-controls'},field('Posição',select([['top','Superior'],['bottom','Inferior']],f.position,v=>{f.position=v;changed()})),field('Etiqueta',el('input',{value:f.label||'',maxlength:80,oninput:e=>{if(e.target.value)f.label=e.target.value;else delete f.label;changed()}})),el('div',{class:'row frame-suggestions'},...['Digitalize aqui','Visite o website','Ligue-se ao Wi-Fi','Guarde o contacto'].map(s=>btn(s,()=>{f.label=s;rerender();changed()},'ghost'))),colorButton('Moldura',f.color,c=>{f.color=c;rerender();changed()}),colorButton('Texto',f.textColor,c=>{f.textColor=c;rerender();changed()}),number('Padding',0,16,f.padding,n=>f.padding=n)):null);}
export function presetCard(p,apply){
  const preview=el('div',{class:'mini-style',role:'status'},'A aguardar pré-visualização');
  const load=async()=>{preview.replaceChildren(el('span',{},'A carregar…'));try{
    const blob=await thumbnail(p.style,()=>preview.isConnected&&preview.getClientRects().length>0);
    if(!preview.isConnected)return;
    const src=URL.createObjectURL(blob),img=el('img',{src,alt:'Pré-visualização do modelo'});
    img.onload=img.onerror=()=>URL.revokeObjectURL(src);
    preview.replaceChildren(img);
  }catch{if(preview.isConnected)preview.replaceChildren(el('span',{},'Pré-visualização indisponível'),btn('Tentar novamente',load,'ghost'))}};
  const observer=new IntersectionObserver(entries=>{if(entries.some(e=>e.isIntersecting)){observer.disconnect();load()}});
  observer.observe(preview);
  return el('div',{class:'tile'},preview,btn(p.name,()=>apply(p.style),'model-apply'),el('small',{class:'hint'},p.style.logo?'Com logótipo':p.style.modules.gradient?'Gradiente':'Sólido'));
}
function customization(){const groups=[['Modelos rápidos',()=>el('div',{class:'choice-grid'},presets.map(p=>presetCard(p,s=>{applyStyle(s);rerender();toast('Modelo aplicado')})))],['Formas e olhos',()=>el('div',{class:'shape-groups'},shapeGroup('Módulos',state.style.modules),shapeGroup('Olhos exteriores',state.style.eyes.outer,'outer'),shapeGroup('Olhos interiores',state.style.eyes.inner,'inner'))],['Cores e gradientes',()=>el('div',{class:'fill-groups'},fillGroup('Módulos',state.style.modules,'modules'),fillGroup('Olhos exteriores',state.style.eyes.outer,'outer'),fillGroup('Olhos interiores',state.style.eyes.inner,'inner'),fillGroup('Fundo',state.style.background,'background'))],['Logótipo',logoPanel],['Moldura e etiqueta',framePanel],['Opções avançadas',()=>el('div',{class:'stack'},field('Correcção de erro',select([['L','L · Baixa'],['M','M · Média (recomendado)'],['Q','Q · Alta'],['H','H · Muito alta']],state.options.errorCorrection,v=>{state.options.errorCorrection=v;changed()})),el('p',{class:'hint'},'A correcção permite recuperar parte do QR danificado. Níveis superiores aumentam a densidade; use H com logótipo.'),number('Margem silenciosa (módulos)',4,32,state.output.margin,n=>state.output.margin=n),el('p',{class:'hint'},'A margem silenciosa é o espaço vazio à volta do QR. Recomenda-se 4 módulos ou mais para facilitar a leitura.'))]];return el('section',{class:'panel custom'},el('div',{class:'row between'},sectionHeading('2','Personalização'),btn([icon('reset'),'Repor estilo'],()=>{remember();state.style=fresh().style;rerender();changed()},'ghost'),btn([icon('undo'),'Desfazer'],undo,'ghost',{id:'undo-style',disabled:!undoStyles.length})),groups.map(([label,build])=>{const d=el('details',{class:'accordion',open:openSection===label},summary(label),el('div',{class:'accordion-body'},build()));d.addEventListener('toggle',()=>{if(!d.isConnected)return;if(d.open){openSection=label;for(const other of d.parentElement.querySelectorAll('details'))if(other!==d)other.open=false}else if(openSection===label)openSection=''});return d}));}
let stageMode=0;
function previewPanel(){
  const stage=el('div',{class:'stage '+['','dark','checker'][stageMode]});
  const statusNode=el('div',{class:'status',role:'status'});
  const retry=btn('Actualizar',()=>changed(true),'ghost');
  const expand=btn([icon('expand'),'Expandir'],()=>{if(url)modal('Pré-visualização',el('img',{src:url,alt:'QR ampliado',class:'expanded-qr'}))},'ghost');
  const copy=btn([icon('copy'),'Copiar imagem'],async()=>{try{await navigator.clipboard.write([new ClipboardItem({'image/png':blob})]);toast('Imagem copiada')}catch{toast('Não foi possível copiar a imagem')}},'outline full');
  const dl=btn([icon('download'),'Descarregar QR'],exportDialog,'primary full');
  const modes=['Claro','Escuro','Xadrez'].map((label,i)=>btn([icon(['sun','moon','models'][i]),label],()=>{stageMode=i;stage.className='stage '+['','dark','checker'][i];modes.forEach((button,j)=>button.setAttribute('aria-pressed',String(i===j)))},'',{'aria-pressed':String(stageMode===i)}));
  refs={stage,status:statusNode,retry,expand,download:dl,copy};
  const controls=el('div',{class:'preview-extra',id:'preview-extra'},
    el('div',{class:'segment'},modes),el('small',{class:'hint'},'Prévia PNG · 256 px'),
    el('div',{class:'stack'},
      el('div',{class:'preview-controls'},field('Formato',select([['png','PNG'],['svg','SVG']],state.output.format,v=>state.output.format=v)),number('Resolução de exportação',128,2048,state.output.size,n=>state.output.size=n)),
      el('div',{class:'preview-actions'},copy,dl),el('small',{class:'hint'},'Verifique a leitura antes de imprimir.')));
  const toggle=btn(['Opções da pré-visualização',icon('chevron',16)],()=>{
    const opened=controls.classList.toggle('mobile-open');toggle.setAttribute('aria-expanded',String(opened));
  },'mobile-preview-toggle',{'aria-expanded':'false','aria-controls':'preview-extra'});
  return el('aside',{class:'panel preview'},
    el('div',{class:'row between'},el('h2',{class:'section-title'},icon('eye'),'Pré-visualização'),expand),
    statusNode,stage,retry,toggle,controls);
}
function exportDialog(){if(!payload(state)||exporting||exportUntil>Date.now())return;const name=el('input',{value:`gqr-${state.type}`});const format=select([['png','PNG'],['svg','SVG']],state.output.format,v=>state.output.format=v);const size=el('input',{type:'number',min:128,max:2048,value:state.output.size});const keep=el('input',{type:'checkbox',checked:settings.history&&canSave(state),disabled:!canSave(state)});const msg=el('p',{class:'error',role:'status'});let abort;const cancel=btn('Cancelar',()=>{abort?.abort();closeModal()});const confirm=btn('Descarregar',async()=>{if(exporting)return;const n=Number(size.value);if(!Number.isInteger(n)||n<128||n>2048){msg.textContent=tr('Resolução entre 128 e 2048.');return}state.output.size=n;const p=payload(state);if(!p)return;const id=state.id;const file=filename(name.value,p.type,p.output.format);exporting=true;confirm.disabled=true;confirm.textContent=tr('A gerar…');abort=new AbortController();try{const image=await request('/v1/qr/generate',p,abort.signal);if(abort.signal.aborted)return;download(image,file);closeModal();toast('Download iniciado');if(keep.checked){try{await save(p,image,file,id)}catch{toast('Download iniciado; não foi possível guardar no histórico.')}}}catch(e){if(!abort.signal.aborted){msg.textContent=tr(errorText(e));if(e.retry>Date.now()){exportUntil=e.retry;msg.append(' · '+new Date(e.retry).toLocaleTimeString());setTimeout(()=>{paint();confirm.disabled=false},Math.min(2147483647,e.retry-Date.now()+50));}}}finally{exporting=false;confirm.disabled=exportUntil>Date.now();confirm.textContent=tr('Descarregar');paint()}},'primary');modal('Opções de exportação',el('div',{class:'stack'},field('Formato',format),field('Resolução',size),field('Nome do ficheiro',name),el('label',{class:'check'},keep,'Guardar neste dispositivo'),el('small',{class:'hint'},'Apenas Link e Texto sem logótipo podem ser guardados. A moldura pode afectar a dimensão final.'),msg,el('div',{class:'row'},cancel,confirm)));document.querySelector('#dialog').addEventListener('close',()=>abort?.abort(),{once:true});}
let root,initialDefaults=false;
function applyDefaults(){if(['png','svg'].includes(settings.format))state.output.format=settings.format;const size=Number(settings.size);if([256,512,1024,2048].includes(size))state.output.size=size;}
function rerender(){if(root?.isConnected)renderEditor(root,settings)}
export function renderEditor(container,prefs){root=container;settings=prefs;if(!initialDefaults){initialDefaults=true;applyDefaults()}container.replaceChildren(el('div',{class:'intro row between'},el('div',{},el('h1',{},'Criar Código QR'),el('p',{},'Gere, personalize e descarregue o seu código QR em poucos passos.')),btn('Novo QR',()=>modal('Começar um novo QR?',el('div',{class:'row'},btn('Continuar a editar',closeModal),btn('Começar de novo',()=>{undoStyles.length=0;state=fresh();applyDefaults();lastStyle=snapshot();touched.clear();priorFills.clear();openSection='';closeModal();rerender();changed()},'primary'))),'ghost')),el('div',{class:'types',role:'radiogroup','aria-label':'Tipo de QR'},TYPES.map((type,i)=>el('label',{class:'type'},el('input',{type:'radio',name:'type',checked:state.type===type,onchange:()=>{if(state.type!==type){state.id=newIdentity();state.type=type;}rerender();changed()}}),icon(type),names[i]))),el('div',{class:'editor'},content(),previewPanel(),customization()),el('p',{class:'hint',style:'margin-top:16px'},'O conteúdo é enviado ao motor para gerar o QR. O histórico é guardado apenas neste dispositivo, quando activado.'),el('div',{class:'mobile-actions'},btn('Ver QR',()=>refs.stage.scrollIntoView({block:'center'})),btn([icon('download'),'Descarregar QR'],exportDialog,'primary',{id:'mobile-download'})));paint();}
