import {el,btn,icon,modal,closeModal,toast} from './ui.js';
import {normalizePhone} from './model.js';
let catalogue;
function countries(){
  return catalogue??=(fetch('assets/phone/calling-codes.tsv').then(r=>{
    if(!r.ok)throw new Error('country catalogue');return r.text();
  }).then(raw=>raw.trim().split(/\r?\n/).map(row=>row.split('\t')).filter(([iso,code])=>/^[A-Z]{2}$/.test(iso)&&/^\d+$/.test(code)).map(([iso,code])=>({iso,code}))).catch(e=>{catalogue=null;throw e}));
}
const flag=iso=>String.fromCodePoint(...[...iso].map(c=>0x1f1e6+c.charCodeAt(0)-65));
export function internationalField(input,draft,change){
  let country={iso:draft.phoneCountry||'MZ',code:draft.phoneCode||'258'};
  const local=el('input',{type:'checkbox',checked:draft.phoneLocal===true});
  const prefix=btn([],()=>openPicker(),'phone-prefix',{'aria-label':'País e indicativo'});
  function paint(){prefix.replaceChildren(el('span',{'aria-hidden':'true'},flag(country.iso)),el('span',{},'+'+country.code),icon('chevron',16));prefix.disabled=local.checked}
  function update(){
    draft.phoneRaw=input.value;draft.phoneCountry=country.iso;draft.phoneCode=country.code;draft.phoneLocal=local.checked;
    draft.phone=input.value.trim()?(normalizePhone(input.value,local.checked?'':country.code)??'!'):'';change();
  }
  input.value=draft.phoneRaw??draft.phone??'';
  input.addEventListener('input',update);local.addEventListener('change',()=>{paint();update()});
  async function openPicker(){
    try{
      const list=await countries();
      const names=new Intl.DisplayNames([document.documentElement.lang||'pt'],{type:'region'});
      const search=el('input',{placeholder:'Pesquisar país ou indicativo','aria-label':'Pesquisar país ou indicativo'});
      const results=el('div',{class:'country-results'});
      const sorted=list.map(c=>({...c,name:names.of(c.iso)||c.iso})).sort((a,b)=>a.name.localeCompare(b.name));
      function draw(){
        const q=search.value.trim().toLowerCase();
        results.replaceChildren(...sorted.filter(c=>[c.name,c.iso,'+'+c.code,c.code].some(v=>v.toLowerCase().includes(q))).map(c=>
          btn([el('span',{'aria-hidden':'true'},flag(c.iso)),el('span',{},document.createTextNode(c.name+' · '+c.iso)),el('strong',{},'+'+c.code)],()=>{
            country=c;paint();update();closeModal();input.focus();
          },'country-option',{'aria-pressed':String(c.iso===country.iso)})));
      }
      search.addEventListener('input',draw);draw();
      modal('País e indicativo',el('div',{class:'stack'},search,results));search.focus();
    }catch{toast('Não foi possível carregar a lista de países.')}
  }
  paint();
  return el('div',{class:'stack'},el('div',{class:'phone-control'},prefix,input),el('label',{class:'check'},local,'Número local ou especial'));
}
