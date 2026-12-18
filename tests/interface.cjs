// Run with Node 20+ and Playwright installed. No external network is used.
const { chromium } = require('playwright');
const path = require('node:path');
const assert = require('node:assert/strict');
(async () => {
  const browser = await chromium.launch({
    executablePath: process.env.CHROME_BIN || undefined,
    args: process.env.NYX_LOW_MEMORY ? ['--disable-gpu','--in-process-gpu','--single-process','--no-proxy-server'] : []
  });
  try {
    const page = await browser.newPage({viewport:{width:400,height:840},hasTouch:true,isMobile:true});
    const errors = [];
    page.on('pageerror', e => errors.push(e.message));
    page.setDefaultTimeout(5000);
    await page.route('**/*', route => {
      const url = new URL(route.request().url());
      if (url.hostname !== 'nyxbox.invalid') return route.abort();
      return route.fulfill({ path:path.resolve(__dirname,'../app/src/main/assets',path.basename(url.pathname)) });
    });
    await page.addInitScript(() => {
      window.commandsSent=[];
      window.Nyx={send:(cmd,payload)=>commandsSent.push([cmd,JSON.parse(payload)])};
    });
    await page.goto('https://nyxbox.invalid/index.html');
    const click = async (cmd,arg,scope='') => page.locator(scope+' [data-do="'+cmd+'"]'+(arg==null?'':'[data-a="'+arg+'"]')).first().click();
    const call = (name,arg) => page.evaluate(([n,v])=>receive(n,v),[name,arg]);
    const last = () => page.evaluate(()=>commandsSent.filter(([key])=>key!=='texture').at(-1));
    const value = f => page.evaluate(f);
    await page.fill('#nick','Nox <&>');
    await click('begin');
    assert.equal(await page.locator('.hero').count(),3);
    await click('feature','demo:0');
    const [cmd,data] = await last();
    assert.equal(cmd,'start');
    assert.equal(data.queue.length,3);
    const base={format:'OPUS',idx:0,dur:40000,ms:10000,play:true,playing:true,speed:1,repeat:0};
    await call('state',{...base,queue:data.queue});
    await click('player');
    assert.equal(await page.locator('#pos').innerText(),'0:10');
    assert.equal(await page.locator('#cover.immersive').count(),1);
    assert.doesNotMatch(await page.locator('#player').innerText(),/YouTube|OPUS|kbps|Reproduciendo/i);
    await page.evaluate(()=>window.previousCover=document.querySelector('#cover'));
    await call('state',{...base,playing:false,waiting:true});
    assert.ok(await value(()=>window.previousCover===document.querySelector('#cover')));
    await call('state',base);
    await click('likeNow',null,'#player');
    assert.equal(await value(()=>db.likes.length),1);
    await click('next',null,'#player');
    assert.equal((await last())[0],'next');
    await call('state',{...base,idx:1});
    assert.equal(await page.locator('.trackTitle').innerText(),'Marea baja');
    await click('queue',null,'#player');
    await click('raise','2');
    assert.deepEqual(await last(),['move',{i:2,to:1}]);
    await click('close');
    await click('lyrics',null,'#player');
    await call('lrc',{id:'demo:1',text:'[00:02.00]A\n[00:08.00]B\n[00:19.00]C'});
    assert.equal(await page.locator('.lyric.active').textContent(),'B');
    await click('line','19');
    assert.deepEqual(await last(),['seek',{ms:19000}]);
    await click('close');
    await click('looks',null,'#player');
    await click('style','poster');
    await click('style','classic');
    await click('face','serif');
    await click('tempo','0');
    assert.ok(await value(()=>document.body.classList.contains('still')));
    await click('tempo','1');
    await click('face','sans');
    await click('style','vinyl');
    assert.equal(await page.locator('#cover.vinyl').count(),1);
    await click('close');
    await click('minimize');
    await click('tab','library');
    await click('newList');await page.fill('#name','Viaje');await click('confirmName');
    await click('pickTracks');await click('pickOne','0');await click('close');
    assert.equal(await value(()=>db.lists[0].tracks.length),1);
    await click('tab','search');
    await page.fill('#query','Aurora');await click('submit');
    assert.doesNotMatch(await page.locator('main').innerText(),/YouTube|Buscando en|SoundCloud|Bandcamp/i);
    const pending=await last();
    assert.equal(pending[0],'search');
    await call('search',{token:pending[1].token-1,data:data.queue});
    assert.equal(await page.locator('#results .row').count(),0);
    await call('search',{token:pending[1].token,data:[{...data.queue[0],title:'<b>Hola</b>'}]});
    assert.equal(await page.locator('#results strong').textContent(),'<b>Hola</b>');
    const countBefore=await value(()=>commandsSent.filter(([cmd])=>cmd==='search').length);
    await click('submit');
    assert.equal(await value(()=>commandsSent.filter(([cmd])=>cmd==='search').length),countBefore);
    await page.fill('#query','orbita violeta');await click('submit');
    assert.equal(await page.locator('#results .row').count(),1);
    const searchToken=(await last())[1].token;
    await call('search',{token:searchToken,error:true});
    assert.equal(await page.locator('#results .row').count(),1);
    assert.equal(await page.locator('.retrySearch').count(),1);
    await click('tab','user');
    assert.equal(await page.locator('.profile strong').textContent(),'Nox <&>');
    await click('avatar');await click('photo','2');
    assert.equal(await value(()=>db.avatar),2);
    await click('eq');await click('preset','Rock');
    assert.equal((await last())[0],'eq');
    await click('close');
    await click('data');await click('export');
    const backup=JSON.parse((await last())[1].data);
    assert.equal(backup.data.lists[0].name,'Viaje');
    await click('close');
    await call('csv',{text:'Track Name,Artist Name(s)\n"Órbita violeta","Luma Norte"\n"Song, with comma",Other'});
    assert.equal(await value(()=>csvFound.length),1);
    assert.equal(await value(()=>csvMissing[0]),'Song, with comma Other');
    await click('csvSave');await click('confirmName');
    assert.equal(await value(()=>db.lists.length),2);
    await page.reload();
    assert.equal(await value(()=>db.likes.length),1);
    assert.equal(await value(()=>db.style),'vinyl');
    await call('state',{...base,queue:data.queue});
    await click('player');
    for (const [width,height] of [[360,740],[412,900],[844,390]]) {
      await page.setViewportSize({width,height});
      await page.waitForTimeout(550);
      const layout=await page.evaluate(()=>({w:document.querySelector('#player').scrollWidth,
        bottom:document.querySelector('.dock').getBoundingClientRect().bottom}));
      assert.ok(layout.w<=width && layout.bottom<=height+5,JSON.stringify(layout));
    }
    assert.deepEqual(errors,[]);
    console.log('OK · perfil, navegación, cola, favoritos, estilos, letras, listas, búsquedas, sonido, copia, CSV, persistencia y tres tamaños.');
  } finally { await browser.close(); }
})().catch(error=>{console.error(error);process.exitCode=1;});
