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
      // Local dimension-only fixtures exercise real image decoding. Never access the network.
      if (url.hostname === 'lh3.googleusercontent.com') {
        const size=url.pathname.includes('1200')?1200:96;
        if(size===1200&&url.pathname.startsWith('/fallback'))return route.abort();
        return route.fulfill({contentType:'image/svg+xml',body:'<svg xmlns="http://www.w3.org/2000/svg" width="'+size+'" height="'+size+'"/>'});
      }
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
    const sample=['Cielo','Lluvia','Luz'].map((title,i)=>({title,artist:'Prueba',duration:40,id:'https://www.youtube.com/watch?v=NyxTest000'+i,source:'YouTube',kind:'song',clip:i===2}));
    sample[0].cover='https://lh3.googleusercontent.com/art=w96-h96';
    sample[1].cover='https://lh3.googleusercontent.com/fallback=w96-h96';
    await call('ready',true);
    await page.fill('#nick','Nox <&>');
    await click('begin');
    assert.equal(await page.locator('.hero').count(),0);
    assert.equal(await value(()=>all().length),0);
    assert.ok(await page.locator('.shimmerList .loadingRow').count()>=3);
    assert.equal(await page.locator('nav .liquid').count(),1);
    assert.deepEqual(await value(()=>hdOptions({},'https://lh3.googleusercontent.com/art=w120-h120-l90-rj')),['https://lh3.googleusercontent.com/art=w1200-h1200-l90-rj']);
    assert.ok(await value(()=>playlistArt({source:'YouTube',kind:'list',cover:'logo'}).unopened));
    const navBox=await page.locator('nav').boundingBox();
    await page.mouse.move(navBox.x+48,navBox.y+29);
    await page.mouse.down();
    await page.mouse.move(navBox.x+navBox.width-32,navBox.y+29,{steps:9});
    await page.mouse.up();
    assert.equal(await value(()=>tab),'user');
    await click('tab','home');
    const requests=await value(()=>commandsSent.filter(([cmd])=>cmd==='feed'));
    assert.equal(requests.length,2);
    await call('feed',{token:requests[0][1].token,data:[{title:'Selección',items:sample}]});
    await call('feed',{token:requests[1][1].token,data:[]});
    assert.equal(await page.locator('.hero').count(),3);
    assert.equal(await page.locator('.movie').count(),1);
    await page.waitForFunction(()=>document.querySelector('.hero img').naturalWidth===1200);
    await page.waitForFunction(()=>document.querySelectorAll('.hero img')[1].naturalWidth===96 &&
      !document.querySelectorAll('.hero img')[1].hasAttribute('data-hd'));
    await value(()=>{window.loadedPoster=document.querySelector('.hero img');draw()});
    assert.ok(await value(()=>loadedPoster===document.querySelector('.hero img')));
    await click('feature',sample[0].id);
    const [cmd,data] = await last();
    assert.equal(cmd,'start');
    assert.equal(data.queue.length,3);
    const base={format:'OPUS',idx:0,dur:40000,ms:10000,play:true,playing:true,speed:1,repeat:0};
    await call('state',{...base,queue:data.queue});
    await click('player');
    assert.equal(await page.locator('#pos').innerText(),'0:10');
    assert.equal(await page.locator('#cover.immersive').count(),1);
    await page.waitForFunction(()=>document.querySelector('#cover img').naturalWidth===1200);
    assert.doesNotMatch(await page.locator('#player').innerText(),/YouTube|OPUS|kbps|Reproduciendo/i);
    await page.evaluate(()=>window.previousCover=document.querySelector('#cover'));
    await call('state',{...base,playing:false,waiting:true});
    assert.ok(await value(()=>window.previousCover===document.querySelector('#cover')));
    await call('state',base);
    await click('videoOnly',null,'#player');
    assert.equal((await last())[0],'video');
    await call('state',{...base,video:true});
    assert.equal(await page.locator('#cover.video').count(),1);
    await click('audioOnly',null,'#player');
    await call('state',base);
    await click('likeNow',null,'#player');
    assert.equal(await page.locator('#loveCat .cat.love').count(),1);
    await click('playback',null,'#player');await click('sleep');
    assert.equal(await page.locator('.sleepCat .dream').count(),2);
    await click('close');
    assert.equal(await value(()=>db.likes.length),1);
    await click('next',null,'#player');
    assert.equal((await last())[0],'next');
    await call('state',{...base,idx:1});
    assert.equal(await page.locator('.trackTitle').innerText(),'Lluvia');
    await click('queue',null,'#player');
    const grip=page.locator('.grip[data-a="2"]');
    await page.waitForTimeout(550);
    const box=await grip.boundingBox();
    await page.mouse.move(box.x+14,box.y+12);
    await page.mouse.down();
    await page.mouse.move(box.x+14,box.y+12-68,{steps:8});
    await page.mouse.up();
    assert.deepEqual(await last(),['move',{i:2,to:1}]);
    await click('close');
    await click('lyrics',null,'#player');
    await call('lrc',{id:sample[1].id,text:'[00:02.00]A\n[00:08.00]B\n[00:19.00]C'});
    assert.equal(await page.locator('.lyric.active').textContent(),'B');
    await click('letters');await click('size','2');
    assert.equal(await value(()=>db.letterSize),34);
    await click('letterMotion','float');
    assert.equal(await value(()=>db.letterMotion),'float');
    await click('letters');
    await click('line','19');
    assert.deepEqual(await last(),['seek',{ms:19000}]);
    await click('close');
    await click('looks',null,'#player');
    await click('style','disc');await click('style','compact');await click('style','poster');
    await click('style','classic');
    for(const v of ['glass','squircle','halo']){
      await click('design','shape/'+v);assert.equal(await value(()=>document.body.dataset.shape),v);
    }
    for(const v of ['wave','steps','light']){
      await click('design','lineStyle/'+v);assert.equal(await value(()=>document.body.dataset.line),v);
    }
    await click('design','shape/circle');
    await click('design','lineStyle/bars');
    await click('design','backdrop/tint');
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
    await call('transfer',{song:sample[1],bytes:55,total:100,status:'active'});
    assert.equal(await page.locator('#transfers progress').getAttribute('value'),'55');
    await call('transfer',{song:sample[1],status:'failed'});
    await click('retryDownload');assert.equal((await last())[0],'download');
    await call('transfer',{song:sample[1],status:'done'});
    assert.equal(await page.locator('#transfers').innerText(),'');
    await click('newList');await page.fill('#name','Viaje');await click('confirmName');
    await click('pickTracks');await click('pickOne','0');await click('close');
    assert.equal(await value(()=>db.lists[0].tracks.length),1);
    await click('tab','search');
    await page.fill('#query','Aurora');await click('submit');
    assert.doesNotMatch(await page.locator('main').innerText(),/YouTube|Buscando en|SoundCloud|Bandcamp/i);
    assert.equal(await page.locator('#results .cat.curious .waveRing').count(),2);
    const pending=await last();
    assert.equal(pending[0],'search');
    await call('search',{token:pending[1].token-1,data:data.queue});
    assert.equal(await page.locator('#results .row').count(),0);
    await call('search',{token:pending[1].token,data:[{...data.queue[0],title:'<b>Hola</b>'}]});
    assert.equal(await page.locator('#results strong').textContent(),'<b>Hola</b>');
    const countBefore=await value(()=>commandsSent.filter(([cmd])=>cmd==='search').length);
    await click('submit');
    assert.equal(await value(()=>commandsSent.filter(([cmd])=>cmd==='search').length),countBefore);
    await call('library',[sample[0]]);
    await page.fill('#query','cielo');await click('submit');
    assert.equal(await page.locator('#results .row').count(),1);
    const searchToken=(await last())[1].token;
    await call('search',{token:searchToken,error:true});
    assert.equal(await page.locator('#results .row').count(),1);
    assert.equal(await page.locator('.retrySearch').count(),1);
    await page.evaluate(()=>remote({id:'https://www.youtube.com/channel/UCA1234567890',title:'Artista',kind:'artist'}));
    const profileToken=(await last())[1].token;
    await call('collection',{token:profileToken,data:{tracks:sample,profile:{name:'Artista',subscriberLabel:'11 mil suscriptores',description:'Texto <seguro>',albums:[{id:'https://music.youtube.com/browse/MPREabcde',browse:'MPREabcde',kind:'album',title:'Disco'}]}}});
    assert.equal(await page.locator('.artistText p').innerText(),'11 mil suscriptores');
    assert.equal(await page.locator('.artistBio').innerText(),'Texto <seguro>');
    await click('artistRelease');
    assert.equal((await last())[1].browse,'MPREabcde');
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
    await call('csv',{text:'Track Name,Artist Name(s)\n"Cielo","Prueba"\n"Song, with comma",Other'});
    assert.equal(await value(()=>csvFound.length),1);
    assert.equal(await value(()=>csvMissing[0]),'Song, with comma Other');
    await click('csvSave');await click('confirmName');
    assert.equal(await value(()=>db.lists.length),2);
    await page.reload();
    assert.equal(await value(()=>db.letterSize),34);
    assert.equal(await value(()=>db.lineStyle),'bars');
    assert.equal(await page.locator('.hero').count(),3);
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
    console.log('OK · gato, portada HD, artistas, descargas, perfil, navegación, cola, favoritos, estilos, letras, listas, búsquedas, sonido, copia, CSV, persistencia y tres tamaños.');
  } finally { await browser.close(); }
})().catch(error=>{console.error(error);process.exitCode=1;});
