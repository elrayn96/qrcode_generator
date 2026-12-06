import test from 'node:test';
import assert from 'node:assert/strict';
import {request,ApiError} from '../js/api.js';
const body={output:{format:'png'}};
test('MIME, magic bytes and retry',async t=>{
  t.mock.method(globalThis,'fetch',async()=>new Response(new Uint8Array([137,80,78,71,13,10,26,10]),{headers:{'Content-Type':'image/png'}}));
  assert.equal((await request('/v1/qr/preview',body)).type,'image/png');
  globalThis.fetch=async()=>new Response('<html>',{headers:{'Content-Type':'text/html'}});
  await assert.rejects(request('/v1/qr/preview',body),e=>e instanceof ApiError&&e.status===502);
  globalThis.fetch=async()=>new Response('{}',{status:429,headers:{'Retry-After':'3','X-Request-ID':'test-1'}});
  await assert.rejects(request('/v1/qr/preview',body),e=>e.status===429&&e.retry>Date.now()&&e.id==='test-1');
});
