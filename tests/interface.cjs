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
      if (url.pathname.startsWith('/art/')||url.pathname.startsWith('/pic/')||url.hostname === 'lh3.googleusercontent.com') {
        const size=url.pathname.startsWith('/art/')||url.pathname.includes('1200')?1200:96;
        if(size===1200&&url.pathname.startsWith('/fallback'))return route.abort();
        return route.fulfill({contentType:'image/svg+xml',body:'<svg xmlns="http://www.w3.org/2000/svg" width="'+size+'" height="'+size+'" viewBox="0 0 100 100"><rect width="100" height="100" fill="#3b2251"/><circle cx="55" cy="41" r="35" fill="#ff855e"/><path d="M0 42 L50 71 L100 22 V100 H0Z" fill="#a4496a"/></svg>'});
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
    const last = () => page.evaluate(()=>commandsSent.filter(([key])=>!['texture','surface'].includes(key)).at(-1));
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
    assert.equal(await page.locator('.hero').count(),4);
    assert.equal(await page.locator('.movie').count(),1);
    await page.waitForFunction(()=>document.querySelector('.hero img').naturalWidth===1200);
    await value(()=>{const rail=$('.heroes');rail.scrollLeft=rail.clientWidth*2;rail.dispatchEvent(new Event('scroll'))});
    await page.waitForFunction(()=>document.querySelectorAll('.hero img')[1].naturalWidth===96 &&
      !document.querySelectorAll('.hero img')[1].hasAttribute('data-hd'));
    await value(()=>{const rail=$('.heroes');rail.scrollLeft=rail.clientWidth});
    await value(()=>{window.loadedPoster=document.querySelector('.hero img');draw()});
    assert.ok(await value(()=>loadedPoster===document.querySelector('.hero img')));
    assert.equal(await page.locator('.stationHero h1').textContent(),'Prueba DJ Hibi');
    await click('feature',sample[0].id);
    const [cmd,data] = await last();
    assert.equal(cmd,'start');
    assert.equal(data.queue.length,3);
    const base={format:'OPUS',idx:0,dur:40000,ms:10000,play:true,playing:true,speed:1,repeat:0};
    await call('state',{...base,queue:data.queue});
    await click('player');
    assert.equal(await page.locator('#pos').innerText(),'0:10');
    assert.equal(await page.locator('#cover.ripple').count(),1);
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
    await value(()=>{window.stableButtons=Array.from(document.querySelectorAll('.transport button'));window.oldCover=document.querySelector('#cover')});
    await call('state',{...base,idx:1});
    assert.ok(await value(()=>oldCover===$('#cover')&&stableButtons.every((b,i)=>b===document.querySelectorAll('.transport button')[i])));
    assert.equal(await page.locator('.trackTitle').innerText(),'Lluvia');
    await page.waitForFunction(()=>document.querySelector('#cover img').src.includes('/fallback')&&document.querySelector('#cover img').naturalWidth===96);
    await call('foreground',false);
    await call('state',{...base,idx:2});
    await call('state',{...base,idx:0});
    await call('state',{...base,idx:1});
    await call('foreground',true);
    await page.waitForFunction(()=>document.querySelector('#cover img').src.includes('/fallback')&&!document.querySelector('#cover .previousArt'));
    assert.equal(await value(()=>$('#cover img').dataset.trackId),sample[1].id);
    assert.equal(await value(()=>$('.miniContent img').dataset.raw),sample[1].cover);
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
    assert.equal(await page.locator('#main [data-do=newList],#main .action[data-do=importList]').count(),0);
    assert.equal(await page.locator('.libraryTools [data-do=importList]').count(),1);
    await click('importList');
    for(const url of ['https://open.spotify.com/intl-es/playlist/37i9dQZEVXbJlM6nvL1nD1?si=x','https://music.apple.com/ec/playlist/top-100-ecuador/pl.41b0d399afea495699dbc7660994a96c']){
      await page.fill('#url',url);await click('openList');
      const req=await value(()=>commandsSent.filter(([k])=>k==='importUrl').at(-1)[1]);
      assert.ok(!req.id.includes('?'));assert.equal(new URL(req.id).hostname,new URL(url).hostname);
      await call('importProgress',{token:req.token,total:2,available:2,name:'Dos'});
      await call('importProgress',{token:req.token,checked:1,song:sample[1]});
      await call('importProgress',{token:req.token,checked:2,done:true});
      assert.ok((await page.locator('#importCount').textContent()).includes('1 de 2'));
      await click('keepPublic');assert.equal(await page.locator('#name').inputValue(),'Dos');
      await click('close');await call('importProgress',{token:req.token,checked:2,done:true});
      if(url.includes('spotify'))await click('importList')
    }
    await click('add');await click('newList');await page.fill('#name','Viaje');await click('confirmName');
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
    assert.equal(await page.locator('.hero').count(),4);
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
    await page.setViewportSize({width:400,height:840});
    assert.equal(await value(()=>document.body.innerText.includes('Para escuchar hoy')),false);
    assert.equal(await value(()=>{const a=[{...current(),title:'Lenín Ramírez - Todo fue (Letra Oficial) 🎵 #Lenin',artist:'Lenín Ramírez'}];polish(a);return a[0].title}),'Todo fue');
    await value(()=>{db.motion=true;db.colorMode='auto';apply();sound()});
    await call('state',{...base,tint:'#98edba'});
    assert.equal(await value(()=>accent()),'#98edba');
    await call('spectrum',Array(32).fill(71));
    assert.equal(await value(()=>bins[1]),71);
    await call('state',{...base,playing:false});
    await call('spectrum',Array(32).fill(11));
    assert.equal(await value(()=>bins[1]),71);
    await page.locator('#curve').click({position:{x:21,y:28}});
    assert.ok(await value(()=>db.fx.bands[0]>0));
    await value(()=>{db.lyrics[current().id]='[00:01]Blue\n[00:09]Sky';letterOptions=false;lyrics()});
    await click('translate');await click('language','en');
    assert.equal(await value(()=>commandsSent.filter(([k])=>k==='translate').at(-1)[1].text),'Blue\nSky');
    await call('translation',{id:sample[0].id,text:'Azul\nCielo'});
    assert.equal(await page.locator('.lyric.active small').innerText(),'Cielo');
    await page.waitForSelector('#sheet.quiet');
    await page.locator('#lyricPane').tap();
    assert.ok(await value(()=>!sheet.classList.contains('quiet')));
    await value(()=>{close();commands.localVideo()});
    assert.equal(await value(()=>commandsSent.filter(([k])=>k==='pick').at(-1)[1].type),6);
    await value(()=>{modalSong=current();commands.findVideo()});
    await click('kind','clips');
    await page.fill('#query','otra versión en vivo');await click('submit');
    const clipQuery=await value(()=>commandsSent.filter(([k])=>k==='search').at(-1)[1]);
    assert.equal(clipQuery.kind,'clips');
    await call('search',{token:clipQuery.token,data:[sample[1]]});
    await click('row','0');
    assert.deepEqual(await value(()=>commandsSent.filter(([k])=>k==='clip').at(-1)[1]),{track:sample[0].id,url:sample[1].id});
    await value(()=>{navigate('home');nextSlide=0});
    await page.waitForFunction(()=>document.querySelector('.heroes').scrollLeft>100);
    await click('inbox');
    assert.equal(await value(()=>dialog),'inbox');await click('close');
    await value(()=>commands.importList());
    assert.equal(await page.locator('#sheet [data-do=restore],#sheet [data-do=loadCsv]').count(),0);
    await page.fill('#url','https://music.youtube.com/playlist?list=PLTEST');
    await click('openList');
    const imported=await value(()=>commandsSent.filter(([k])=>k==='importUrl').at(-1)[1]);
    await call('importUrl',{token:imported.token,data:{name:'Mi viaje',tracks:sample}});
    assert.equal(await page.inputValue('#name'),'Mi viaje');
    await click('choosePicture');
    const pic='pic/782a5aca-725d-490b-a374-fb66f11ae605.jpg';
    await call('picture',{id:'draft',url:pic});
    await click('confirmName');
    assert.equal(await value(()=>db.lists.at(-1).image),pic);
    assert.equal(await value(()=>db.lists.at(-1).tracks.length),3);
    await call('picture',{id:'avatar',url:pic});
    assert.ok(await value(()=>avatar().includes('pic/')));
    assert.ok(await value(()=>mosaic([1,2,3,4].map(i=>({cover:'https://test.invalid/'+i}))).includes('whiteCat')));
    await value(()=>{full();db.letterMotion='sweep';LyricsView.setWordMode('word');LyricsView.load('[00:01.00]<00:01.00>Hola <00:03.00>mundo\n[00:05.00]Fin');LyricsView.setTime(2000)});
    assert.equal(await page.locator('.lyric.active').textContent(),'Hola mundo');
    assert.equal(await value(()=>$('.active .segment').style.getPropertyValue('--edge')),'50.0%');
    await value(()=>{LyricsView.setWordMode('line');LyricsView.setTime(5500)});
    assert.equal(await page.locator('.lyric.active').textContent(),'Fin');
    await value(()=>{LyricsView.setTime(2020);window.stableVerse=$('#lyricPane')});
    await call('state',{...base,idx:0,queue:sample.map((s,i)=>i?s:{...s,cover:'https://lh3.googleusercontent.com/new'})});
    assert.equal(await value(()=>stableVerse===$('#lyricPane')),true);
    assert.equal(await value(()=>parseLrc('[offset:+250]\n[00:01.000]Sing').lines[0].startTime),750);
    assert.equal(await value(()=>parseLrc('[00:01.000]One two').lines[0].words.length),0);
    await value(()=>{LyricsView.setTime(null);close();commands.floatControl()});
    assert.equal(await value(()=>commandsSent.filter(([k])=>k==='bubble').at(-1)[1].on),true);
    await call('state',{...base,waiting:true});
    assert.ok(await page.locator('.playBtn .waitingCat svg').count());
    await call('foreground',false);
    assert.ok(await value(()=>document.body.classList.contains('suspended')));
    await call('foreground',true);
    await value(()=>{hidePlayer(true);navigate('home');nextSlide=Date.now()+60000});
    await value(()=>{const rail=$('.heroes');rail.scrollLeft=0});
    await page.waitForTimeout(340);
    const heroPreview=await page.screenshot({type:'jpeg',quality:74});
    for(const chunk of heroPreview.toString('base64').match(/.{1,2200}/g))console.log('viewShothome '+chunk);
    await click('dj',null,'.stationHero');
    const request=await value(()=>commandsSent.filter(([k])=>k==='hibi').at(-1)[1]);
    assert.equal(request.speaker,'pulso');assert.equal(request.mood,'up');assert.equal(request.comment,'radio');
    assert.ok(request.songs.length>0);
    assert.equal(await value(()=>dialog),'');
    await call('hibiAir',{active:true,caption:'Va la siguiente'});
    await call('state',{...base,onAir:true,hibiCaption:'Va la siguiente',queue:sample});
    assert.equal(await page.locator('#player .avSwitch').count(),0);
    assert.equal(await page.locator('#player .sleeve.pulse .earTip').count(),1);
    assert.equal(await page.locator('#djStatus').innerText(),'Va la siguiente');
    await value(()=>{window.radioCover=$('#cover')});
    for(const name of ['toggle','next','repeat']){
        await click(name,null,'#player .transport');assert.equal((await last())[0],name);
    }
    await call('state',{...base,idx:1,onAir:true});
    assert.equal(await value(()=>radioCover===$('#cover')),true);
    assert.equal(await page.locator('.trackTitle').textContent(),'Lluvia');
    await call('state',{...base,onAir:true});
    await click('djMix',null,'#player');
    await page.fill('#djPrompt','Pon Bad Bunny');
    await page.locator('#djPrompt').press('Enter');
    assert.equal(await value(()=>commandsSent.filter(([k])=>k==='hibi').at(-1)[1].query),'Pon Bad Bunny');
    assert.equal(await value(()=>{
      const saved=db.history,likes=db.likes,tr=library;
      try{
        const now=current(),a={...now,id:'content://t1',artist:'Anuel AA',title:'Uno'},b={...now,id:'content://t2',title:'Dos',artist:'Bad Bunny'};
        db.history=[a];db.likes=[a];library=[a,b];
        return Array.from({length:20},()=>ranking()[0].id).every(id=>id!==a.id&&id!==now.id)
      }finally{db.history=saved;db.likes=likes;library=tr}
    }),true);
    await click('djMic');assert.equal((await last())[0],'listenHibi');
    await call('hibiListening',true);
    assert.equal(await page.locator('.hibiMic.recording').count(),1);
    await call('hibiListening',false);
    await call('hibiHeard','Busca Luna y reprodúcela');
    const ask=await value(()=>commandsSent.filter(([k])=>k==='hibi').at(-1)[1]);
    assert.equal(ask.query,'Busca Luna y reprodúcela');assert.equal(ask.mood,'up');
    await call('hibiStatus','¿Qué te apetece escuchar?');
    const signals=await value(()=>{
      const [a,b]=queue,saved=db.history,favs=db.likes;
      try{
        db.likes=[];db.history=[{...b,artist:a.artist}];
        const artist=hibiContext(a);
        db.likes=[a];const like=hibiContext(a);
        db.likes=[];db.history=[a];
        return [artist.reason,artist.previous,like.reason,hibiContext(a,true).reason];
      }finally{db.history=saved;db.likes=favs}
    });
    assert.deepEqual(signals,['artist','Lluvia','like','discover']);
    await page.waitForTimeout(320);
    await value(()=>{sheet.scrollTop=0});
    await page.screenshot({path:'hibi.png'});
    const radioShot=async key=>{
        const jpg=await page.screenshot({type:'jpeg',quality:74});
        for(const chunk of jpg.toString('base64').match(/.{1,2200}/g))console.log('viewShot'+key+' '+chunk)
    };
    await radioShot('main');
    for(const [width,height] of [[320,568],[720,390]]){
      await page.setViewportSize({width,height});
      await page.waitForTimeout(220);
      assert.ok(await value(()=>$('#player').scrollWidth<=$('#player').clientWidth+1));
      assert.ok(await value(()=>$('#djPrompt').getBoundingClientRect().width>20));
      await page.screenshot({path:'radio-'+width+'.png'});await radioShot(width);
    }
    await page.setViewportSize({width:400,height:840});
    await click('djCancel');
    await call('hibiAir',{active:false});
    await call('state',{...base,onAir:false});
    assert.equal(await page.locator('#player .avSwitch').count(),1);
    await value(()=>{hidePlayer(true);commands.djSetup()});
    await click('djLanguage','en');await click('djPreview');
    const voice=await value(()=>commandsSent.filter(([k])=>k==='hibi').at(-1)[1]);
    assert.ok(voice.preview&&voice.djLang==='en');
    await click('djBreaks');assert.equal(await value(()=>db.hibiBreaks),false);
    await click('djBreaks');await click('djLanguage','es');
    await click('close');
    const count=await value(()=>commandsSent.filter(([k])=>k==='hibi').length);
    await call('hibiHeard','Siguiente');
    assert.equal(await value(()=>commandsSent.filter(([k])=>k==='hibi').length),count);
    await value(()=>{commands.community();commands.themeHub()});
    await call('themes',{});
    assert.equal(await page.locator('.tile16').count(),4);
    await click('preview16','1');await click('apply16');
    assert.equal(await value(()=>db.theme),'#65edbd');
    assert.equal(await value(()=>validTheme({...communitySeed.themes[0],theme:'url(https://invalid)'})),false);
    assert.equal(await value(()=>exportTrack({id:'content://music/private',kind:'song'})),null);
    await value(()=>{packPlaylist('Mi música',[current()]);commands.jsonOut('discord')});
    const shared=await value(()=>commandsSent.filter(([k])=>k==='jsonShare').at(-1)[1]);
    assert.ok(shared.discord);
    assert.equal(shared.data.tracks[0].id,sample[0].id);
    assert.equal(shared.data.tracks[0].cover,undefined);
    await call('receivedJson',{text:JSON.stringify(shared.data)});
    assert.equal(await page.inputValue('#name'),'Mi música');
    await value(()=>{db.motion=false;close();hidePlayer(true);navigate('library');db.lineStyle='solid';apply()});
    await call('state',{...base,queue:data.queue});
    await page.evaluate(tracks=>push({name:'Álbum <real>',album:true,tracks}),sample);
    assert.equal(await page.locator('.albumCaption h1').textContent(),'Álbum <real>');
    assert.equal(await page.locator('.albumTracks .row').count(),3);
    assert.equal(await page.locator('.albumTracks [data-do=menu]').count(),3);
    await click('albumStart');assert.equal((await last())[1].i,0);
    await click('mix');assert.ok(await value(()=>commandsSent.some(([key])=>key==='shuffle')));
    await click('row','2','.albumTracks');assert.equal((await last())[1].i,2);
    await click('menu','1','.albumTracks');assert.equal(await value(()=>modalSong.title),'Lluvia');await click('close');
    await value(()=>{main.scrollTop=0;$('#toast').hidden=true});
    await page.screenshot({path:'album.png'});
    await value(()=>{db.style='ripple';full()});
    for(const mode of ['ripple','turntable']){
      await value(()=>looks());await click('style',mode);await click('close');
      assert.equal(await page.locator('#cover.'+mode+' svg').count(),1);
      for(const [width,height] of [[320,568],[390,844],[844,390]]){
        await page.setViewportSize({width,height});
        await page.waitForTimeout(150);
        const bounds=await value(()=>[...document.querySelectorAll('#player .transport button,#player .top button,#player .dock button,#seek')].every(b=>{
          const r=b.getBoundingClientRect();return r.left>=-1&&r.right<=innerWidth+1&&r.top>=-1&&r.bottom<=innerHeight+1
        }));
        assert.ok(bounds,mode+' '+width+'x'+height);
        await page.screenshot({path:mode+'-'+width+'.png'});
      }
      for(const cmd of ['prev','toggle','next','shuffle','repeat']){
        await click(cmd,null,'#player .transport');assert.equal((await last())[0],cmd)
      }
      await page.locator('#seek').press('End');
      assert.equal((await last())[0],'seek');
    }
    await page.setViewportSize({width:390,height:844});
    await click('queue',null,'#player');
    assert.deepEqual(await page.locator('.queueRows strong').allTextContents(),sample.map(x=>x.title));
    await page.screenshot({path:'cola.png'});
    await click('skip','1','.queueRows');assert.deepEqual(await last(),['skip',{i:1}]);
    await click('remove','2','.queueRows');assert.deepEqual(await last(),['remove',{i:2}]);
    await click('close');
    await value(()=>playback());
    await click('quality','auto');assert.deepEqual(await last(),['quality',{mode:'auto'}]);
    await click('mobileWarm');assert.equal((await last())[0],'mobileWarm');
    await click('quality','low');assert.equal((await last())[1].mode,'low');
    await click('close');
    const localCover='art/052f49a9-761f-446b-9454-e30d54d2bb03.jpg';
    await call('library',[{...sample[0],downloaded:true,localCover}]);
    assert.ok(await value(()=>artwork(current()).includes('src="art/')));
    await page.waitForFunction(()=>document.querySelector('#cover img').naturalWidth===1200&&document.querySelector('#cover img').src.includes('/art/'));
    await value(()=>{hidePlayer(true);navigate('home');connected=true;requests.clear();feed={};db.history=[];db.likes=[];library=[];getFeed(true)});
    assert.ok(await page.locator('.mockHero').count());
    await page.context().setOffline(true);
    await page.waitForSelector('.offline');
    assert.equal(await page.locator('.offlineRows .loadingRow').count(),3);
    assert.equal(await page.locator('.offline [data-do=refresh]').count(),1);
    await page.context().setOffline(false);
    await page.waitForSelector('.mockHero');
    await value(()=>{
      db.lists.push({name:'Duplicados',tracks:[queue[0],queue[1],queue[0]]});
      push({pl:db.lists.length-1});
    });
    await click('menu','2','main');await click('detach');
    assert.deepEqual(await value(()=>db.lists.at(-1).tracks.map(t=>t.id)),sample.slice(0,2).map(t=>t.id));
    await value(()=>{navigate('search');db.src='yt';kind='song';searchNow('busqueda pendiente');remote({id:'artist',title:'Nombre',kind:'artist'})});
    const ticket=await value(()=>commandsSent.filter(([k])=>k==='search').at(-1)[1].token);
    await call('search',{token:ticket,data:[sample[1]]});
    assert.ok(await value(()=>!busy&&results[0].title==='Lluvia'));
    assert.deepEqual(errors,[]);
    console.log('OK · gato, portada HD, artistas, descargas, perfil, navegación, cola, favoritos, estilos, letras, listas, búsquedas, sonido, copia, CSV, persistencia y tres tamaños.');
  } finally { await browser.close(); }
})().catch(error=>{console.error(error);process.exitCode=1;});
