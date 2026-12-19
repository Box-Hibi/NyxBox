'use strict';
let themes16=[],pendingTheme,sharedSelection;
const communitySeed={"version":1,"themes":[{"format":"nyx-theme-1","name":"Órbita","theme":"#a897ff","style":"immersive","lineStyle":"wave","shape":"glass","backdrop":"art"},{"format":"nyx-theme-1","name":"Menta","theme":"#65edbd","style":"classic","lineStyle":"bars","shape":"circle","backdrop":"black"},{"format":"nyx-theme-1","name":"Cereza","theme":"#ff729d","style":"vinyl","lineStyle":"light","shape":"pill","backdrop":"tint"},{"format":"nyx-theme-1","name":"Polar","theme":"#83caff","style":"poster","lineStyle":"steps","shape":"squircle","backdrop":"art"}]};
const pulseMotion=`<svg class="ears" viewBox="532 186 472 472" aria-hidden="true">
 <path fill="#ff4a08" d="M865 304L924 289 931 320 917 370 897 366Z"/>
 <path fill="#100f0e" d="M864 300Q894 310 912 374L900 387 873 321Z"/>
 <path class="earTip" fill="#fff5e7" stroke="#0d0c0a" stroke-width="6" stroke-linejoin="round" d="M812 340Q876 301 917 299Q925 328 887 415 M810 341L824 352"/>
 <path fill="#fff5e7" d="M822 355L864 330 886 410 871 422Z"/>
 <g class="whiskers" fill="none" stroke="#fff5e7" stroke-linecap="round" stroke-width="5"><path d="M878 498l33 6m-40 11l30 20"/></g>
 </svg>`;
let air=false,airCaption='';
function setAir(v){
 const live=!!v.active,line=v.caption||'';
 air=live;airCaption=line;
 document.body.classList.toggle('hasDj',air);
 document.body.classList.toggle('speakingDj',!!line);
 const status=$('#djStatus');if(status&&!$('.hibiMic.recording'))status.textContent=line||stationStatus();
 const banner=$('.stationHero h1');if(banner)banner.textContent=stationHeading();
 const cta=$('.stationHero .primary span');if(cta)cta.textContent=tr(air?'Continuar':'Escuchar',air?'Continue':'Listen')
}
function hibiImage(cover=false){return cover?pulseCat():'<span aria-hidden="true" class="hibiPic pulse badgeArt"></span>'}
const hibiMicIcon='<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" aria-hidden="true"><rect x="8.5" y="2" width="7" height="13" rx="3.5"/><path d="M5 10.5v1a7 7 0 0 0 14 0v-1M12 19v3m-3 0h6"/></svg>';
function micButton(action){return B(action,hibiMicIcon,'icon hibiMic','','Hablar con DJ Hibi')}
function ranking(change=false){
 const frequent=popular(),local=new Set(library.map(t=>t.id)),liked=new Set(db.likes.map(t=>t.id));
 const online=navigator.onLine!==false&&db.src!=='local';
 const pool=uniq([...library,...db.history,...all(),...frequent,...queue,...feedTracks()]).filter(t=>t.kind==='song'&&/^(content|https):\/\//.test(t.id)&&(online||local.has(t.id)));
 const norm=s=>(s||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase().replace(/\s+- topic$/,'').trim();
 const who=t=>norm(t?.artist).split(/,| & | x /)[0];
 const key=t=>norm(t.title)+'|'+who(t);
 const artists=new Map(),counts=new Map(),recent=new Map(),now=current();
 const weight=(t,w)=>{if(who(t))artists.set(who(t),(artists.get(who(t))||0)+w)};
 frequent.forEach(t=>{const w=Math.log1p((+t.seconds||0)/80);weight(t,w);counts.set(t.id,w)});
 db.likes.forEach(t=>weight(t,.6));
 db.history.slice(0,16).forEach((t,i)=>{weight(t,.3);recent.set(key(t),i)});
 const fresh=new Set(),ranked=[];
 for(const t of pool){
  const k=key(t),a=who(t);
  if(fresh.has(k))continue;fresh.add(k);
  const gap=recent.get(k);
  const points=Math.random()*3+(liked.has(t.id)?1.25:0)+(local.has(t.id)?.8:0)+
    Math.min(1.9,artists.get(a)||0)+Math.min(1,counts.get(t.id)||0)-
    (gap==null?0:22-gap)-(t.id===now?.id||now&&k===key(now)?70:0)-(change&&a===who(now)?5:0);
  ranked.push({t,a,points})
 }
 ranked.sort((a,b)=>b.points-a.points);
 const spaced=[],last=[who(now),who(db.history[1])].filter(Boolean);
 while(ranked.length&&spaced.length<60){
  let i=ranked.findIndex(x=>!last.includes(x.a)&&x.points>=ranked[0].points-6);
  if(i<0)i=0;
  const [v]=ranked.splice(i,1);spaced.push(v.t);last.unshift(v.a);last.length=2
 }
 return spaced.concat(ranked.slice(0,240).map(v=>v.t))
}
const tr=(es,en)=>db.uiLang==='en'?en:es;
const language=()=>db.djLang||db.uiLang||'es';
const pulseCat=()=>'<span aria-hidden="true" class="hibiPic sleeve pulse">'+pulseMotion+'</span>';
const stationVisible=()=>!player.hidden&&player.dataset.style==='radio';
const stationHeading=()=>air?tr('Volver a la radio','Back to radio'):tr('Prueba DJ Hibi','Try DJ Hibi');
function stationHero(){
 return `<article class="hero stationHero"><div class="stationHeroArt">${ripples+pulseCat()}</div>
 <div class="story"><div class="kicker"><i></i> ${tr('Tu radio personal','Your personal radio')}</div>
 <h1>${stationHeading()}</h1><div class="line">${B('dj',icon('play',true,16)+'<span>'+tr(air?'Continuar':'Escuchar',air?'Continue':'Listen')+'</span>','primary','','DJ Hibi')}</div></div></article>`
}
let starting=false,startLimit,waitingForMusic=false;
function startStation(){
 if(dialog)close();
 if(air&&current()){if(!state.play)send('toggle');full();return}
 if(starting)return;
 if(state.video)send('video');
 starting=true;
 clearTimeout(startLimit);startLimit=setTimeout(()=>{if(starting)toast(tr('Sin música disponible. Inténtalo de nuevo.','No music available. Try again.'));starting=waitingForMusic=false},15000);
 if(requests.size&&!ranking().length){waitingForMusic=true;toast(tr('Esperando las primeras canciones…','Waiting for music…'));return}
 requestHibi()
}
function stationControls(){
 return B('djMix',icon('shuffle',false,22),'icon','','Mix '+tr('variado','it up'))+
 B('toggle',playIcon(),'icon playBtn','',tr('Reproducir o pausar','Play or pause'))+
 B('next',icon('skip',true,34),'icon','',tr('Siguiente','Next'))+
 B('repeat',icon('repeat',false,21)+(state.repeat===1?'<sup>1</sup>':''),'icon'+(state.repeat?' active':''),'',tr('Repetir','Repeat'))
}
function stationPlayer(t,open){
 if(!open&&$('#cover')&&player.dataset.style==='radio')return switchPoster(t);
 posterTicket++;flip?.cancel();flight?.remove();player.style.transform='';
 player.classList.remove('cinema','ready','hasHalo');player.classList.add('paper');
 player.dataset.style='radio';
 player.innerHTML=`<div class="playerBody">
  <div class="top">${I('minimize','down',tr('Minimizar','Minimize'))}
   <div class="stationLabel"><i></i> DJ HIBI <span>FM</span></div>
   ${I('djCancel','close',tr('Apagar la radio','Stop radio'))}</div>
  <div class="radioDisc"><div id="cover" class="ripple${state.playing?' running':''}">${pulseCat()+ripples}</div>
   <div id="djStatus" aria-live="polite">${esc(airCaption||stationStatus())}</div>
  </div>
  <div class="playerInfo">
   <div class="line trackBar"><div class="grow"><div class="trackTitle cut">${esc(t.title)}</div>${B('artist',esc(t.artist),'artist cut')}</div></div>
   <div class="timeline"><canvas id="barSeek" aria-hidden="true"></canvas><input id="seek" aria-label="${tr('Posición','Position')}" type="range" min="0" max="1000" step="1" value="0">
    <div class="meta"><span id="pos"></span>${volumeButton()}<button id="retry" data-do="toggle" ${state.error?'':'hidden'}>${tr('Reintentar','Retry')}</button><span id="duration"></span></div></div>
   <div class="transport">${stationControls()}</div>
  </div>
  <div class="dock"><div class="requestBar">${micButton('djMic')}
   <input id="djPrompt" maxlength="240" enterkeyhint="send" aria-label="${tr('Pedido','Request')}" placeholder="${tr('Pide una canción…','Request a song…')}">
   ${I('djAsk','arrow',tr('Enviar','Send'))}</div>
   ${I('likeNow','heart',tr('Favorito','Favorite'),'',fav(t),22)+I('radioSave','download',tr('Guardar sin conexión','Save offline'))+I('queue','list',tr('A continuación','Up next'))}
   <div id="systemVoice" hidden>${B('djSystem',tr('Usar dictado de Android una vez · Puede usar internet','Try Android dictation once · May use internet'),'choice')}</div>
  </div></div>`;
 player.scrollTop=0;syncSurface();progress();requestAnimationFrame(videoBox);
 if(open)animate($('.radioDisc'),[{opacity:.35,transform:'translateY(18px) scale(.94)'},{opacity:1,transform:'none'}],420)
}
function stationStatus(){
 return state.playing?tr('En el aire · Mix variado','On air · Variety mix'):tr('En pausa','Paused')
}
function languageOptions(cmd,value){
 return '<div class="djOptions duo">'+choice(cmd,'Español','es',value==='es')+choice(cmd,'English','en',value==='en')+'</div>'
}
let modelState='';
function micOptions(){
 const ready=modelState===language()+'-ready',loading=modelState===language()+'-loading';
 return (ready?B('micMode',db.androidVoice?tr('Activar tonos suaves','Enable soft tones'):tr('Tonos suaves activos · Cambiar a Android','Soft tones on · Use Android'),'choice'):
 B('micInstall',loading?tr('Descargando…','Downloading…'):tr('Descargar dictado local','Download offline dictation')+' · '+(language()==='en'?'40':'39')+' MB','choice'))+
 '<p class="djHint">'+(ready?tr('Puedes cambiar de motor en cualquier momento.','You can change engines at any time.'):tr('Vosk usa tonos suaves y trabaja sin internet. Mientras tanto, Android controla el sonido.','Vosk uses soft tones and works offline. Android controls the sound until then.'))+'</p>'
}
function hibiPanel(){
 show('dj','DJ Hibi',`<div class="djCard"><div class="djLead"><div class="djAvatar">${pulseCat()}</div><div>
  <small class="air">PULSO</small><h2>${tr('Enérgica','Energetic')}</h2>
  <p id="previewStatus">${tr('32 locuciones listas por idioma','32 ready-to-play clips per language')}</p></div></div>
  <div class="buttons">${primary('dj','play',tr('Ir a la radio','Open radio'))+B('djPreview',tr('Probar voz','Preview'),'djPreview')}</div></div>
  <h3>${tr('Idioma de Hibi y del dictado','Hibi and dictation language')}</h3>${languageOptions('djLanguage',language())}
  ${B('djBreaks',tr('Hablar durante la canción','Speak during songs')+'<span></span>','breakSwitch').replace('<button ','<button role="switch" aria-checked="'+(db.hibiBreaks!==false)+'" ')}
  <h3>${tr('Micrófono','Microphone')}</h3><div id="micOptions">${micOptions()}</div>`);
 if(modelState!==language()+'-loading')send('micModel',{djLang:language()})
}
function languagePanel(){
 show('locale',tr('Idiomas','Languages'),'<h3>Nextbox</h3>'+languageOptions('appLanguage',db.uiLang||'es')+'<h3>DJ Hibi</h3>'+languageOptions('djLanguage',language()))
}
function leaveHibi(){send('leaveHibi')}
function hibiContext(t,segue=false){
 const prefs={name:db.name||'',speaker:'pulso',breaks:db.hibiBreaks!==false,mood:'up',comment:'radio',djLang:language()};
 if(!t)return prefs;
 const other=t.artist&&db.history.find(h=>h.artist===t.artist&&h.id!==t.id&&h.title!==t.title);
 const recent=db.history.some(h=>h.id===t.id);
 let last=0;
 for(const month of Object.values(stats))last=Math.max(last,Number(month?.[t.id]?.last)||0);
 const old=last>0&&!recent&&!segue&&Date.now()-last>=30*86400000;
 const reason=old?'return':fav(t)?'like':other?'artist':!segue&&recent?'repeat':'discover';
 return {...prefs,reason,previous:other?.title||''}
}
function requestHibi(query='',preview=false){
 const songs=preview&&current()?[current()]:ranking(air);
 const cues=preview?[]:songs.slice(0,55).map(t=>{const {reason,previous}=hibiContext(t);return {id:t.id,reason,previous}});
 const prefs=hibiContext(songs[0]);
 const status=$(preview?'#previewStatus':'#djStatus');
 if(status)status.textContent=tr('Preparando…','Getting ready…');
 send('hibi',{query,...prefs,current:current()?.id||'',recent:db.history.slice(0,16).map(t=>t.id),cues,songs:preview?songs.slice(0,1):songs,provider:db.src,online:navigator.onLine!==false,preview})
}
function exportTrack(t){
 if(!t||t.kind!=='song'||!/^https:\/\/([\w.-]+\.)?(youtube\.com|youtu\.be|soundcloud\.com|bandcamp\.com)\//i.test(t.id)||t.id.length>1500)return null;
 const id=new URL(t.id);if(id.username||id.password||id.port)return null;
 const key=id.searchParams.get('v');id.search='';id.hash='';
 if(key&&id.hostname.endsWith('youtube.com'))id.searchParams.set('v',key);
 return {id:id.href,title:String(t.title||'Sin título').slice(0,180),artist:String(t.artist||'').slice(0,140),kind:'song',duration:Math.max(0,Math.min(86400,Number(t.duration)||0)),source:id.hostname.includes('soundcloud')?'SoundCloud':id.hostname.includes('bandcamp')?'Bandcamp':'YouTube'}
}
function packPlaylist(name,tracks){
 const songs=tracks.map(exportTrack).filter(Boolean);
 if(!songs.length)return toast('Solo se comparten canciones con enlace público.');
 sharedSelection={format:'nyx-playlist-1',name,tracks:songs};
 sharePanel(name,songs.length+' canciones con enlace público'+(tracks.length>songs.length?' · Se omiten archivos locales':''))
}
function sharePanel(name,summary){
 show('sharing','Compartir',`<h2>${esc(name)}</h2><p class="sub">${esc(summary)}</p>`+
 action('jsonOut','share','Compartir archivo JSON')+
 (sharedSelection.tracks?.length===1?action('songLink','music','Enviar enlace de la canción'):''))
}
function receiveJson(doc){
 try{
  const data=JSON.parse(doc.text);
  if(data.format==='nyx-theme-1'&&validTheme(data))return previewTheme(data);
  if(data.format!=='nyx-playlist-1'||!Array.isArray(data.tracks)||data.tracks.length>1000)throw Error();
  const songs=data.tracks.map(exportTrack).filter(Boolean);
  if(!songs.length)throw Error();
  for(const t of songs){const v=videoKey(t);if(v&&t.source==='YouTube')t.cover='https://i.ytimg.com/vi/'+v+'/hqdefault.jpg'}
  createPlaylist(songs,String(data.name||'Playlist recibida').slice(0,100))
 }catch{toast('Archivo incompatible o sin canciones públicas.')}
}
function validTheme(t){
 return t?.format==='nyx-theme-1'&&typeof t.name==='string'&&t.name.length<=60&&typeof t.theme==='string'&&/^#[a-f0-9]{6}$/i.test(t.theme)&&
 Object.hasOwn(skins,t.style)&&['shape','lineStyle','backdrop'].every(k=>Object.hasOwn(designChoices[k],t[k]))
}
function stripTheme(t){
 const {theme,style,lineStyle,shape,backdrop}=t;
 return {format:'nyx-theme-1',name:t.name||'Mi tema',theme,style,lineStyle,shape,backdrop}
}
function themeGallery(data){
 if(dialog!=='themes')return;
 const received=Array.isArray(data?.themes)?data.themes.slice(0,60).filter(validTheme):[];
 themes16=received.length?received:communitySeed.themes;
 show('themes','Temas',`<p class="sub">${received.length?'Catálogo de GitHub':'Colección incluida'}</p><div class="themeGrid">${themes16.map((t,i)=>B('preview16',`<i style="background:${t.theme}">${icon('play',true,23)}</i><strong>${esc(t.name)}</strong><small>${esc(skins[t.style])}</small>`,'tile16',i)).join('')}</div>`+action('sendTheme','share','Compartir mi tema'))
}
function previewTheme(t){
 if(!validTheme(t))return;
 pendingTheme=stripTheme(t);
 show('preview16',t.name,`<div class="themeDemo" style="--accent:${t.theme}">${styleScene(current()||db.history[0],t.style,skins[t.style])}</div>`+primary('apply16','check','Guardar y aplicar'))
}
function socialEvent(name,v){
 if(name==='mixer'){state.mix=v;refreshMixer();if(dialog==='volume'&&!document.activeElement?.dataset?.gain)volumePanel();return true}
 if(name==='openInbox'){readInbox();return true}
 if(name==='news'){bulletins=v;if(dialog==='inbox')readInbox();document.querySelectorAll('[data-do=inbox]').forEach(el=>el.classList.toggle('unread',hasNews()));return true}
 if(name==='hibiAir'){setAir(v);return true}
 if(name==='hibiListening'){
  if(!stationVisible())return true;
  const el=$('[data-do=djMic]');if(!el)return true;
  el.setAttribute('aria-label',v?tr('Detener micrófono','Stop microphone'):tr('Hablar con DJ Hibi','Speak to DJ Hibi'));
  el.setAttribute('aria-pressed',String(v));el.classList.toggle('recording',v);
  el.innerHTML=v?'<span class="micStop"></span>':hibiMicIcon;return true
 }
 if(name==='hibiHeard'){
  if(stationVisible()&&!dialog&&foreground&&v){$('#djPrompt').value='';$('#djPrompt').blur();requestHibi(v)}
  return true
 }
 if(name==='hibiSystem'){if(stationVisible())$('#systemVoice').hidden=false;return true}
 if(name==='hibiStatus'){
  const s=dialog==='dj'?$('#previewStatus'):$('#djStatus');
  if(s)s.textContent=airCaption||v;
  else if(!air){starting=false;toast(v)}
  return true
 }
 if(name==='micModel'){
  modelState=v;
  if($('#micOptions'))$('#micOptions').innerHTML=micOptions();
  if(v.endsWith('-error'))toast(tr('No se pudo instalar el idioma. Vuelve a intentarlo.','Download failed. Please retry.'));
  return true
 }
 if(name==='themes'){themeGallery(v);return true}
 if(name==='receivedJson'){receiveJson(v);return true}
 if(name==='picture'&&v.id==='hibi'){if(profilePic(v.url)){db.hibiImage=v.url;save();hibiPanel();const b=$('.djKey');if(b)b.innerHTML=hibiImage()}return true}
 return false
}
const socialActions={
 volumePanel,cachePanel,
 mixGame(){send('mix',{game:!state.mix?.game})},
 mixKeys(){send('mix',{keys:!state.mix?.keys})},
 cacheSize(v){state.cacheMB=+v;send('cacheSettings',{size:+v});cachePanel()},
 keepPast(v){state.keepPast=+v;send('cacheSettings',{past:+v});cachePanel()},
 emptyCache(){show('emptyCache','¿Vaciar caché de reproducción?','<p class="sub">Tus descargas, playlists y favoritos se conservan.</p>'+primary('eraseAudio','trash','Vaciar caché'))},
 eraseAudio(){send('clearCache');close()},
 newsOpt(){send('newsOpt',{enabled:!bulletins.alerts})},
 patchOpt(){send('patchOpt',{enabled:!bulletins.patches})},
 updateNow(){send('updateNow')},
 dj:startStation,djSetup:hibiPanel,djMix:()=>requestHibi(),
 djCancel(){starting=false;send('cancelHibi')},
 radioSave:()=>download([current()]),
 djBreaks(){db.hibiBreaks=db.hibiBreaks===false;save();$('[data-do=djBreaks]').setAttribute('aria-checked',String(db.hibiBreaks));if(air)send('hibiSettings',hibiContext())},
 djMic:()=>send('listenHibi',{djLang:language(),androidVoice:!!db.androidVoice}),
 djSystem(){$('#systemVoice').hidden=true;send('listenHibi',{system:true,djLang:language()})},
 djPreview:()=>requestHibi('',true),
 micInstall(){
  if(modelState===language()+'-loading')return;
  modelState=language()+'-loading';db.androidVoice=false;save();$('#micOptions').innerHTML=micOptions();
  send('micModel',{djLang:language(),install:true})
 },
 micMode(){db.androidVoice=!db.androidVoice;save();$('#micOptions').innerHTML=micOptions()},
 languages:languagePanel,
 appLanguage(v){
  db.uiLang=v==='en'?'en':'es';save();document.documentElement.lang=db.uiLang;
  $('nav').innerHTML='';draw();languagePanel();
  if(air)send('hibiSettings',hibiContext())
 },
 djLanguage(v){
  db.djLang=v==='en'?'en':'es';save();send('hibiSettings',hibiContext());
  if(dialog==='locale')languagePanel();else hibiPanel()
 },
 djAsk(){const el=$('#djPrompt'),q=el.value.trim();if(q){el.blur();el.value='';requestHibi(q)}else el.focus()},
 openJson:()=>send('pick',{type:8}),jsonOut:()=>send('jsonShare',{data:sharedSelection}),
 sharePlaylist(){const pl=db.lists[page().pl];packPlaylist(pl.name,pl.tracks)},
 share(){packPlaylist(modalSong.title,[modalSong])},
 songLink(){const t=sharedSelection.tracks[0];send('share',{text:t.title+' — '+t.artist+'\n'+t.id})},
 themeHub(){show('themes','Temas','');themeGallery({})},
 sendTheme(){sharedSelection=stripTheme({...db,name:'Mi tema'});sharePanel('Mi tema','Color, fondo, botones y reproductor')},
 preview16(i){previewTheme(themes16[i])},
 apply16(){if(!validTheme(pendingTheme))return;
  for(const k of ['theme','style','lineStyle','shape','backdrop'])db[k]=pendingTheme[k];
  db.colorMode='manual';db.dynamic=db.backdrop==='art';save();apply();close();draw();if(!player.hidden)full();toast('Tema guardado')}
};

function syncVoiceIndex(){
 send('voiceIndex',{src:db.src,likes:db.likes.slice(0,300).map(({id,title,artist,cover,kind})=>({id,title,artist,cover,kind}))})
}
function volumeLabel(){return (state.mix?.game?tr('Juego · ','Game · '):'')+(state.mix?.level??100)+' %'}
function volumeButton(){return B('volumePanel',icon('headphones',false,15)+'<span>'+volumeLabel()+'</span>','appVolume','',tr('Volumen de Nextbox','Nextbox volume'))}
function refreshMixer(){
 const el=$('.appVolume span');if(el&&el.textContent!==volumeLabel())el.textContent=volumeLabel();
 const size=$('#cacheUsed');if(size)size.textContent=cacheSummary()
}
function volumePanel(){
 const m=state.mix||{level:100,bed:11};
 const range=(k,name,max)=>`<label class="gain"><span class="meta"><b>${name}</b><output>${m[k]} %</output></span><input type="range" aria-label="${name}" data-gain="${k}" min="0" max="${max}" value="${m[k]}" style="--progress:${m[k]*100/max}%"></label>`;
 show('volume',tr('Volumen de Nextbox','Nextbox volume'),range('level',m.game?tr('Juego','Game'):tr('Música','Music'),100)+
 '<p class="sub">'+tr('Ajusta la música sin cambiar el volumen del juego. Cada modo recuerda su nivel.','Adjust music separately from your game. Each mode remembers its level.')+'</p>'+
 action('mixGame',m.game?'check':'headphones',tr('Modo Juego','Game mode'),'',m.game?tr('Activado','On'):tr('Desactivado','Off'))+
 action('mixKeys',m.keys?'check':'tune',tr('Botones de volumen','Volume keys'),'',m.keys?tr('Solo la música mientras usas Nextbox','Music only while using Nextbox'):tr('Volumen del sistema','System volume'))+
 section('DJ Hibi')+range('bed',tr('Música mientras habla','Music under speech'),55))
}
document.addEventListener('input',({target:t})=>{
 const key=t.dataset.gain;if(!['level','bed'].includes(key))return;
 t.previousElementSibling.querySelector('output').value=t.value+' %';
 t.style.setProperty('--progress',100*t.value/t.max+'%');send('mix',{[key]:+t.value})
});
function mbLabel(v){return v>=1024?(v/1024)+' GB':v+' MB'}
function cacheSummary(){return ((state.cacheBytes||0)/1048576).toFixed(1)+' MB / '+mbLabel(state.cacheMB||512)}
function cachePanel(){
 const picker=(cmd,values,selected,label)=>'<div class="choices cacheOptions">'+values.map(n=>choice(cmd,label(n),n,n===selected)).join('')+'</div>';
 show('cache','Caché de reproducción','<strong id="cacheUsed">'+cacheSummary()+'</strong>'+
 '<p class="sub">Primero se carga la canción actual. Si hay margen, se preparan hasta tres más. Los fragmentos guardados ayudan cuando se corta la conexión. Usa Descargas para escuchar pistas completas sin red.</p>'+
 section('Canciones anteriores')+picker('keepPast',[0,1,3,5,10,15,25],state.keepPast??5,String)+
 section('Espacio máximo')+picker('cacheSize',[64,128,256,512,1024,2048,3072,4096,5120],state.cacheMB||512,mbLabel)+
 action('playback','tune','Precarga con datos móviles','',state.low?'Suspendida en modo ahorro':state.mobileWarm?'Activada':'Desactivada')+action('emptyCache','trash','Vaciar caché'))
}
let bulletins={items:[]};
function hasNews(){return bulletins.items.some(n=>n.id&&!db.readNews?.includes(n.id))||!!bulletins.ready}
function readInbox(){
 const news=bulletins.items;
 db.readNews=news.map(n=>n.id);save();
 document.querySelectorAll('[data-do=inbox]').forEach(el=>el.classList.toggle('unread',hasNews()));
 show('inbox',tr('Notificaciones','Notifications'),
 action('newsOpt',bulletins.alerts?'check':'moon','Avisos en el teléfono','',bulletins.alerts?(bulletins.push?'Activados · Firebase':'Activados · revisión periódica'):'Desactivados')+
 (bulletins.official?action('patchOpt',bulletins.patches?'check':'download','Parches automáticos','',bulletins.patches?'Descargar por Wi-Fi · tú decides cuándo instalar':'Desactivados'):'')+
 (bulletins.update?primary('updateNow','download',(bulletins.ready?'Instalar ':'Descargar ')+bulletins.update):'')+
 section('Novedades')+(news.length?news.map(n=>`<article class="notice"><small>${esc(n.date||'')}</small><h3>${esc(n.title)}</h3><p>${esc(n.body)}</p></article>`).join(''):empty('moon','Estás al día')))
}
