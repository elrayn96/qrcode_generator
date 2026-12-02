import {el,btn,field,select,icon,modal,closeModal,toast} from './ui.js';
import {renderEditor,applyStyle,restore,presetCard,state} from './editor.js';
import {presets,TYPES,filename} from './model.js';
import {request,download} from './api.js';
import * as history from './history.js';
import {setLanguage,tr} from './i18n.js';
const defaults={theme:'system',lang:'pt',auto:true,history:false};let prefs={...defaults};try{const stored=JSON.parse(localStorage.getItem('gqr-prefs-v1')||'{}');for(const k of Object.keys(defaults))if(typeof stored[k]===typeof defaults[k])prefs[k]=stored[k];}catch{}
const root=document.querySelector('main'),media=matchMedia('(prefers-color-scheme: dark)');
function theme(){document.documentElement.dataset.theme=prefs.theme==='system'?(media.matches?'dark':'light'):prefs.theme;setLanguage(prefs.lang);document.title=tr('Gen QR — Editor de códigos QR');document.querySelector('.skip').textContent=tr('Saltar para o conteúdo')}media.addEventListener('change',theme);
function preference(k,v){prefs[k]=v;try{localStorage.setItem('gqr-prefs-v1',JSON.stringify(prefs))}catch{}theme()}
const routes={create:'Criar',models:'Modelos',history:'Histórico',preferences:'Preferências',help:'Ajuda',developers:'Para programadores',about:'Sobre',privacy:'Privacidade'};let active='create',generation=0;
function link(route,label,ico){return el('a',{href:`#${route}`,'aria-current':active===route?'page':undefined},ico?icon(ico):null,label||routes[route]);}
function menu(){modal('Mais',el('div',{class:'stack'},['preferences','help','about','privacy'].map(r=>btn(routes[r],()=>{closeModal();location.hash=r})),languageControl(),field('Tema',select([['system','Sistema'],['light','Claro'],['dark','Escuro']],prefs.theme,v=>preference('theme',v)))))}
function navigation(){document.querySelector('header').replaceChildren(el('div',{class:'header-inner'},el('a',{href:'#create',class:'brand'},icon('qr',28),'Gen QR'),el('nav',{class:'desktop-nav','aria-label':'Principal'},['create','models','history'].map(r=>link(r,undefined,({create:'plus',models:'models',history:'history'})[r]))),el('div',{class:'row header-actions'},field('Tema',select([['system','Sistema'],['light','Claro'],['dark','Escuro']],prefs.theme,v=>preference('theme',v))),btn(icon('user'),menu,'ghost',{'aria-label':'Mais'}))));document.querySelector('#mobile').replaceChildren(link('create','Início','home'),link('models','Modelos','models'),el('a',{href:'#create',class:'center',onclick:()=>setTimeout(()=>document.querySelector('.content input, .content textarea')?.focus(),0)},icon('plus'),'Criar'),link('history','Histórico','history'),btn([icon('more'),'Mais'],menu));document.querySelector('footer').replaceChildren(el('strong',{},'Gen QR'),el('nav',{},['help','privacy','about','developers'].map(r=>link(r))),el('small',{},'QR estáticos · Sem publicidade · Sem conta obrigatória'))}
const heading=(title,description)=>el('div',{class:'intro'},el('h1',{},title),el('p',{},description));
function useModel(style){applyStyle(style);location.hash='create';toast('Modelo aplicado')}
async function models(rev){
  let remote=[];
  const search=el('input',{placeholder:'Pesquisar modelos','aria-label':'Pesquisar modelos'});
  const category=select([['all','Todos'],['gradient','Gradientes'],['solid','Cores sólidas'],['logo','Com logótipo']], 'all',redraw);
  const grid=el('div',{class:'grid models-grid'}),notice=el('p',{role:'status'},'A carregar catálogo do Gateway…');
  const panel=el('section',{class:'models-page'},heading('Modelos','Comece com um estilo e personalize-o.'),el('div',{class:'model-filters'},search,field('Categoria',category)),notice,grid);
  root.replaceChildren(panel);
  function redraw(){
    const all=[...remote,...presets];
    const matches=all.filter(p=>tr(p.name).toLowerCase().includes(search.value.trim().toLowerCase())&&(category.value==='all'||category.value==='logo'&&p.style.logo||category.value==='gradient'&&p.style.modules.gradient||category.value==='solid'&&!p.style.modules.gradient&&!p.style.logo));
    grid.replaceChildren(...matches.map(p=>el('article',{class:'panel'},presetCard(p,useModel))));
    if(!matches.length)grid.append(el('p',{},'Nenhum modelo encontrado'));
  }
  search.oninput=redraw;redraw();
  async function load(){
    notice.textContent=tr('A carregar catálogo do Gateway…');
    try{const result=await request('/v1/templates');if(!Array.isArray(result))throw new Error('catalogue');if(rev!==generation)return;
      remote=result.filter(p=>['classic','rounded'].includes(p.id)&&['square','rounded'].includes(p.style?.modules?.shape)&&/^#[0-9a-f]{6}$/i.test(p.style?.modules?.color)&&/^#[0-9a-f]{6}$/i.test(p.style?.background?.color)).map(p=>({name:String(p.name),style:{modules:{shape:p.style.modules.shape,color:p.style.modules.color},background:{color:p.style.background.color}}}));
      notice.textContent=tr('Catálogo do Gateway e modelos locais');redraw();
    }catch{if(rev===generation)notice.replaceChildren(el('span',{},'Catálogo do Gateway indisponível. Modelos locais continuam disponíveis.'),btn('Tentar novamente',load,'ghost'))}
  }
  load();
}
function confirmAction(title,fn){modal(title,el('div',{class:'stack'},el('p',{},'Esta operação não pode ser desfeita.'),el('div',{class:'row'},btn('Cancelar',closeModal),btn('Confirmar',async()=>{try{await fn();closeModal();render()}catch{toast('Não foi possível efectuar a operação')}},'danger'))))}
const objectURLs=[];
async function historyPage(rev){
  root.replaceChildren(heading('Histórico','Os seus QR guardados neste dispositivo.'),el('p',{},'A carregar…'));
  try{
    const records=await history.list();
    if(rev!==generation)return;
    const selected=new Set();let selectionMode=false,listMode=false;
    const search=el('input',{placeholder:'Pesquisar pelo nome','aria-label':'Pesquisar histórico'});
    const filter=select([['all','Todos'],...TYPES], 'all',redraw);
    const sort=select([['new','Mais recentes'],['old','Mais antigos'],['name','Nome']],'new',redraw);
    const grid=el('div',{class:'grid history-grid'});
    const actions=el('div',{class:'row'});
    function editRecord(r){
      closeModal();
      modal('Substituir rascunho actual?',el('div',{class:'row'},
        btn('Cancelar',closeModal),btn('Editar',()=>{
          restore(r.payload);closeModal();location.hash='create';render();
        },'primary')));
    }
    function context(r){
      modal(document.createTextNode(r.name),el('div',{class:'stack'},
        btn('Editar',()=>editRecord(r)),
        btn('Duplicar',()=>editRecord(r)),
        btn('Descarregar novamente',()=>{download(r.blob,r.name);closeModal()}),
        btn('Renomear',()=>{
          const name=el('input',{value:r.name.replace(/\.(png|svg)$/i,''),maxlength:80});
          modal('Renomear',el('div',{class:'stack'},field('Nome',name),
            btn('Guardar',async()=>{if(name.value.trim()){await history.update({...r,name:filename(name.value,r.payload.type,r.payload.output.format)});closeModal();render()}},'primary')));
        }),
        btn('Eliminar',()=>{closeModal();confirmAction('Eliminar QR?',()=>history.remove(r.id))},'danger')));
    }
    function redraw(){
      for(const u of objectURLs.splice(0))URL.revokeObjectURL(u);
      grid.className='grid history-grid'+(listMode?' list':'');
      actions.replaceChildren(
        btn(listMode?'Grelha':'Lista',()=>{listMode=!listMode;redraw()}),
        btn(selectionMode?'Cancelar':'Seleccionar',()=>{selectionMode=!selectionMode;selected.clear();redraw()}),
        selectionMode?el('span',{},selected.size):null,
        selectionMode?btn('Eliminar seleccionados',()=>confirmAction('Eliminar seleccionados?',()=>history.removeMany([...selected])),'danger',{disabled:!selected.size}):null);
      const results=records.filter(r=>r.name.toLowerCase().includes(search.value.toLowerCase())&&(filter.value==='all'||r.payload.type===filter.value))
        .sort((a,b)=>sort.value==='name'?a.name.localeCompare(b.name):sort.value==='old'?a.date-b.date:b.date-a.date);
      grid.replaceChildren(...results.map(r=>{
        const u=URL.createObjectURL(r.blob);objectURLs.push(u);
        return el('article',{class:'panel tile'},el('img',{src:u,alt:'QR guardado'}),
          el('strong',{},document.createTextNode(r.name)),
          el('small',{},`${r.payload.type} · ${new Date(r.date).toLocaleDateString(prefs.lang==='en'?'en':'pt-MZ')}`),
          selectionMode?el('label',{class:'check'},el('input',{type:'checkbox',checked:selected.has(r.id),onchange:e=>{if(e.target.checked)selected.add(r.id);else selected.delete(r.id);redraw()}}),'Seleccionar'):btn('Opções',()=>context(r)));
      }));
      if(!results.length)grid.append(el('p',{},records.length?'Nenhum resultado.':'Ainda não existem QR guardados.'));
    }
    search.oninput=redraw;
    root.replaceChildren(heading('Histórico','Os seus QR guardados neste dispositivo.'),
      el('section',{class:'panel history-status'},el('div',{},el('strong',{},prefs.history?'Histórico activo':'Histórico automático desligado.'),el('p',{class:'hint'},'Apenas exportações autorizadas são guardadas neste dispositivo. Wi-Fi e logótipos são excluídos.')),btn(prefs.history?'Desactivar histórico':'Activar histórico',()=>{preference('history',!prefs.history);render()},prefs.history?'':'primary')),
      el('div',{class:'row'},search,filter,sort),actions,grid);
    redraw();
  }catch{if(rev===generation)root.replaceChildren(heading('Histórico','Armazenamento local indisponível.'),btn('Tentar novamente',render))}
}
function preferences(){root.replaceChildren(heading('Preferências','Personalize a experiência neste dispositivo.'),el('section',{class:'panel stack'},el('h2',{},'Aparência'),field('Tema',select([['system','Sistema'],['light','Claro'],['dark','Escuro']],prefs.theme,v=>preference('theme',v))),el('h2',{},'Criação'),el('label',{class:'check'},el('input',{type:'checkbox',checked:prefs.auto,onchange:e=>preference('auto',e.target.checked)}),'Pré-visualização automática'),el('h2',{},'Privacidade local'),el('label',{class:'check'},el('input',{type:'checkbox',checked:prefs.history,onchange:e=>preference('history',e.target.checked)}),'Guardar histórico por defeito'),el('p',{},'QR Wi-Fi e QR com logótipo ficam excluídos.'),btn('Limpar histórico',()=>confirmAction('Eliminar todo o histórico?',history.clear),'danger'),btn('Repor preferências',()=>confirmAction('Repor preferências?',async()=>{prefs={...defaults};try{localStorage.removeItem('gqr-prefs-v1')}catch{}theme()}))));}
const faqs=[['Como criar um QR?','Escolha o tipo, introduza conteúdo válido, personalize e descarregue PNG ou SVG.'],['O QR Wi-Fi contém a palavra-passe?','Sim. Qualquer leitor pode obter as credenciais codificadas. Não partilhe inadvertidamente.'],['PNG ou SVG?','PNG é raster; SVG é vectorial. Verifique a leitura no tamanho final.'],['Logótipos e contraste','Use PNG ou JPEG e mantenha contraste e margem. Correcção H pode ajudar, mas não garante leitura.'],['Offline e limites','A geração precisa do Gateway. Se existir limite de pedidos, respeite o prazo indicado.'],['Histórico','Opcional e local. Pode apagar os registos nas preferências.']];
function info(){const sections={help:[heading('Ajuda','Respostas sobre criação e exportação.'),el('section',{class:'panel'},faqs.map(([q,a])=>el('details',{class:'accordion'},el('summary',{},q),el('p',{},a))))],developers:[heading('Para programadores','Portal independente'),el('section',{class:'panel'},el('p',{},'A documentação técnica encontra-se numa aplicação separada. O endereço de produção será definido posteriormente.'),el('a',{href:'https://github.com/elrayn96/qrcode_generator'},'Repositório GitHub'))],about:[heading('Sobre o Gen QR','Editor gratuito de códigos QR estáticos.'),el('section',{class:'panel'},el('p',{},'Interface HTML, CSS e JavaScript; Gateway Go e motor Python. O projecto é desenvolvido em fases.'),el('a',{href:'https://github.com/elrayn96/qrcode_generator'},'Repositório GitHub'))],privacy:[heading('Privacidade','Controlo sobre os seus dados.'),el('section',{class:'panel'},el('p',{},'O conteúdo e estilo são enviados ao Gateway para geração. O projecto não prevê guardar conteúdo QR ou imagens no Firestore.'),el('p',{},'O histórico é opcional e guardado no navegador; outros utilizadores do dispositivo podem aceder aos dados. Pode limpar o histórico. Wi-Fi e imagens de logótipo não são persistidos.'),el('p',{},'Não usamos publicidade ou analytics nesta interface. Preferências locais funcionam quando a aplicação já está carregada; não existe garantia de geração offline.'))]};root.replaceChildren(el('div',{class:'info-page'},sections[active],link('create','Criar QR')))}
function languageControl(){return field('Idioma',select([['pt','Português'],['en','English']],prefs.lang,v=>{preference('lang',v);render()}))}
function render(){const rev=++generation;for(const u of objectURLs.splice(0))URL.revokeObjectURL(u);const path=location.hash.slice(1);active=Object.hasOwn(routes,path)?path:'create';root.classList.toggle('secondary-page',active!=='create'&&active!=='models');navigation();document.querySelector('.header-actions').prepend(languageControl());document.querySelector('#mobile').setAttribute('aria-label',tr('Navegação móvel'));switch(active){case'create':renderEditor(root,prefs);break;case'models':models(rev);break;case'history':historyPage(rev);break;case'preferences':preferences();root.querySelector('.panel').prepend(languageControl());break;default:info()}}
window.addEventListener('hashchange',()=>{render();root.focus();window.scrollTo(0,0)});theme();render();
