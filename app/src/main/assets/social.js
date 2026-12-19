'use strict';
let discordProfile={},themes16=[],pendingTheme,sharedSelection;
const communitySeed={"version":1,"themes":[{"format":"nyx-theme-1","name":"Órbita","theme":"#a897ff","style":"immersive","lineStyle":"wave","shape":"glass","backdrop":"art"},{"format":"nyx-theme-1","name":"Menta","theme":"#65edbd","style":"classic","lineStyle":"bars","shape":"circle","backdrop":"black"},{"format":"nyx-theme-1","name":"Cereza","theme":"#ff729d","style":"vinyl","lineStyle":"light","shape":"pill","backdrop":"tint"},{"format":"nyx-theme-1","name":"Polar","theme":"#83caff","style":"poster","lineStyle":"steps","shape":"squircle","backdrop":"art"}]};
const hibiLooks={pulse:'Pulso',ink:'Tinta',chrome:'Cromo'},hibiMoods={natural:'Natural',soft:'Suave',up:'Enérgica'};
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
 if(dialog!=='dj')return;
 const label=$('#airLabel');
 if(label)label.textContent=air?(state.playing?'En el aire':'En pausa'):'Tu radio';
 const btn=$('#airToggle');if(btn)btn.innerHTML=radioButtons();
 const s=$('#djStatus');if(s)s.textContent=line||(air?current()?.title||'En el aire':'¿Qué te apetece escuchar?')
}
function radioButtons(){
 return primary('djMix',air?'shuffle':'play',air?'Cambiar de aire':(db.hibiComment||'radio')==='radio'?'Iniciar radio':'Elige por mí')+
   (air?I('djCancel','close','Apagar la radio'):I('djCancel','close','Cancelar petición'))
}
function hibiImage(cover=false){
 if(profilePic(db.hibiImage))return artwork({cover:db.hibiImage},false,'hibiPic');
 const style=Object.prototype.hasOwnProperty.call(hibiLooks,db.hibiLook)?db.hibiLook:'pulse';
 return '<span aria-hidden="true" class="hibiPic '+style+(cover?' sleeve':' badgeArt')+'">'+(style==='pulse'&&cover?pulseMotion:'')+'</span>'
}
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
function hibiPanel(){
 const variants=action=>{
  const [key,options,defaultValue]=hibiControls[action];
  const selected=action==='djLook'&&profilePic(db.hibiImage)?'':db[key]||defaultValue;
  return Object.entries(options).map(([k,v])=>choice(action,v,k,selected===k)
   .replace('<button ','<button aria-pressed="'+(selected===k)+'" ')).join('')
 };
 show('dj','DJ Hibi',`<div class="djCard">
 <div class="djLead">${B('choosePicture',hibiImage(true),'djAvatar','hibi','Elegir una foto de la galería')}
 <div><small class="air"><span class="meterDj"><i></i><i></i><i></i><i></i></span><b id="airLabel">${air?'En el aire':'Tu radio'}</b></small><h2>Hola, ${esc(trimmedName())}</h2><p id="djStatus" role="status" aria-live="polite">${esc(airCaption||(air?current()?.title:'')||'¿Qué te apetece escuchar?')}</p></div></div>
 <div id="airToggle" class="buttons">${radioButtons()}</div></div>
 <div class="field">${micButton('djMic')}<input maxlength="240" id="djPrompt" aria-label="Petición para DJ Hibi" placeholder="Pon una canción…" enterkeyhint="send">${I('djAsk','arrow','Enviar petición')}</div>
 <div id="systemVoice" hidden><p>El dictado de Android puede procesar tu voz por internet.</p>${B('djSystem','Usar una vez','choice')}</div>
 <div class="djSuggestions">${suggestions().map(s=>B('djTry',esc(s),'choice',s)).join('')}</div>
 <div class="line"><h3 class="grow">Voz</h3>${B('djPreview',icon('play',true,15)+'Probar voz','djPreview')}</div>
 <div class="djOptions" role="group" aria-label="Voz">${variants('djSpeaker')}</div>
 <div class="djOptions" role="group" aria-label="Estilo de voz">${variants('djMood')}</div>
 <h3 class="djCommentTitle">Comentarios</h3>
 <div class="djOptions" role="group" aria-label="Comentarios de Hibi">${variants('djComment')}</div>
 <p class="djHint" id="commentHint">${commentHint[db.hibiComment||'radio']}</p>
 ${B('djBreaks','Durante la canción<span></span>','breakSwitch','','Permitir comentarios durante la canción').replace('<button ','<button role="switch" '+((db.hibiComment||'radio')==='radio'?'':'hidden ')+'aria-checked="'+(db.hibiBreaks!==false)+'" ')}
 <div class="line"><h3 class="grow">Portada y botón</h3>${B('choosePicture','Mi foto','djPreview','hibi','Elegir foto de la galería')}</div>
 <div class="djOptions">${variants('djLook')}</div>
 <p class="sub">El micrófono solo se activa al tocarlo. Tu historial y la voz de Hibi se procesan en el teléfono. Para buscar fuera de tu biblioteca se envía el título al catálogo.</p>`)
}
function suggestions(){
 const names=[...new Set([current(),...db.likes,...db.history,...feedTracks()].map(t=>t?.artist?.split(/,| & /)[0]).filter(a=>a&&a.length<28&&a!=='Artista'))];
 return ['Sorpréndeme',...names.slice(0,2).map(a=>'Algo de '+a),'Para entrenar','Algo tranquilo','Para estudiar']
}
function leaveHibi(){send('leaveHibi')}
const hibiSpeakers={pulso:'Pulso',dora:'Dora',alex:'Alex'},hibiComments={radio:'Radio',ask:'A pedido',off:'Sin voz'};
const commentHint={
 radio:'Hibi elige la música y presenta cada canción. Apaga la radio con la × junto al botón de mezcla.',
 ask:'Hibi habla solo al pedir una recomendación. Las canciones que pidas por nombre suenan directamente.',
 off:'Reproduce sin locución. Puedes seguir hablando con Hibi y probar las voces.'
};
function hibiContext(t,segue=false){
 const prefs={name:db.name||'',speaker:db.hibiSpeaker||'pulso',breaks:db.hibiBreaks!==false,mood:db.hibiMood||'natural',comment:db.hibiComment||'radio'};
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
 $('#djStatus').textContent='Preparando…';
 send('hibi',{query,...prefs,current:current()?.id||'',recent:db.history.slice(0,16).map(t=>t.id),cues,songs:preview?songs.slice(0,1):songs,provider:db.src,online:navigator.onLine!==false,preview})
}
const hibiControls={
 djLook:['hibiLook',hibiLooks,'pulse'],djMood:['hibiMood',hibiMoods,'natural'],
 djSpeaker:['hibiSpeaker',hibiSpeakers,'pulso'],djComment:['hibiComment',hibiComments,'radio']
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
  $('.breakSwitch').hidden=value!=='radio';
  $('#airToggle').innerHTML=radioButtons();
  if(value!=='radio'){setAir({active:false});send('stopHibiRadio');$('#djStatus').textContent='¿Qué te apetece escuchar?'}
 }
 if(air)send('hibiSettings',hibiContext());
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
 if(name==='hibiAir'){setAir(v);return true}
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
 dj:hibiPanel,
 djTry(q){$('#djPrompt').value=q;requestHibi(q)},
 djBreaks(){db.hibiBreaks=db.hibiBreaks===false;save();$('[data-do=djBreaks]').setAttribute('aria-checked',String(db.hibiBreaks));if(air)send('hibiSettings',hibiContext())},djSetup:hibiPanel,djMix:()=>requestHibi(),djCancel:()=>send('cancelHibi'),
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
