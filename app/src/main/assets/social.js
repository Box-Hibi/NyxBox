'use strict';
let discordProfile={},themes16=[],pendingTheme,sharedSelection;
const communitySeed={"version":1,"themes":[{"format":"nyx-theme-1","name":"Órbita","theme":"#a897ff","style":"immersive","lineStyle":"wave","shape":"glass","backdrop":"art"},{"format":"nyx-theme-1","name":"Menta","theme":"#65edbd","style":"classic","lineStyle":"bars","shape":"circle","backdrop":"black"},{"format":"nyx-theme-1","name":"Cereza","theme":"#ff729d","style":"vinyl","lineStyle":"light","shape":"pill","backdrop":"tint"},{"format":"nyx-theme-1","name":"Polar","theme":"#83caff","style":"poster","lineStyle":"steps","shape":"squircle","backdrop":"art"}]};
function hibiImage(){
 return profilePic(db.hibiImage)?artwork({cover:db.hibiImage},false,'hibiPic'):
 '<svg class="hibiPic" viewBox="0 0 88 88" aria-hidden="true"><circle cx="44" cy="44" r="44" fill="#312748"/><path d="M13 47a31 31 0 1 1 62 0" stroke="#d9c9ff" stroke-width="5" fill="none"/><path d="M20 54L24 24l13 10q7-3 14 0l13-10 4 30q0 17-24 17T20 54" fill="white"/><path d="M33 48l2 7m20-7-2 7" stroke="#241839" stroke-width="6" stroke-linecap="round"/><rect x="8" y="42" width="12" height="21" rx="6" fill="#92ffe6"/><rect x="68" y="42" width="12" height="21" rx="6" fill="#92ffe6"/></svg>'
}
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
 show('dj','DJ Hibi',`<div class="djCard">${B('choosePicture',hibiImage(),'djAvatar','hibi','Cambiar imagen de Hibi')}
 <h2>Hola, ${esc(trimmedName())}</h2><p id="djStatus" aria-live="polite">Elige una recomendación o escribe una orden.</p>
 <div class="buttons">${primary('djMix','play','Recomiéndame algo')+I('djCancel','close','Cancelar saludo')}</div></div>
 <label class="field"><input maxlength="240" id="djPrompt" placeholder="P. ej. siguiente canción">${I('djAsk','arrow','Enviar orden')}</label>
 <p class="sub">Tu historial se analiza en el teléfono. Las pistas en línea necesitan conexión. Toca la foto para cambiarla.</p>`)
}
function requestHibi(query=''){
 const songs=ranking();
 $('#djStatus').textContent='Preparando…';
 send('hibi',{query,name:db.name||'',personal:!!(db.likes.length||db.history.length||popular().length),songs})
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
 if(name==='hibiStatus'){if($('#djStatus'))$('#djStatus').textContent=v;else toast(v);return true}
 if(name==='profileLink'){discordProfile=v;if(dialog==='community')communityView();return true}
 if(name==='themes'){themeGallery(v);return true}
 if(name==='receivedJson'){receiveJson(v);return true}
 if(name==='picture'&&v.id==='hibi'){if(profilePic(v.url)){db.hibiImage=v.url;save();hibiPanel();const b=$('.djKey');if(b)b.innerHTML=hibiImage()}return true}
 return false
}
const socialActions={
 dj(){hibiPanel();requestHibi()},djSetup:hibiPanel,djMix:()=>requestHibi(),djCancel:()=>send('cancelHibi'),
 djAsk(){const q=$('#djPrompt').value.trim();if(q)requestHibi(q)},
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
