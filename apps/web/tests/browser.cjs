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
for(const [width,height] of [[320,640],[360,800],[390,844],[768,1024],[1024,768],[1440,900],[1920,1080]]){await page.setViewportSize({width,height});await page.goto(base.replace(/\/$/,'')+'/#create');await page.getByRole('heading',{name:'Criar Código QR'}).waitFor();assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),true,`overflow ${width}`);assert.equal(await page.locator('.preview').getByRole('button',{name:'Descarregar QR'}).isEnabled(),false);if(width<768)assert.ok(await page.locator('.preview').evaluate(e=>e.getBoundingClientRect().top<document.querySelector('.content').getBoundingClientRect().top));if(evidence)await page.screenshot({path:path.join(evidence,`${width}-empty.png`),fullPage:true});}
if(!real)assert.equal(calls,0);await page.getByLabel('Endereço do website *').fill('https://example.com/gqr');await page.getByText('Pré-visualização actualizada',{exact:true}).waitFor({timeout:25000});await page.getByRole('radio',{name:'Wi-Fi'}).check();await page.getByLabel('Nome da rede *').fill('Rede fictícia');await page.getByLabel('Segurança *').selectOption('nopass');assert.equal(await page.getByLabel('Palavra-passe *').count(),0);await page.getByRole('radio',{name:'Link'}).check();assert.equal(await page.getByLabel('Endereço do website *').inputValue(),'https://example.com/gqr');await page.getByRole('button',{name:'Descarregar QR'}).click();await page.getByRole('dialog').waitFor();await page.getByRole('checkbox',{name:'Guardar neste dispositivo'}).check();const [download]=await Promise.all([page.waitForEvent('download'),page.getByRole('dialog').getByRole('button',{name:'Descarregar',exact:true}).click()]);const data=await fs.readFile(await download.path());assert.deepEqual([...data.subarray(0,8)],[137,80,78,71,13,10,26,10]);assert.equal(download.suggestedFilename(),'gqr-url.png');await page.locator('.preview').getByLabel('Formato').selectOption('svg');
await page.locator('.preview').getByRole('button',{name:'Descarregar QR'}).click();
await page.getByRole('checkbox',{name:'Guardar neste dispositivo'}).check();
const [svg]=await Promise.all([page.waitForEvent('download'),page.getByRole('dialog').getByRole('button',{name:'Descarregar',exact:true}).click()]);
assert.match(await fs.readFile(await svg.path(),'utf8'),/<svg[\s>]/);
await page.waitForFunction(()=>!document.querySelector('.preview-actions button:last-child').disabled);
await page.getByRole('link',{name:'Histórico',exact:true}).first().click();
await page.getByText('SVG · PNG',{exact:true}).waitFor();
assert.equal(await page.locator('.history-grid .tile').count(),1);
await page.getByRole('link',{name:'Criar',exact:true}).first().click();
await page.locator('.custom summary').first().click();
await page.getByRole('button',{name:'GQR',exact:true}).click();
assert.equal(await page.getByRole('button',{name:'Desfazer'}).isEnabled(),true);
await page.getByRole('button',{name:'Desfazer'}).click();
// Regression checks for the refinement. Use fictitious inputs only.
await page.getByRole('radio',{name:'Link'}).check();
const address=page.getByLabel('Endereço do website *');
for(const [input,expected] of [['example.com','https://example.com'],['https://example.com','https://example.com'],['http://example.com','http://example.com'],['','']]){
  await address.fill(input);await page.getByRole('button',{name:'Adicionar https://'}).click();assert.equal(await address.inputValue(),expected);
}
const types=[['Texto',{'Texto *':'GQR teste'}],['Wi-Fi',{'Nome da rede *':'Rede de teste','Palavra-passe *':'ficticia123'}],['Contacto',{'Nome completo *':'Teste GQR'}],['Email',{'Destinatário *':'test@example.com'}],['SMS',{'Telefone *':'+258840000000'}],['Telefone',{'Telefone *':'+258840000000'}],['Localização',{'Latitude *':'-25.96','Longitude *':'32.58'}]];
for(const [type,fields] of types){await page.getByRole('radio',{name:type,exact:true}).check();if(type==='Wi-Fi')await page.getByLabel('Segurança *').selectOption('WPA');for(const [label,value] of Object.entries(fields))await page.getByLabel(label,{exact:true}).fill(value);await page.getByText('Pré-visualização actualizada',{exact:true}).waitFor({timeout:25000});if(type==='Wi-Fi'){await page.getByRole('button',{name:'Mostrar palavra-passe'}).click();assert.equal(await page.getByLabel('Palavra-passe *').getAttribute('type'),'text');await page.getByRole('button',{name:'Ocultar palavra-passe'}).click();assert.equal(await page.getByLabel('Palavra-passe *').getAttribute('type'),'password')}}
await page.getByRole('radio',{name:'Link'}).check();await address.fill('https://example.com');
await page.locator('.custom summary').nth(1).click();await page.getByRole('radio',{name:'Arredondado',exact:true}).first().check();await page.getByRole('button',{name:'Desfazer'}).click();assert.equal(await page.getByRole('radio',{name:'Quadrado',exact:true}).first().isChecked(),true);
await page.locator('.custom summary').nth(2).click();await page.getByRole('button',{name:'Cor · #111111'}).click();await page.getByRole('button',{name:'Mais cores'}).click();await page.getByLabel('HEX',{exact:true}).fill('#6D28D9');assert.equal(await page.locator('.color-sample').textContent(),'#6D28D9');await page.getByRole('button',{name:'Aplicar',exact:true}).click();await page.getByRole('button',{name:'Cor · #6D28D9'}).waitFor();await page.getByRole('button',{name:'Desfazer'}).click();
await page.setViewportSize({width:1024,height:768});await page.locator('.custom summary').nth(4).click();await page.getByRole('checkbox',{name:'Activar moldura'}).check();await page.getByLabel('Etiqueta',{exact:true}).fill('Teste');assert.equal(await page.locator('.preview').evaluate(e=>getComputedStyle(e).position),'sticky');assert.ok(await page.locator('.preview').evaluate(e=>e.getBoundingClientRect().bottom<=innerHeight+1));
await page.setViewportSize({width:1440,height:900});await page.getByRole('link',{name:'Modelos',exact:true}).first().click();await page.getByLabel('Categoria').selectOption('logo');assert.equal(await page.locator('.models-grid .tile').count(),3);await page.getByRole('button',{name:'Gen QR · Marca'}).click();await page.getByRole('heading',{name:'Criar Código QR'}).waitFor();await page.locator('.custom summary').nth(3).click();await page.getByLabel('Escala %',{exact:true}).fill('20');await page.getByLabel('Escala %',{exact:true}).press('Tab');assert.equal(await page.getByLabel('Tamanho do logótipo',{exact:true}).inputValue(),'20');
await page.getByRole('link',{name:'Histórico',exact:true}).first().click();await page.getByRole('button',{name:'Activar histórico'}).click();assert.equal(await page.getByText('nullnull',{exact:true}).count(),0);await page.getByRole('button',{name:'Desactivar histórico'}).waitFor();await page.reload();await page.getByRole('button',{name:'Desactivar histórico'}).click();await page.getByRole('link',{name:'Criar',exact:true}).first().click();
await page.locator('.header-actions summary[aria-label="Idioma"]').click();await page.getByRole('button',{name:'EN · English'}).click();
await page.getByRole('heading',{name:'Create QR Code'}).waitFor();
await page.locator('.header-actions summary[aria-label="Theme"]').click();await page.getByRole('group',{name:'Theme'}).getByRole('button',{name:'Dark',exact:true}).click();
assert.equal(await page.locator('html').getAttribute('data-theme'),'dark');
assert.deepEqual(failures,[]);await browser.close();console.log(`Browser: ${real?'Gateway real':'transport mock'}; sete viewports, rascunho, download PNG.`)})().catch(e=>{console.error(e);process.exitCode=1});
