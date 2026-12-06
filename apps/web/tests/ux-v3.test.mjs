import test from 'node:test';
import assert from 'node:assert/strict';
import {fresh,normalizeURL,normalizePhone,payload,presets} from '../js/model.js';
import {canSave,mergeRecord} from '../js/history.js';

test('smart links preserve path, query, fragment and explicit scheme',()=>{
  for(const [raw,expected] of [
    ['google.com','https://google.com'],['www.google.com','https://www.google.com'],
    ['github.com/elrayn96?a=b#c','https://github.com/elrayn96?a=b#c'],
    ['http://localhost:9000/a','http://localhost:9000/a'],['example.com:8080','https://example.com:8080'],
    ['https://xn--bcher-kva.de/a','https://xn--bcher-kva.de/a']
  ]) assert.equal(normalizeURL(raw),expected);
  for(const invalid of ['javascript:alert(1)','ftp://example.com','hello world','arbitrary','https://user@example.com','example.com:65536','https://','https://example..com','https://bücher.de'])assert.equal(normalizeURL(invalid),null,invalid);
  const s=fresh();s.drafts.url={url:'example.com/foo'};assert.equal(payload(s).data.url,'https://example.com/foo');
});
test('international phone has one prefix and SMS body stays intact',()=>{
  assert.equal(normalizePhone('84 000 0000','258'),'+258840000000');
  assert.equal(normalizePhone('+258 84 000 0000','258'),'+258840000000');
  assert.equal(normalizePhone('123'),'123');
  assert.equal(normalizePhone('abc','258'),null);
  const s=fresh();s.type='sms';s.drafts.sms={phone:'+258840000000',message:'Olá\nTeste'};
  assert.deepEqual(payload(s).data,{phone:'+258840000000',message:'Olá\nTeste'});
});
test('history identity not derived from content; grouped formats and bounded metadata',()=>{
  const s=fresh();s.drafts.url={url:'example.com'};const p=payload(s);
  const png=new Blob(['demo']);const one=mergeRecord(null,p,png,'a.png',s.id,10);
  s.output.format='svg';s.output.size=512;const two=mergeRecord(one,payload(s),new Blob(['svg']),'a.svg',s.id,20);
  assert.equal(two.id,one.id);assert.equal(two.created,10);assert.deepEqual(two.exports.map(e=>e.format),['svg','png']);
  assert.notEqual(fresh().id,s.id);assert.equal(canSave(p),true);
  for(const type of ['wifi','phone','sms','vcard','email','geo'])assert.equal(canSave({...p,type}),false);
  assert.equal(canSave({...p,style:{logo:{}}}),false);
});
test('new templates contain structural variation in real payloads',()=>{
  const executive=presets.find(p=>p.name==='Executivo').style;
  const creative=presets.find(p=>p.name==='Criativo Multicor').style;
  assert.equal(executive.frame.position,'bottom');assert.notEqual(executive.eyes.outer.shape,executive.eyes.inner.shape);
  assert.equal(creative.modules.gradient.type,'radial');assert.equal(creative.modules.gradient.stops.length,3);
});
