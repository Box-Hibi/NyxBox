'use strict';
let discordProfile={},themes16=[],pendingTheme,sharedSelection;
const communitySeed={"version":1,"themes":[{"format":"nyx-theme-1","name":"Órbita","theme":"#a897ff","style":"immersive","lineStyle":"wave","shape":"glass","backdrop":"art"},{"format":"nyx-theme-1","name":"Menta","theme":"#65edbd","style":"classic","lineStyle":"bars","shape":"circle","backdrop":"black"},{"format":"nyx-theme-1","name":"Cereza","theme":"#ff729d","style":"vinyl","lineStyle":"light","shape":"pill","backdrop":"tint"},{"format":"nyx-theme-1","name":"Polar","theme":"#83caff","style":"poster","lineStyle":"steps","shape":"squircle","backdrop":"art"}]};
const hibiLooks={ink:'Tinta',pulse:'Pulso',chrome:'Cromo'},hibiMoods={natural:'Natural',soft:'Suave',up:'Enérgica'};
function hibiImage(cover=false){
 if(profilePic(db.hibiImage))return artwork({cover:db.hibiImage},false,'hibiPic');
 const style=Object.prototype.hasOwnProperty.call(hibiLooks,db.hibiLook)?db.hibiLook:'ink';
 return '<span aria-hidden="true" class="hibiPic '+style+(cover?' sleeve':' badgeArt')+'"></span>'
}
const hibiMicIcon='<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" aria-hidden="true"><rect x="8.5" y="2" width="7" height="13" rx="3.5"/><path d="M5 10.5v1a7 7 0 0 0 14 0v-1M12 19v3m-3 0h6"/></svg>';
function micButton(action){return B(action,hibiMicIcon,'icon hibiMic','','Hablar con DJ Hibi')}
function ranking(){
 const frequent=popular(),pool=uniq([...library,...db.history,...all(),...frequent,...queue,...feedTracks()]).filter(t=>t.kind==='song'&&/^(content|https):\/\//.test(t.id));
 const local=new Set(library.map(t=>t.id)),likes=new Set(db.likes.map(t=>t.id)),artists=new Map(),counts=new Map();
 function score(t,weight){if(t.artist)artists.set(t.artist,(artists.get(t.artist)||0)+weight)}
 frequent.forEach(t=>{let x=Math.log1p((+t.seconds||0)/40);score(t,x);counts.set(t.id,x)});
 db.likes.forEach(t=>score(t,1.5));db.history.slice(0,30).forEach((t,i)=>score(t,(30-i)/15));
 const online=navigator.onLine!==false;
 const recents=new Set(db.history.slice(0,4).map(t=>t.id));
 return pool.filter(t=>online||local.has(t.id)).map(t=>{
  const rank=(t.id===current()?.id?-100:0)+(local.has(t.id)?4:0)+(likes.has(t.id)?3:0)
   +Math.min(6,artists.get(t.artist)||0)+(counts.get(t.id)||0)-(recents.has(t.id)?4:0)+Math.random()*1.2;
  return {rank,t}
 }).sort((a,b)=>b.rank-a.rank).slice(0,300).map(x=>x.t)
}
function hibiPanel(){
 const variants=action=>{
  const [key,options,defaultValue]=hibiControls[action];
  const selected=action==='djLook'&&profilePic(db.hibiImage)?'':db[key]||defaultValue;
  return Object.entries(options).map(([k,v])=>choice(action,v,k,selected===k)
   .replace('<button ','<button aria-pressed="'+(selected===k)+'" ')).join('')
 };
 show('dj','DJ Hibi',`<div class="djCard">
 <div class="djLead">${B('choosePicture',hibiImage(true),'djAvatar','hibi','Elegir una foto de la galería')}
 <div><h2>Hola, ${esc(trimmedName())}</h2><p id="djStatus" role="status" aria-live="polite">¿Qué te apetece escuchar?</p></div></div>
 <div class="buttons">${primary('djMix','play','Elige por mí')+I('djCancel','close','Cancelar petición')}</div></div>
 <div class="field">${micButton('djMic')}<input maxlength="240" id="djPrompt" aria-label="Petición para DJ Hibi" placeholder="Pon una canción…" enterkeyhint="send">${I('djAsk','arrow','Enviar petición')}</div>
 <div id="systemVoice" hidden><p>El dictado de Android puede procesar tu voz por internet.</p>${B('djSystem','Usar una vez','choice')}</div>
 <p class="djHint">Prueba «Busca Me rehúso de Danny Ocean y reprodúcela» o «Siguiente canción».</p>
 <div class="line"><h3 class="grow">Voz</h3>${B('djPreview',icon('play',true,15)+'Probar voz','djPreview')}</div>
 <div class="djOptions duo" role="group" aria-label="Voz">${variants('djSpeaker')}</div>
 <div class="djOptions" role="group" aria-label="Estilo de voz">${variants('djMood')}</div>
 <h3 class="djCommentTitle">Comentarios</h3>
 <div class="djOptions" role="group" aria-label="Comentarios de Hibi">${variants('djComment')}</div>
 <p class="djHint" id="commentHint">${commentHint[db.hibiComment||'radio']}</p>
 <div class="line"><h3 class="grow">Portada y botón</h3>${B('choosePicture','Mi foto','djPreview','hibi','Elegir foto de la galería')}</div>
 <div class="djOptions">${variants('djLook')}</div>
 <p class="sub">El micrófono solo se activa al tocarlo. Tu historial y la voz de Hibi se procesan en el teléfono. Para buscar fuera de tu biblioteca se envía el título al catálogo.</p>`)
}
function leaveHibi(){send('leaveHibi')}
const hibiSpeakers={dora:'Dora',alex:'Alex'},hibiComments={radio:'Radio',ask:'A pedido',off:'Sin voz'};
const commentHint={
 radio:'Hibi presenta tu elección y comenta cada tres avances automáticos mientras la app está visible.',
 ask:'Hibi habla solo al pedir una recomendación. Las canciones que pidas por nombre suenan directamente.',
 off:'Reproduce sin locución. Puedes seguir hablando con Hibi y probar las voces.'
};
function hibiContext(t,segue=false){
 const prefs={name:db.name||'',speaker:db.hibiSpeaker||'dora',mood:db.hibiMood||'natural',comment:db.hibiComment||'radio'};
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
 const songs=preview&&current()?[current()]:ranking();
 const prefs=hibiContext(songs[0]);
 $('#djStatus').textContent='Preparando…';
 send('hibi',{query,...prefs,songs:preview?songs.slice(0,1):songs,provider:db.src,online:navigator.onLine!==false,preview})
}
const hibiControls={
 djLook:['hibiLook',hibiLooks,'ink'],djMood:['hibiMood',hibiMoods,'natural'],
 djSpeaker:['hibiSpeaker',hibiSpeakers,'dora'],djComment:['hibiComment',hibiComments,'radio']
};
function hibiChange(key,value){
 const [setting,options]=hibiControls[key];
 if(!Object.prototype.hasOwnProperty.call(options,value))return;
 db[setting]=value;
 if(key==='djLook'){
  delete db.hibiImage;
  const b=$('.djKey');if(b)b.innerHTML=hibiImage();
  const a=$('.djAvatar');if(a)a.innerHTML=hibiImage(true)
 }
 if(key==='djComment'){
  $('#commentHint').textContent=commentHint[value];
  if(value!=='radio'){send('stopHibiRadio');$('#djStatus').textContent='¿Qué te apetece escuchar?'}
 }
 save();
 for(const el of $$('#sheet [data-do='+key+']')){
  const active=el.dataset.a===value;
  el.classList.toggle('active',active);el.setAttribute('aria-pressed',String(active))
 }
}
function communityView(){
 const p=discordProfile;
 show('community','Comunidad',`<div class="discordCard"><strong>Discord</strong><p>${esc(p.name||'NyxBox · Comunidad')}</p>${primary('server','link','Entrar al servidor')}</div>`+
 (p.configured?(p.name?action('unlink','close','Desvincular cuenta'):action('connect','user','Vincular Discord'))+
 action('presence','music','Rich Presence','',p.presence?'Compartiendo tu canción · Toca para ocultar':'Compartir título y artista en Discord'):
 '<p class="sub">Inicio de sesión y Rich Presence pendientes de configuración.</p>')+
 section('Personaliza NyxBox')+action('themeHub','custom','Temas de la comunidad')+action('sendTheme','share','Compartir mi tema')+
 action('openJson','download','Abrir playlist o tema JSON')+action('themeRepo','link','Publicar un tema en GitHub'))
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
 action('jsonOut','share','Enviar JSON por Discord','discord')+action('jsonOut','link','Compartir JSON en otra app','other')+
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
 show('themes','Temas',`<p class="sub">${received.length?'Catálogo de GitHub':'Colección incluida · sin conexión al catálogo'}</p><div class="themeGrid">${themes16.map((t,i)=>B('preview16',`<i style="background:${t.theme}">${icon('play',true,23)}</i><strong>${esc(t.name)}</strong><small>${esc(skins[t.style])}</small>`,'tile16',i)).join('')}</div>`+action('themeRepo','link','Enviar un tema'))
}
function previewTheme(t){
 if(!validTheme(t))return;
 pendingTheme=stripTheme(t);
 show('preview16',t.name,`<div class="themeDemo" style="--accent:${t.theme}">${styleScene(current()||db.history[0],t.style,skins[t.style])}</div>`+primary('apply16','check','Guardar y aplicar'))
}
function socialEvent(name,v){
 if(name==='hibiSegue'){
  if(foreground&&!document.hidden&&(!dialog||dialog==='dj')&&!state.video&&(db.hibiComment||'radio')==='radio'){
   const song=queue.find(t=>t.id===v);
   if(song)send('hibiSegue',{id:v,...hibiContext(song,true)})
  }
  return true
 }
 if(name==='hibiListening'){
  if(dialog!=='dj')return true;
  const el=$('[data-do=djMic]');if(!el)return true;
  el.setAttribute('aria-label',v?'Detener micrófono':'Hablar con DJ Hibi');
  el.setAttribute('aria-pressed',String(v));el.classList.toggle('recording',v);
  el.innerHTML=v?'<span class="micStop"></span>':hibiMicIcon;return true
 }
 if(name==='hibiHeard'){
  if(dialog==='dj'&&foreground&&v){$('#djPrompt').value=v;requestHibi(v)}
  return true
 }
 if(name==='hibiSystem'){if(dialog==='dj')$('#systemVoice').hidden=false;return true}
 if(name==='hibiStatus'){if($('#djStatus'))$('#djStatus').textContent=v;else toast(v);return true}
 if(name==='profileLink'){discordProfile=v;if(dialog==='community')communityView();return true}
 if(name==='themes'){themeGallery(v);return true}
 if(name==='receivedJson'){receiveJson(v);return true}
 if(name==='picture'&&v.id==='hibi'){if(profilePic(v.url)){db.hibiImage=v.url;save();hibiPanel();const b=$('.djKey');if(b)b.innerHTML=hibiImage()}return true}
 return false
}
const socialActions={
 dj(){hibiPanel();requestHibi()},djSetup:hibiPanel,djMix:()=>requestHibi(),djCancel:()=>send('cancelHibi'),
 djListen(){hibiPanel();send('listenHibi')},djMic:()=>send('listenHibi'),
 djSystem(){$('#systemVoice').hidden=true;send('listenHibi',{system:true})},
 djPreview:()=>requestHibi('',true),djLook:v=>hibiChange('djLook',v),djMood:v=>hibiChange('djMood',v),
 djSpeaker:v=>hibiChange('djSpeaker',v),djComment:v=>hibiChange('djComment',v),
 djAsk(){const el=$('#djPrompt'),q=el.value.trim();if(q){el.blur();requestHibi(q)}else el.focus()},
 community:communityView,server:()=>send('community',{target:'server'}),themeRepo:()=>send('community',{target:'repo'}),
 connect:()=>send('discordLogin'),unlink:()=>send('discordLogout'),presence:()=>send('presence',{enable:!discordProfile.presence}),
 openJson:()=>send('pick',{type:8}),jsonOut:dest=>send('jsonShare',{data:sharedSelection,discord:dest==='discord'}),
 sharePlaylist(){const pl=db.lists[page().pl];packPlaylist(pl.name,pl.tracks)},
 share(){packPlaylist(modalSong.title,[modalSong])},
 songLink(){const t=sharedSelection.tracks[0];send('share',{text:t.title+' — '+t.artist+'\n'+t.id})},
 themeHub(){show('themes','Temas',shimmer(2));send('themes')},
 sendTheme(){sharedSelection=stripTheme({...db,name:'Mi tema'});sharePanel('Mi tema','Color, fondo, botones y reproductor')},
 preview16(i){previewTheme(themes16[i])},
 apply16(){if(!validTheme(pendingTheme))return;
  for(const k of ['theme','style','lineStyle','shape','backdrop'])db[k]=pendingTheme[k];
  db.colorMode='manual';db.dynamic=db.backdrop==='art';save();apply();close();draw();if(!player.hidden)full();toast('Tema guardado')}
};
