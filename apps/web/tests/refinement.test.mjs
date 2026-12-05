import test from 'node:test';
import assert from 'node:assert/strict';
import {addHttps,presets,fresh,payload} from '../js/model.js';
import {thumbnail,thumbnailPayload} from '../js/thumbnails.js';
import {uniqueModels} from '../js/model.js';

test('combined catalog removes duplicate classic names',()=>{const remote={name:'Clássico',style:{modules:{shape:'square'}}};assert.deepEqual(uniqueModels([remote,{name:'classico',style:{}},{name:'Aurora',style:{}}]).map(x=>x.name),['Clássico','Aurora']);});

test('HTTPS helper is idempotent and preserves explicit protocols',()=>{
  for(const [input,expected] of [['example.com','https://example.com'],['https://example.com','https://example.com'],['http://example.com','http://example.com'],['',''],['example.com:8080','https://example.com:8080'],['ftp://example.com','ftp://example.com']])assert.equal(addHttps(input),expected);
});
test('each thumbnail uses fixed content and the same style; logos require H',()=>{
  assert.ok(presets.length>=11);
  for(const p of presets){const preview=thumbnailPayload(p.style);assert.equal(preview.data.url,'https://example.com');assert.deepEqual(preview.style,{...fresh().style,...p.style});assert.equal(preview.options.errorCorrection,p.style.logo?'H':'M');const s=fresh();s.drafts.url={url:'https://example.com'};s.style=preview.style;s.options=preview.options;assert.ok(payload(s));}
});
test('thumbnail requests deduplicate and cache successful PNG',async t=>{
  let calls=0;const bytes=new Uint8Array([137,80,78,71,13,10,26,10]);
  t.mock.method(globalThis,'fetch',async()=>{calls++;return new Response(bytes,{headers:{'Content-Type':'image/png'}})});
  const style={modules:{shape:'square',color:'#123456'}};
  const [a,b]=await Promise.all([thumbnail(style),thumbnail(style)]);assert.equal(a,b);assert.equal(await thumbnail(style),a);assert.equal(calls,1);
});
