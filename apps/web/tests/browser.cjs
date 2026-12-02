// Opt-in: npm install --no-save --package-lock=false playwright, then install Chromium.
// Run with the dev server already started. Mock transport tests never represent real QR generation.
const engines=require('playwright');
const engine=process.env.GQR_BROWSER||'chromium';
const chromium=engines[engine];
if(!chromium)throw new Error('GQR_BROWSER inválido');
const assert=require('node:assert/strict');
const fs=require('node:fs/promises');
const path=require('node:path');
const base=process.env.GQR_WEB_URL||'http://127.0.0.1:9000';
const png=Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jV1sAAAAASUVORK5CYII=','base64');
(async()=>{const browser=await chromium.launch();const page=await browser.newPage({acceptDownloads:true});const failures=[];page.on('pageerror',e=>failures.push(e.message));let calls=0;const real=process.env.GQR_REAL_API==='1';
if(!real)await page.route('**/v1/qr/**',async route=>{calls++;const p=route.request().postDataJSON();const svg=p.output.format==='svg';await route.fulfill({status:200,contentType:svg?'image/svg+xml':'image/png',body:svg?'<svg xmlns="http://www.w3.org/2000/svg" width="128" height="128"><rect width="128" height="128"/></svg>':png})});
const evidence=process.env.GQR_SCREENSHOTS; if(evidence)await fs.mkdir(evidence,{recursive:true});
for(const [width,height] of [[320,640],[390,844],[768,1024],[1024,768],[1440,900],[1920,1080]]){await page.setViewportSize({width,height});await page.goto(base);await page.getByRole('heading',{name:'Criar Código QR'}).waitFor();assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),true,`overflow ${width}`);assert.equal(await page.locator('.preview').getByRole('button',{name:'Descarregar QR'}).isEnabled(),false);if(evidence)await page.screenshot({path:path.join(evidence,`${width}-empty.png`),fullPage:true});}
if(!real)assert.equal(calls,0);await page.getByLabel('Endereço do website *').fill('https://example.com/gqr');await page.getByText('Pré-visualização actualizada',{exact:true}).waitFor({timeout:25000});await page.getByRole('radio',{name:'Wi-Fi'}).check();await page.getByLabel('Nome da rede *').fill('Rede fictícia');await page.getByLabel('Segurança *').selectOption('nopass');assert.equal(await page.getByLabel('Palavra-passe *').count(),0);await page.getByRole('radio',{name:'Link'}).check();assert.equal(await page.getByLabel('Endereço do website *').inputValue(),'https://example.com/gqr');await page.getByRole('button',{name:'Descarregar QR'}).click();await page.getByRole('dialog').waitFor();const [download]=await Promise.all([page.waitForEvent('download'),page.getByRole('dialog').getByRole('button',{name:'Descarregar',exact:true}).click()]);const data=await fs.readFile(await download.path());assert.deepEqual([...data.subarray(0,8)],[137,80,78,71,13,10,26,10]);assert.equal(download.suggestedFilename(),'gqr-url.png');await page.locator('.preview').getByLabel('Formato').selectOption('svg');
await page.locator('.preview').getByRole('button',{name:'Descarregar QR'}).click();
const [svg]=await Promise.all([page.waitForEvent('download'),page.getByRole('dialog').getByRole('button',{name:'Descarregar',exact:true}).click()]);
assert.match(await fs.readFile(await svg.path(),'utf8'),/<svg[\s>]/);
await page.locator('summary').first().click();
await page.getByRole('button',{name:'GQR',exact:true}).click();
assert.equal(await page.getByRole('button',{name:'Desfazer'}).isEnabled(),true);
await page.getByRole('button',{name:'Desfazer'}).click();
await page.getByLabel('Idioma',{exact:true}).selectOption('en');
await page.getByRole('heading',{name:'Create QR Code'}).waitFor();
await page.getByLabel('Theme',{exact:true}).selectOption('dark');
assert.equal(await page.locator('html').getAttribute('data-theme'),'dark');
assert.deepEqual(failures,[]);await browser.close();console.log(`Browser: ${real?'Gateway real':'transport mock'}; seis viewports, rascunho, download PNG.`)})().catch(e=>{console.error(e);process.exitCode=1});
