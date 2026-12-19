'use strict';
const $=s=>document.querySelector(s), $$=s=>[...document.querySelectorAll(s)];
const main=$('main'), player=$('#player'), mini=$('#mini'), sheet=$('#sheet'), shade=$('#shade');
const esc=(s='')=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const send=(cmd,data={})=>window.Nyx?.send(cmd,JSON.stringify(data));
const real=t=>t&&typeof t.id==='string'&&!t.id.startsWith('demo:');
const videoKey=t=>t?.id?.match(/[?&]v=([a-zA-Z0-9_-]{11})(?:[&#]|$)/)?.[1]||'';
const videoCapable=t=>!!videoKey(t)&&t?.source==='YouTube';
let db={name:'',colorMode:'manual',cinema:false,theme:'#c8adff',style:'ripple',radius:16,face:'sans',avatar:0,backdrop:'art',shape:'glass',lineStyle:'solid',homeStyle:'flow',letterSize:32,letterAlign:'left',letterMotion:'sweep',softLines:true,tempo:1,dock:true,motion:true,blur:true,dynamic:true,likes:[],lists:[],history:[],searches:[],lyrics:{},lyricSource:{},offset:{},fx:{bands:[0,0,0,0,0],on:false,bass:0,space:0},src:'yt'};
try{Object.assign(db,JSON.parse(localStorage.getItem('nyx1')||'{}'))}catch{}
if(!db.visual11){db.visual11=true;if(db.style==='classic')db.style='immersive'}
db.hibiMood='up';db.hibiSpeaker='pulso';db.hibiLook='pulse';db.hibiComment='radio';
document.documentElement.lang=db.uiLang==='en'?'en':'es';
const save=()=>{try{localStorage.setItem('nyx1',JSON.stringify(db))}catch{toast('No queda espacio para guardar los cambios')}};
if(!db.visual12){
 db.likes=db.likes.filter(real);db.history=db.history.filter(real);
 db.lists.forEach(p=>p.tracks=p.tracks.filter(real));
 for(const o of [db.lyrics,db.offset])for(const key in o)if(key.startsWith('demo:'))delete o[key];
 db.visual12=true;if(!db.dynamic)db.backdrop='black';save();
}
let state={idx:0,ms:0,dur:0,repeat:0,speed:1},queue=[],library=[],stats={},tab='home',stack=[],dialog='',modalSong=null;
let q='',kind='song',filter='all',results=[],busy=false,failed=false,token=0,lyricBusy='',lastLine=-1,offsetScroll=0,searchTimer,toastTimer,rangeHeld=false,connected=false;
const current=()=>queue[state.idx], songs=a=>a.filter(t=>t.kind==='song'), fav=t=>db.likes.some(s=>s.id===t?.id);
const uniq=a=>[...new Map(a.map(t=>[t.id,t])).values()];
const all=()=>uniq([...library,...db.likes,...db.lists.flatMap(p=>p.tracks)]);
const page=()=>stack[stack.length-1];
function toast(s){const t=$('#toast');t.hidden=false;t.textContent=s;clearTimeout(toastTimer);toastTimer=setTimeout(()=>t.hidden=true,2700)}
function time(sec){let n=Math.floor(Math.max(0,sec||0));return Math.floor(n/60)+':'+String(n%60).padStart(2,'0')}
const motion=()=>db.motion&&!matchMedia('(prefers-reduced-motion: reduce)').matches;
function animate(el,frames,ms=340,delay=0){
 if(!motion()||!el?.animate)return;
 return el.animate(frames,{duration:ms*db.tempo,delay,easing:'cubic-bezier(.18,.78,.19,1)',fill:'backwards'});
}
function apply(){
 const root=document.documentElement.style;
 root.setProperty('--accent',accent());root.setProperty('--glass',db.blur?'blur(24px)':'none');root.setProperty('--motion',motion()?220*db.tempo+'ms':'0ms');
 root.setProperty('--radius',db.radius+'px');
 document.body.dataset.face=db.face;
 document.body.dataset.backdrop=db.backdrop;document.body.dataset.shape=db.shape;document.body.dataset.line=db.lineStyle;
 document.body.dataset.home=db.homeStyle;root.setProperty('--lyricSize',db.letterSize+'px');document.body.classList.toggle('still',!motion());
 document.body.classList.toggle('flat',!db.dock);document.body.classList.toggle('clear',!db.blur);
}
const englishUI={"Inicio":"Home","Perfil":"Profile","Buscar":"Search","Biblioteca":"Library","Explorar":"Explore","Mi música":"My music","Explorar por género":"Browse by genre","Búsquedas recientes":"Recent searches","Todo":"All","Locales":"Local","Vídeos":"Videos","Listas":"Lists","Álbumes":"Albums","Artistas":"Artists","Canciones":"Songs","Descargas":"Downloads","Tus playlists":"Your playlists","Importar playlist":"Import playlist","Crear playlist":"Create playlist","Favoritos":"Favorites","Historial":"History","Más sonadas":"Most played","Escuchadas hace poco":"Recently played","Tu música":"Your music","Selección rápida":"Quick picks","Vídeos musicales":"Music videos","Buscar videoclips":"Find videos","Preferencias":"Preferences","Temas":"Themes","Abrir playlist o tema":"Open playlist or theme","Apariencia":"Appearance","Colores, portada y movimiento":"Colors, covers and motion","Sonido":"Sound","Control flotante":"Floating controls","Reproducción":"Playback","Búsqueda":"Search","Datos y almacenamiento":"Data and storage","Copias de seguridad y descargas":"Backups and downloads","Acerca de Nextbox":"About Nextbox","Idiomas":"Languages","Radio · Enérgica":"Pulso · Energetic","Velocidad, calidad y temporizador":"Speed, quality and sleep timer","Minimizar":"Minimize","Cerrar":"Close","A continuación":"Up next","Reproducir":"Play","Reproducir o pausar":"Play or pause","Pausar":"Pause","Anterior":"Previous","Siguiente":"Next","Favorito":"Favorite","Letra":"Lyrics","Cancelar":"Cancel","Guardar":"Save","Añadir":"Add","Volver":"Back","Notificaciones":"Notifications","Actualizar":"Refresh","Reintentar":"Retry","Personalizar":"Customize","Ver estadísticas":"View statistics","Aleatorio":"Shuffle","Hablar con DJ Hibi":"Speak to DJ Hibi","Añadir a playlist":"Add to playlist","Descargar":"Download","Compartir":"Share","Ecualizador":"Equalizer","Temporizador":"Sleep timer","Editar nombre":"Edit name","Exportar copia JSON":"Export JSON backup","Importar copia JSON":"Import JSON backup","Buscar en mi música":"Search my library","Mostrar el gato sobre otras aplicaciones":"Show the cat over other apps","Modo de repetición":"Repeat mode"};
const ui=s=>db.uiLang==='en'&&Object.prototype.hasOwnProperty.call(englishUI,s)?englishUI[s]:s;
const B=(cmd,content,cls='',arg='',label='')=>`<button class="${cls}" data-do="${cmd}" data-a="${esc(arg)}" ${label?'aria-label="'+esc(ui(label))+'"':''}>${content}</button>`;
const I=(cmd,key,name,arg='',active=false,size=23)=>B(cmd,icon(key,active&&key==='heart',size),'icon'+(active?' active':''),arg,name);
const action=(cmd,key,name,arg='',hint='',tile=false)=>B(cmd,(cmd==='languages'?languageIcon:icon(key))+`<span class="grow">${esc(cmd==='group'?name:ui(name))}${hint?'<small>'+esc(ui(hint))+'</small>':''}</span>`+icon('arrow',false,17),'action'+(tile?' tile':''),arg);
const choice=(cmd,label,val,on)=>B(cmd,esc(cmd==='genre'?label:ui(label)),'choice'+(on?' active':''),val);
const primary=(cmd,key,label,arg='')=>B(cmd,icon(key,false,19)+esc(ui(label)),'primary',arg);
const empty=(key,s)=>`<div class="empty">${icon(key,false,36)}${esc(s)}</div>`;
const section=(s,cmd='',arg='')=>`<div class="section"><h2>${esc(ui(s))}</h2>${cmd?B(cmd,icon('arrow',false,20),'moreSection',arg,'Ver '+s):''}</div>`;
const head=(s,btn='')=>`<header>${stack.length?I('back','back','Volver'):''}<h1 class="grow">${esc(ui(s))}</h1>${btn}</header>`;
const title=(s,sub)=>`<span class="grow"><strong>${esc(s)}</strong><small>${esc(sub)}</small></span>`;
const placeholder='data:image/svg+xml,'+encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"><path fill="#242428" d="M0 0h100v100H0z"/><path fill="none" stroke="#99999f" stroke-width="3.6" stroke-linejoin="round" stroke-linecap="round" d="M45 60V38l19-4v22M45 60a6 5 0 1 1-12 0 6 5 0 1 1 12 0M64 56a6 5 0 1 1-12 0 6 5 0 1 1 12 0"/></svg>');
// Start with the catalog thumbnail, then decode a larger variant before replacing it.
const offlineCovers=new Map(),knownArt=new Map(),pendingArt=new Map();
function hdOptions(t,src){
 if(!src.startsWith('https:'))return [];
 const url=new URL(src),host=url.hostname;
 if(/(^|\.)(googleusercontent\.com|ggpht\.com)$/.test(host)){
  return [src.replace(/=(?:w\d+(?:-h\d+)?|s\d+)(?=-|\?|$)/,'=w1200-h1200')].filter(x=>x!==src);
 }
 if(/(^|\.)ytimg\.com$/.test(host)&&videoKey(t)){
  return ['maxresdefault','sddefault'].map(n=>'https://i.ytimg.com/vi/'+videoKey(t)+'/'+n+'.jpg').filter(s=>s!==src);
 }
 return [];
}
function resolveArt(img){
 const raw=img.dataset.raw;
 if(!raw||!img.isConnected||img.naturalWidth>=1000||!img.dataset.hd)return;
 if(img.loading==='lazy'&&img.closest('.hero')&&Math.abs(img.getBoundingClientRect().left)>innerWidth*1.15)return;
 if(knownArt.has(raw)){delete img.dataset.hd;img.src=knownArt.get(raw);return}
 if(!pendingArt.has(raw)){
  const candidates=JSON.parse(img.dataset.hd);
  const job=(async()=>{
   for(const url of candidates){
    const probe=new Image();probe.decoding='async';probe.src=url;
    try{await probe.decode();if(probe.naturalWidth>Math.max(160,img.naturalWidth))return url}catch{}
   }
   return '';
  })().finally(()=>pendingArt.delete(raw));
  pendingArt.set(raw,job);
 }
 pendingArt.get(raw).then(url=>{
  if(!url){delete img.dataset.hd;return}
  if(knownArt.size>=64)knownArt.delete(knownArt.keys().next().value);
  knownArt.set(raw,url);
  if(!img.isConnected||img.dataset.raw!==raw)return;
  const swap=new Image();swap.src=url;
  swap.decode().then(()=>{if(img.isConnected&&img.dataset.raw===raw){delete img.dataset.hd;img.src=url}}).catch(()=>{});
 });
}
function artwork(t,wide=false,cls=''){
 let url=offlineCovers.get(t?.id)||t?.cover||'';
 if(!profilePic(url)&&!/^https:\/\/[a-zA-Z0-9.-]+\//.test(url)&&!/^art\/[a-f0-9-]+\.jpg$/.test(url))url=placeholder;
 const hd=wide&&url!==placeholder?hdOptions(t,url):[];
 const best=wide&&knownArt.get(url)||url;
 return `<img class="${cls}" alt="" ${offlineCovers.has(t?.id)&&/^https:\/\//.test(t.cover)?'data-fallback="'+esc(t.cover)+'"':''} decoding="async" ${wide===true?'fetchpriority="high"':'loading="lazy"'} ${url!==placeholder?'data-raw="'+esc(url)+'"':''} ${hd.length&&best===url?'data-hd="'+esc(JSON.stringify(hd))+'"':''} src="${esc(best)}">`;
}
document.addEventListener('load',e=>{if(e.target.tagName==='IMG'&&e.target.dataset.hd)resolveArt(e.target)},true);
document.addEventListener('error',e=>{
 const el=e.target;if(el.tagName!=='IMG'||el.src.startsWith('data:'))return;
 const original=el.dataset.raw;
 if(el.dataset.fallback){const source=el.dataset.fallback;delete el.dataset.fallback;el.src=source;return}
 if(original&&el.getAttribute('src')!==original){knownArt.delete(original);delete el.dataset.hd;el.src=original;return}
 if(el.dataset.hd&&el.dataset.hd!=='[]'){
  const urls=JSON.parse(el.dataset.hd);el.src=urls.shift();el.dataset.hd=JSON.stringify(urls);delete el.dataset.raw;return;
 }
 el.src=placeholder;
},true);
function shimmer(count=4,cat=false){
 return `<div class="shimmerList" role="status" aria-label="Cargando música">${cat?mascot():''}${'<div class="loadingRow"><i></i><span><b></b><b></b></span></div>'.repeat(count)}</div>`;
}
let catDelay;
function celebrate(){
 const el=$('#loveCat');clearTimeout(catDelay);
 el.innerHTML=mascot('love');el.hidden=false;
 el.getAnimations().forEach(a=>a.cancel());
 if(motion())el.animate([{opacity:0,transform:'translate(-50%,18px) scale(.62)'},{opacity:1,transform:'translate(-50%,0) scale(1.1)',offset:.25},{opacity:1,transform:'translate(-50%,0) scale(1)',offset:.78},{opacity:0,transform:'translate(-50%,-20px) scale(.86)'}],{duration:1050*db.tempo,easing:'linear',fill:'forwards'});
 catDelay=setTimeout(()=>{el.hidden=true;el.innerHTML=''},motion()?1060*db.tempo:630);
}
function row(t,i,mode='row'){
 let x=mode==='queue',info=t.kind!=='song'?t.kind==='artist'?'Artista':(t.artist||'Lista'):(t.artist||'Artista')+(t.downloaded?' · Descargada':'');
 return `<div class="row ${(x?state.idx===i:current()?.id===t.id)?'current':''}" data-track="${esc(t.id)}">${B(x?'skip':'row',listArt(t)+title(t.title,t.kind==='list'&&t.source==='YouTube'?'Lista':info),'line grow',i)}
 ${x?I('remove','close','Quitar',i,false,19)+B('grip',icon('grip'),'icon grip',i,'Arrastrar o mover con las flechas'):
 (t.duration?'<span class="duration"><i class="levels"><i></i><i></i><i></i><i></i></i><span>'+time(t.duration)+'</span></span>':'')+(t.kind==='song'?I('menu','more','Opciones de '+t.title,i):I('row','arrow','Abrir',i))}</div>`;
}
let visibleTracks=[],take=60;
function rows(items,emptyText='Todavía no hay canciones aquí.'){
 visibleTracks=items;
 return items.length?items.slice(0,take).map((t,i)=>row(t,i)).join('')+(items.length>take?B('more','Mostrar más','choice'):''):empty('music',emptyText);
}
const trimmedName=()=>db.name.trim()||'Oyente';
const avatar=()=>profilePic(db.photo)?artwork({cover:db.photo},false,'monogram'):`<span class="monogram tint${+db.avatar||0}">${esc(trimmedName().charAt(0).toUpperCase())}</span>`;
let feed={},requests=new Map(),feedSerial=120000,opening='',feedAttempted=false,feedError=false;
try{
 const cache=JSON.parse(localStorage.getItem('nyx-feed-v1')||'{}');
 if(Date.now()-cache.time<30*86400000)feed=cache.data||{};
}catch{}
const feedGroups=()=>[...(feed.home||[]),...(feed.charts||[]),...(feed.extra||[])];
const feedItems=()=>uniq(feedGroups().flatMap(g=>g.items));
const feedTracks=()=>songs(feedItems());
function getFeed(force=false){
 if(!db.started||!connected||requests.size||(!force&&feedAttempted))return;
 if(navigator.onLine===false){feedError=true;if(tab==='home'&&!page())draw();return}
 feedAttempted=true;feedError=false;
 if(!force&&feed.home?.length&&feedTracks().length>10&&Date.now()-feed.updated<3*3600000)return;
 for(const area of ['home','charts']){
  const tag=++feedSerial;requests.set(tag,{area});send('feed',{area,token:tag});
 }
 if(tab==='home'&&!page())draw();
}
function feedAnswer(v){
 const req=requests.get(v.token);if(!req)return;
 requests.delete(v.token);
 const list=Array.isArray(v.data)?v.data:[];
 if(list.length){
  if(req.area==='extra'){
   const items=songs(list).slice(0,45).map(t=>req.clip?{...t,clip:true}:t);
   if(items.length)feed.extra=[{title:req.name,items,parent:req.id},...(feed.extra||[]).filter(g=>g.title!==req.name)].slice(0,3);
  }else{
   feed[req.area]=list;
   if(req.area==='home')feed.updated=Date.now();
   const few=feedTracks().length<15,groups=list.flatMap(g=>g.items.map(t=>({t,label:g.title})));
   const charts=req.area==='charts';
   const selected=groups.filter(({t})=>t.kind==='list'&&t.browse?.startsWith('VL')).slice(0,charts?2:few?1:0);
   if(!selected.length&&few)selected.push(...groups.filter(({t})=>t.kind==='album'&&t.browse).slice(0,1));
   for(const {t,label} of selected){
    const tag=++feedSerial;requests.set(tag,{area:'extra',id:t.id,name:t.title,clip:/v[ií]deos?/i.test(label+' '+t.title)});
    send('collection',{token:tag,id:t.id,browse:t.browse});
   }
  }
  try{localStorage.setItem('nyx-feed-v1',JSON.stringify({data:feed,time:Date.now()}))}catch{}
 }else if(req.area!=='extra')feedError=true;
 if(waitingForMusic&&(feedTracks().length||!requests.size)){
  waitingForMusic=false;
  if(foreground&&tab==='home'&&!page()&&player.hidden&&!dialog)requestHibi();else starting=false
 }
 if(tab==='home'&&!page()&&player.hidden)draw();
}
function playlistArt(t){
 // Use a real track from a chart when possible, without the service's playlist badge.
 if(t.kind!=='list'||t.source!=='YouTube')return t;
 const group=feed.extra?.find(g=>g.parent===t.id||g.title===t.title);
 const song=group?.items.find(s=>s.cover);
 return {...t,cover:song?.cover||'',unopened:!song};
}
function feedCard(t,cmd='feature',wide=false){
 const preview=playlistArt(t);
 const label=(t.kind==='list'?'Lista':t.artist)||({album:'Álbum',list:'Lista',artist:'Artista',song:'Canción'})[t.kind];
 return B(cmd,`<span class="tileArt">${listArt(t)}${wide?icon('play',true,20):''}</span><strong>${esc(t.title)}</strong><small>${esc(label)}</small>`,'card '+(wide?'movie ':'')+(t.kind==='artist'?'portrait':''),t.id);
}
function topBar(){
 return `<header><span class="brand line">${logo}Nextbox</span><div class="line">${I('refresh','sync','Actualizar')+B('inbox',bell,'icon'+(hasNews()?' unread':''),'','Notificaciones')+B('tab',avatar(),'avatar','user','Perfil')}</div></header>`;
}
function home(){
 const allTracks=feedTracks(),videos=allTracks.filter(t=>t.clip),collections=feedItems().filter(t=>t.kind!=='song');
 const featured=(allTracks.length?allTracks:collections.map(playlistArt).filter(t=>!t.unopened)).slice(0,6);
 const recent=uniq([...db.history,...library,...db.likes]).slice(0,14);
 const heroes=stationHero()+featured.map((t,i)=>`<article class="hero">
  ${artwork(t,i===0?true:"onview")}
  <div class="story"><div class="kicker">${t.clip?icon('video',false,16)+'Vídeo musical':t.kind==='song'?'':icon('spark',true,15)+'Selección del día'}</div>
  <h1>${esc(t.title)}</h1><p class="cut">${esc(t.artist)}</p>
  <div class="line">${B('feature',icon('play',true,16)+(t.kind==='song'?'Reproducir':'Explorar'),'primary',t.id)}
  ${t.kind==='song'?I('heartFeature','heart','Favorito',t.id,fav(t),21):''}
  ${videoCapable(t)?I('watch','video','Ver vídeo',t.id,false,20):''}</div></div></article>`).join('');
 const saved=B('list',`${db.likes.length?mosaic(db.likes):'<span class="loved">'+icon('heart',false,45)+'</span>'}<strong>Favoritos</strong><small>${db.likes.length===1?'1 canción':db.likes.length+' canciones'}</small>`,'card','likes');
 const board=featured.length?`<div class="billboard"><div class="heroes rail">${heroes}</div>${topBar()}
 <div class="dots">${[null,...featured].map((_,i)=>`<span class="${i?'':'on'}"></span>`).join('')}</div></div>`:
 `<div class="noFeed">${topBar()}${requests.size?'<div class="feedLoad" role="status" aria-label="Cargando recomendaciones"><div class="mockHero"><b></b><b></b><b></b></div></div>':
 `<div class="offline"><h1>Descubrir</h1><p>Conéctate para cargar las recomendaciones de hoy.</p><div class="line">${primary('refresh','sync','Reintentar')+I('tab','library','Abrir biblioteca','library')}</div></div>`}</div>`;
 const quick=allTracks.slice(0,18).map((t,i)=>B('feature',artwork(t)+title(t.title,t.artist)+icon('play',true,16),'line pick',t.id)).join('');
 const old=recent.length?section(db.history.length?'Escuchadas hace poco':'Tu música','list',db.history.length?'history':'all')+'<div class="rail">'+saved+recent.map(t=>feedCard(t,'recent')).join('')+'</div>':'';
 const picks=quick?section('Selección rápida','shelf','quick')+`<div class="quickRail">${quick}</div>`:'';
 const clips=videos.length?section('Vídeos musicales','shelf','clips')+'<div class="rail">'+videos.slice(0,14).map(t=>feedCard(t,'watch',true)).join('')+'</div>':
  allTracks.length&&!requests.size?section('Buscar videoclips')+'<div class="rail">'+allTracks.slice(0,10).map(t=>feedCard(t,'findVideo',true)).join('')+'</div>':'';
 const shelves=feedGroups().map((g,i)=>{
  const items=g.items.filter(t=>!allTracks.slice(0,18).some(x=>x.id===t.id)&&!t.clip);
  return items.length?section(g.title,'shelf',i)+'<div class="rail">'+items.slice(0,15).map(t=>feedCard(t)).join('')+'</div>':'';
 }).join('');
 const lists=db.lists.length?section('Tus playlists','tab','library')+'<div class="rail">'+db.lists.map((p,i)=>B('playlist',playlistArt15(p)+title(p.name,p.tracks.length+' canciones'),'card',i)).join('')+'</div>':'';
 return board+(!featured.length?B('dj',hibiImage()+stationHeading()+icon('play',true,17),'stationOffline'):'')+(feedError&&featured.length&&!requests.size?B('refresh',icon('sync',false,16)+'Actualizar selección','cacheNotice'):'')+
 (db.homeStyle==='quick'?picks+old:old+picks)+clips+shelves+lists+
 (!quick&&requests.size?shimmer(4):!quick&&!recent.length&&!featured.length?'<div class="offlineRows" aria-hidden="true">'+shimmer(3)+'</div>':'')+
 (db.likes.length&&!recent.length?saved:'')+
 section('Explorar por género','tab','search')+`<div class="grid">${genres.slice(0,4).map(genre).join('')}</div>`;
}
const genres=['Lo-fi','Pop latino','Indie','Electrónica','K-pop','Rock','Anime','Salsa','Instrumental','Reguetón','Jazz','Bachata'];
function genre(g,i){
 const color=['#6c50a6','#bf4a40','#105877','#7460c0','#a1426a','#784630','#4c75b8','#c16a32','#42604d','#913854','#5c4a97','#3c7377'][i];
 return B('genre',`<span>${esc(g)}</span>${icon(['headphones','music','disc','eq','heart','bars','star','play','lyrics','moon','user','video'][i],false,56)}`,'genre',g).replace('class="genre"',`class="genre" style="--hue:${color}"`);
}
const providers={yt:'YouTube Music',sc:'SoundCloud',bc:'Bandcamp',local:'Mi música'};
function searchView(){
 return head('Buscar',I('source','tune','Filtrar búsqueda'))+`<div class="field">${icon('search')}<input id="query" type="search" autocomplete="off" placeholder="${tr('Canción, artista o enlace','Song, artist or link')}" value="${esc(q)}" enterkeyhint="search">${I('submit','arrow','Buscar')}</div>
 <div class="choices">${choice('provider','Explorar',db.src==='local'?'yt':db.src,db.src!=='local')+choice('provider','Mi música','local',db.src==='local')}</div>
 <div id="results">${searchResults()}</div>`;
}
function searchResults(){
 if(!q)return (db.searches.length?section('Búsquedas recientes')+`<div class="choices">${db.searches.map(s=>choice('genre',s,s,false)).join('')}</div>`:'')+
 section('Explorar por género')+`<div class="grid">${genres.map(genre).join('')}</div>`;
 const types=({yt:['song','artist','album','list','video'],sc:['song','artist','list'],bc:[],local:[]})[db.src];
 const names={song:'Canciones',artist:'Artistas',album:'Álbumes',list:'Listas',video:'Vídeos',clips:'Más clips'};
 return `<div class="choices">${types.map(v=>choice('kind',names[v],v,kind===v||v==='video'&&kind==='clips')).join('')}</div>`+
 (db.src==='yt'&&videoSearch()?`<div class="choices services">${choice('kind','Music','video',kind==='video')+choice('kind','YouTube','clips',kind==='clips')+choice('externalClip','Vimeo ↗','v',false)+choice('externalClip','Dailymotion ↗','d',false)}</div>${clipTarget&&clipTarget===current()?.id?'<p class="sub">Elige un vídeo para acompañar la canción actual. El audio seguirá sonando.</p>':''}`:'')+
 (busy||failed?
  (results.length?section('En este dispositivo')+rows(results):'')+
  (busy?shimmer(4,true):
  '<div class="retrySearch">'+empty('link',navigator.onLine===false?'Sin conexión. Tu música guardada sigue disponible.':'El catálogo no responde. Inténtalo de nuevo.')+primary('submit','repeat','Reintentar')+'</div>'):
 (!videoSearch()&&songs(results).length>1?`<div class="buttons">${primary('playAll','play','Reproducir')+choice('saveAll','Crear playlist','',false)}</div>`:'')+rows(results,'No hay coincidencias. Prueba con otro nombre.'));
}
function refreshResults(){
 const el=$('#results');if(!el)return;
 const x=$('#results .choices')?.scrollLeft;el.innerHTML=searchResults();
 if(x&&$('#results .choices'))$('#results .choices').scrollLeft=x;
}
const searchCache=new Map();
const norm=s=>s.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'').trim();
let pendingKey='',searchTicket=0,localMatches=[];
function searchNow(value=q,remember=true){
 clearTimeout(searchTimer);take=60;
 q=value.trim();
 const key=JSON.stringify([db.src,kind,q.toLowerCase()]);
 if(q&&remember){db.searches=[q,...db.searches.filter(s=>s!==q)].slice(0,12);save()}
 if(busy&&pendingKey===key)return;
 searchTicket=++token;failed=false;busy=false;results=[];pendingKey=key;localMatches=[];
 if(q){
  const terms=norm(q).split(/\s+/);
  const nearby=db.src==='local'?all():library;
  if(kind==='song'||db.src==='local')localMatches=nearby.filter(t=>{
   const title=norm([t.title,t.artist,t.album].join(' '));return terms.every(part=>title.includes(part));
  });
  results=localMatches;
  if(db.src!=='local'){
   const cached=searchCache.get(key);
   if(cached&&Date.now()-cached.at<300000)results=uniq([...localMatches,...cached.data]);
   else if(navigator.onLine===false)failed=true;
   else{busy=true;send('search',{q,kind,src:db.src,token:searchTicket})}
  }
 }
 refreshResults();
}
function libraryView(){
 const list=db.lists.map((p,i)=>B('playlist',playlistArt15(p)+title(p.name,p.tracks.length+' canciones')+icon('arrow',false,18),'action',i)).join('');
 const filters={all:'Todo',local:'Locales',offline:'Descargas',lists:'Playlists',artists:'Artistas',albums:'Álbumes'};
 const types=`<div class="choices">${Object.entries(filters).map(([v,n])=>choice('filter',n,v,v===filter)).join('')}</div>`;
 const controls=`<div class="grid">${[['heart','Favoritos','likes'],['download','Descargas','offline'],['clock','Historial','history'],['bars','Más sonadas','top']].map(([k,s,v])=>B('list',(group(v)?.some(t=>t.cover)?mosaic(group(v)):icon(k))+ui(s),'quick',v)).join('')}</div>`;
 const lists=section('Tus playlists')+(list||'<p class="sub">'+tr('Aquí aparecerán tus playlists.','Your playlists will appear here.')+'</p>');
 let body=controls+lists+section('Canciones')+rows(all());
 if(filter==='lists')body=lists;
 if(filter==='local'||filter==='offline')body=rows(group(filter),filter==='local'?'Usa el botón + para añadir audio del teléfono.':'Abre el menú de una canción en línea y elige Descargar.');
 if(filter==='artists'||filter==='albums'){
   const key=filter==='artists'?'artist':'album';
   body=[...new Set(all().map(t=>t[key]).filter(Boolean))].map(n=>action('group',key==='artist'?'user':'disc',n,n,'',true)).join('')||empty('disc','No hay metadatos disponibles.');
 }
 return head('Biblioteca',`<div class="tools libraryTools">${I('localSearch','search','Buscar en mi música')+I('importList','link','Importar playlist')+I('add','plus','Añadir')}</div>`)+types+'<div id="transfers">'+transferPanel()+'</div>'+body;
}
function popular(period=''){
 const map=new Map();
 for(const [month,data] of Object.entries(stats))if(month.startsWith(period)){
  for(const track of Object.values(data)){
   let t=map.get(track.id);
   if(!t)map.set(track.id,{...track});else t.seconds+=track.seconds;
  }
 }
 return [...map.values()].sort((a,b)=>b.seconds-a.seconds);
}
const group=k=>({history:db.history,likes:db.likes,local:library.filter(t=>!t.downloaded),offline:library.filter(t=>t.downloaded),top:popular(),all:all()})[k]||[];
const names={likes:'Favoritos',history:'Historial',offline:'Descargas',top:'Más sonadas',all:'Canciones'};
function tracksOf(p){return p.key?group(p.key):p.pl!==undefined?db.lists[p.pl]?.tracks||[]:p.tracks||[]}
function artistView(p,a){
 const profile=p.profile||{},cover=profile.cover?{cover:profile.cover}:p.cover;
 const count=profile.subscribers??p.cover?.subscribers;
 const subscribers=profile.subscriberLabel||(Number.isFinite(count)&&count>=0?new Intl.NumberFormat('es-EC').format(count)+' suscriptores':'Artista');
 const albums=profile.albums||[],bio=profile.description||'';
 return `<div class="artistHero">
 ${artwork(cover,true)}${head('',a.length?I('saveAll','list','Guardar canciones'):'')}
 <div class="artistText"><h1>${esc(profile.name||p.name)}</h1><p>${esc(subscribers)}</p>
 ${a.length?'<div class="line">'+primary('playAll','play','Reproducir')+I('mix','shuffle','Mezclar')+'</div>':''}</div></div>
 ${bio?'<p class="artistBio">'+esc(bio)+'</p>':''}
 ${albums.length?section('Álbumes y sencillos')+'<div class="rail">'+albums.map((t,i)=>B('artistRelease',artwork(t)+title(t.title,t.artist||'Álbum'),'card',i)).join('')+'</div>':''}
 ${p.busy?shimmer(4):p.failed?empty('link','No pudimos cargar el perfil.')+primary('retryCollection','repeat','Reintentar'):a.length?section('Canciones')+rows(a):''}`;
}
function albumView(p,a){
 const record=p.cover||{},pic=record.cover?record:a.find(t=>t.cover);
 const artists=[...new Set(a.map(t=>t.artist).filter(Boolean))];
 const artist=record.artist||(artists.length===1?artists[0]:artists.length?'Varios artistas':'');
 const duration=a.reduce((s,t)=>s+(+t.duration||0),0);
 const meta=['Álbum',record.year||'',a.length?a.length+(a.length===1?' canción':' canciones'):'',duration&&a.every(t=>t.duration>0)?(duration<60?time(duration):Math.round(duration/60)+' min'):''].filter(Boolean);
 visibleTracks=a;
 return `<div class="albumPage"><div class="albumHero">
 <div class="albumLight">${artwork(pic,true)}</div>
 ${head('',a.length?'<div class="tools">'+I('downloadList','download','Descargar álbum')+I('saveAll','list','Crear playlist con el álbum')+'</div>':'')}
 ${artwork(pic,true,'albumSleeve')}
 <div class="albumCaption"><h1>${esc(p.name)}</h1>${artist?'<p>'+esc(artist)+'</p>':''}<small>${esc(meta.join(' · '))}</small>
 ${a.length?'<div class="albumButtons">'+primary('albumStart','play','Reproducir')+primary('mix','shuffle','Aleatorio')+'</div>':''}</div></div>
 <div class="albumTracks">${p.busy?shimmer(5):p.failed?empty('link','No se pudo abrir el álbum.')+primary('retryCollection','repeat','Reintentar'):rows(a)}</div></div>`;
}
function paperStyle(style){return style==='ripple'||style==='turntable'}
// Normalized edge for the cover and fine concentric contour lines.
const ripplePath=(radius,phase)=>Array.from({length:180},(_,i)=>{
 const a=i*Math.PI/90,r=radius+1.65*Math.sin(9*a+phase)+.85*Math.cos(5*a-phase);
 return [(50+r*Math.cos(a)).toFixed(2),(50+r*Math.sin(a)).toFixed(2)]
});
const rippleClip='polygon('+ripplePath(39,0).map(([x,y])=>x+'% '+y+'%').join(',')+')';
const ripples='<svg class="ripples" viewBox="0 0 100 100" fill="none" aria-hidden="true">'+
 [41,42.9,44.8,46.6].map((r,i)=>'<polygon stroke="currentColor" opacity="'+(0.66-i*.12)+'" stroke-width=".22" points="'+ripplePath(r,i*.45).join(' ')+'"/>').join('')+'</svg>';
const arm='<svg class="arm" viewBox="0 0 100 100" aria-hidden="true"><circle cx="89" cy="12" r="8" fill="#1c1d21"/><circle cx="89" cy="12" r="6" fill="#a4a6ac"/><g class="needle"><path d="M89 12v39q0 5-4 9L73 72" stroke="#15161a" fill="none" stroke-width="3.5"/><path d="M88.5 12v39q0 5-4 9L73 72" stroke="#b4b6ba" fill="none" stroke-width="1.2"/><circle cx="89" cy="12" r="4" fill="#222328"/><g transform="rotate(45 73 72)"><rect x="70" y="66" width="6" height="13" rx="1.5" fill="#202127"/><rect x="71" y="76" width="4" height="2" rx=".8" fill="#fc8167"/></g></g></svg>';
document.documentElement.style.setProperty('--ripple',rippleClip);
function sleeve(style){return style==='ripple'?ripples:style==='turntable'?arm:''}
function detail(p){
 const a=tracksOf(p),pl=p.pl!==undefined,name=pl?db.lists[p.pl]?.name:p.name;
 if(p.album||p.cover?.kind==='album')return albumView(p,a);
 if(p.cover?.kind==='artist'&&!p.station){visibleTracks=a;return artistView(p,a)}
 const duration=a.reduce((sum,t)=>sum+(+t.duration||0),0);
 return `<div class="listScene">${artwork(pl&&db.lists[p.pl].image?{cover:db.lists[p.pl].image}:p.cover?.kind==='album'?p.cover:a.find(x=>x.cover),true,'listBackdrop')}${head('',pl?I('editList','more','Editar lista'):I('saveAll','list','Crear playlist con esta lista'))}<div class="coverHero">${p.cover?.kind==='album'?artwork(p.cover,true):pl?playlistArt15(db.lists[p.pl],true):mosaic(a,true)}<h1>${esc(name)}</h1>`+`
 <p class="sub">${a.length} pistas · ${Math.round(duration/60)} min</p>
 <div class="buttons">${a.length?primary('playAll','play','Reproducir')+I('mix','shuffle','Mezclar')+I('downloadList','download','Descargar lista'):''}${!pl&&p.cover?.kind==='list'&&a.length?choice('saveAll','Crear playlist con esta lista','',false):''}${pl?I('pickTracks','plus','Añadir canciones'):''}</div></div></div>`+
 (p.key==='offline'?'<div id="transfers">'+transferPanel()+'</div>':'')+
 (p.busy?shimmer(4):p.failed?empty('link','No se pudo abrir esta colección.')+primary('retryCollection','repeat','Reintentar'):rows(a));
}
function user(){
 const top=popular(),mins=Math.floor(top.reduce((a,t)=>a+t.seconds,0)/60);
 return head('Perfil',I('rename','edit','Editar nombre'))+`<div class="profile"><button class="avatar" data-do="avatar" aria-label="Cambiar foto">${avatar()}</button>${title(trimmedName(),tr('Mi perfil','My profile'))}</div>
 <div class="rec"><span class="eyebrow">${tr('Tu actividad','Your activity')}</span><div class="stats"><span><b>${mins}</b><small>${tr('minutos','minutes')}</small></span><span><b>${top.length}</b><small>${tr('canciones','songs')}</small></span><span><b>${db.likes.length}</b><small>${tr('favoritas','favorites')}</small></span></div>${action('stats','bars','Ver estadísticas')}</div>`+
 section('Nextbox')+action('djSetup','headphones','DJ Hibi','','Radio · Enérgica',true)+action('themeHub','custom','Temas')+action('openJson','upload','Abrir playlist o tema')+section('Preferencias')+action('languages','translate','Idiomas','',db.uiLang==='en'?'English':'Español',true)+action('looks','star','Apariencia','','Colores, portada y movimiento',true)+action('eq','eq','Sonido','','Ecualizador y efectos',true)+
 action('floatControl','expand','Control flotante','',state.bubble?'Activado · Toca para desactivar':'Mostrar el gato sobre otras aplicaciones',true)+ action('playback','headphones','Reproducción','','Velocidad, calidad y temporizador',true)+action('source','search','Búsqueda','','Catálogo y música guardada',true)+
 action('data','library','Datos y almacenamiento','','Copias de seguridad y descargas',true)+action('about','moon','Acerca de Nextbox','','Versión 2.0.0',true);
}
function welcome(){
 $('footer').hidden=true;
 main.innerHTML=`<div class="splash"><div class="line brand">${logo}Nextbox</div><div class="welcomeNote">${icon('headphones',false,90)}</div><h1>¿Cómo te<br>llamamos?</h1><p>Puedes cambiar tu nombre en Perfil.</p><label class="field nameInput"><input id="nick" maxlength="28" placeholder="Tu nombre (opcional)" enterkeyhint="done"></label>${primary('begin','arrow','Entrar a Nextbox')}</div>`;
}
const nav={home:'Inicio',search:'Buscar',library:'Biblioteca',user:'Perfil'};
function paintMain(html,reset){
 // Preserve already decoded posters when a second shelf, stats or downloads arrive.
 const fragment=document.createElement('template');fragment.innerHTML=html;
 if(!reset){
  const old=new Map();
  for(const img of main.querySelectorAll('img[data-raw]')){
   if(!img.complete||!img.naturalWidth)continue;
   const k=img.dataset.raw+'|'+img.className+'|'+img.fetchPriority;
   if(!old.has(k))old.set(k,[]);old.get(k).push(img);
  }
  for(const img of fragment.content.querySelectorAll('img[data-raw]')){
   const cached=old.get(img.dataset.raw+'|'+img.className+'|'+img.fetchPriority)?.shift();
   if(cached)img.replaceWith(cached);
  }
 }
 main.replaceChildren(fragment.content);
}
function draw(reset=false){
 apply();if(!db.started)return welcome();
 $('footer').hidden=false;
 const y=reset?0:main.scrollTop;
 const scrolls=$$('.rail,.choices,.quickRail').map(el=>el.scrollLeft);
 paintMain(page()?detail(page()):({home,search:searchView,library:libraryView,user})[tab](),reset);
 main.scrollTop=y;
 if(!reset)$$('.rail,.choices,.quickRail').forEach((el,i)=>el.scrollLeft=scrolls[i]||0);
 const heroes=$('.heroes');if(heroes&&reset)nextSlide=Date.now()+6100;
 if(heroes)heroes.onscroll=()=>{
  const at=heroes.scrollLeft/Math.max(1,heroes.clientWidth);
  const next=heroes.children[Math.round(at)]?.querySelector('img[data-hd]');
  if(next?.complete&&!pendingArt.has(next.dataset.raw))resolveArt(next);
  $$('.dots span').forEach((el,i)=>el.classList.toggle('on',Math.round(at)===i));
  if(motion())$$('.hero>img').forEach((el,i)=>{el.style.transform=`translateX(${(at-i-1)*21}%) scale(${1+Math.min(.08,Math.abs(at-i-1)*.08)})`});
 };
 const bar=$('nav');
 if(!bar.childElementCount)bar.innerHTML='<span class="liquid" aria-hidden="true"></span>'+Object.entries(nav).map(([key,label])=>B('tab',icon(key,false,24),'navitem',key,label)).join('');
 flowNav(bar,Object.keys(nav).indexOf(tab));
 $$('.navitem').forEach(el=>{const on=el.dataset.a===tab;el.classList.toggle('active',on);el.setAttribute('aria-current',on?'page':'false')});
 if(reset){
  animate(main,[{transform:`translateX(${direction*15}px)`,opacity:.86},{transform:'none',opacity:1}],300);
  $$('.rail:not(.heroes) .card').slice(0,4).forEach((el,i)=>animate(el,[{opacity:0,transform:'translateY(16px)'},{opacity:1,transform:'none'}],320,35*i));
 }
 drawMini();
}
let direction=1;
let sliding,navPointer;
function flowNav(bar,i,dragX){
 const bubble=bar.querySelector('.liquid');if(!bubble)return;
 const x=bubble.offsetWidth*i,from=dragX??bubble.getBoundingClientRect().left-bar.getBoundingClientRect().left-6;
 const changed=bar.dataset.tab!==String(i);
 if(!changed&&dragX==null)return;
 const stretch=1+Math.min(.65,Math.abs(x-from)/Math.max(1,bubble.offsetWidth)*.36);
 const move=(n,s=1,h=1)=>`translate3d(${n}px,0,0) scale(${s},${h})`;
 sliding?.cancel();bubble.style.transform=move(x);
 if(bar.dataset.tab!==undefined&&motion()){
  sliding=animate(bubble,[{transform:move(from)},{transform:move(from+(x-from)*.47,stretch,.83),offset:.18},
   {transform:move(x+(x-from)*.04,.95,1.06),offset:.65},{transform:move(x)}],490);
 }
 bar.dataset.tab=i;
}
const barNode=$('nav');
barNode.addEventListener('pointerdown',e=>{
 if(!e.isPrimary||e.button!==0)return;
 navPointer={id:e.pointerId,start:e.clientX};
});
barNode.addEventListener('pointermove',e=>{
 const drag=navPointer;if(!drag||drag.id!==e.pointerId||Math.abs(e.clientX-drag.start)<6&&!drag.active)return;
 const b=barNode.querySelector('.liquid'),w=b.offsetWidth;
 if(!drag.active){barNode.setPointerCapture(e.pointerId);sliding?.cancel();drag.active=true}
 drag.x=Math.max(0,Math.min(w*3,e.clientX-barNode.getBoundingClientRect().left-6-w/2));
 b.style.transform=`translateX(${drag.x}px) scale(1.11,.94)`;
});
function dropNav(e){
 const drag=navPointer;if(!drag||drag.id!==e.pointerId)return;navPointer=null;
 if(!drag.active)return;
 const next=e.type==='pointercancel'?+barNode.dataset.tab:Math.round(drag.x/barNode.querySelector('.liquid').offsetWidth);
 flowNav(barNode,next,drag.x);
 if(Object.keys(nav)[next]!==tab)navigate(Object.keys(nav)[next]);
}
barNode.addEventListener('pointerup',dropNav);barNode.addEventListener('pointercancel',dropNav);
if('ResizeObserver' in window)new ResizeObserver(()=>{const b=barNode.querySelector('.liquid');if(b&&!navPointer){sliding?.cancel();b.style.transform='translateX('+(+barNode.dataset.tab*b.offsetWidth)+'px)'}}).observe(barNode);
function navigate(key){
 const again=tab===key;
 direction=Math.sign(Object.keys(nav).indexOf(key)-Object.keys(nav).indexOf(tab));
 if(!again){clearTimeout(searchTimer);if(busy){token++;busy=false;q='';results=[]}}
 if(key!=='search')clipTarget=''; stack=[];tab=key;take=60;hidePlayer(true);close();draw(true);
 if(key==='user')send('stats');
 if(key==='search' && again && !q)$('#query').focus();
}
function push(p){
 direction=1;p.scroll=main.scrollTop;stack.push(p);take=60;hidePlayer(true);close();draw(true);
}
function goBack(){
 if(dialog){close();return true}
 if(!player.hidden){hidePlayer();return true}
 if(stack.length){direction=-1;const p=stack.pop();draw(true);main.scrollTop=p.scroll;return true}
 if(tab!=='home'){navigate('home');return true}
 return false;
}
window.backNyx=goBack;

function start(a,index=0,video=false){
 const t=a[index];if(!t)return;
 if(t.kind!=='song')return remote(t);
 const list=songs(a),i=list.indexOf(t);
 opening=video&&videoCapable(t)?t.id:'';
 send('start',{queue:list,i,video:!!opening&&opening===t.id});close();
}
function remote(t){
 const p={name:t.title,cover:t,tracks:[],busy:true,token:++token};
 push(p);send('collection',{id:t.id,browse:t.browse,name:t.title,artist:t.kind==='artist',token:p.token});
}
let switchDir=1,folding=false,flip,flight;
const playIcon=()=>state.waiting&&state.play?loadingCat():icon(state.play?'pause':'play',true,23);
function drawMini(){
 const t=current();
 if(!t){mini.innerHTML='';hidePlayer(true);return}
 const first=!mini.childElementCount;
 const signature=JSON.stringify([air,t.id,!!state.error,!!state.play,!!state.waiting,t.cover,offlineCovers.get(t.id),t.title,t.artist]);
 if(!first&&mini.dataset.key===signature){progress();return}
 mini.dataset.key=signature;
 mini.innerHTML=`<div class="miniContent">${B('player',(air?hibiImage():artwork(t))+title(t.title,state.error?'Toca ▶ para reintentar':t.artist),'line grow')}
 ${B('toggle',playIcon(),'icon','','Reproducir o pausar')+B('next',icon('skip',true,24),'icon','','Siguiente')}</div><div id="miniBar"></div>`;
 if(first)animate(mini,[{transform:'translateY(32px) scale(.88)',opacity:0},{transform:'none',opacity:1}],390);
 progress();
}
function morph(open){
 const small=$('.miniContent img'),large=$('#cover img');
 flip?.cancel();flight?.remove();flight=null;
 if(!small||!large||state.video||!motion()){if(!open)finishFold();return}
 const from=(open?small:large).getBoundingClientRect(),to=(open?large:small).getBoundingClientRect();
 const ghost=large.cloneNode();delete ghost.dataset.hd;flight=ghost;
 Object.assign(ghost.style,{position:'fixed',zIndex:5,pointerEvents:'none',width:to.width+'px',height:to.height+'px',left:to.left+'px',top:to.top+'px',transformOrigin:'top left'});
 document.body.append(ghost);
 const ms=open?445:320;
 animate(ghost,[{transform:`translate(${from.left-to.left}px,${from.top-to.top}px) scale(${from.width/to.width},${from.height/to.height})`,borderRadius:open?'28%':'2%',opacity:open?1:.6},
  {transform:'none',opacity:open?0:1,borderRadius:open?'2%':'28%'}],ms).onfinish=()=>ghost.remove();
 const collapsed={transform:'translateY(20%) scale(.82)',opacity:0,borderRadius:'60px'};
 const expanded={transform:'none',opacity:1,borderRadius:'0px'};
 flip=animate(player,open?[collapsed,expanded]:[{...expanded,transform:player.style.transform||'none'},collapsed],ms);
 player.style.transform='';
 if(!open)flip.onfinish=finishFold;
 else animate($('.playerInfo'),[{opacity:0,transform:'translateY(30px)'},{opacity:1,transform:'none'}],380,85);
}
function syncSurface(){send('surface',{light:!player.hidden&&player.classList.contains('paper')&&!dialog,motion:motion()})}
function finishFold(){
 const wasVisible=!player.hidden;folding=false;player.style.transform='';player.hidden=true;player.innerHTML='';syncSurface();videoBox();if(wasVisible&&tab==='home'&&!page()&&db.started)draw();
}
function hidePlayer(immediate=false){
 if(player.hidden)return;
 if(stationVisible())leaveHibi();
 if(immediate===true||folding){flip?.cancel();flight?.remove();return finishFold()}
 folding=true;morph(false);
}
function videoBox(){
 syncMeter();const box=$('#cover.video');
 if(!box||dialog||player.hidden){send('texture',{w:0});return}
 const rect=box.getBoundingClientRect(),d=devicePixelRatio;
 send('texture',{halo:db.videoHalo!==false&&!!state.videoReady,show:!!state.videoReady,aspect:state.aspect||16/9,x:Math.round(rect.x*d),y:Math.round(rect.y*d),w:Math.round(rect.width*d),h:Math.round(rect.height*d)});
}
window.addEventListener('resize',videoBox);player.onscroll=videoBox;
function transport(){
 return I('shuffle','shuffle','Aleatorio','',state.shuffle,21)+B('prev',icon('rewind',true,39),'icon','','Anterior')+
 B('toggle',playIcon(),'icon playBtn','','Reproducir o pausar')+B('next',icon('skip',true,39),'icon','','Siguiente')+
 B('repeat',icon('repeat',false,21)+(state.repeat===1?'<sup>1</sup>':''),'icon'+(state.repeat?' active':''),'','Modo de repetición');
}
let previewKey='',previewData=[];
function syncPreview(){
 const t=current(),el=$('#verse');
 if(!el||!t)return;
 const content=(db.lyrics[t.id]||'').startsWith('No hay letra disponible.')?'':db.lyrics[t.id]||'';
 el.parentElement.classList.toggle('withWords',!!content.trim());
 if(content!==previewKey){previewKey=content;previewData=letterLines(content)}
 const now=state.ms/1000+(db.offset[t.id]||0);
 let idx=0;
 while(idx+1<previewData.length&&previewData[idx+1].s<=now)idx++;
 const text=previewData[idx]?.text||content.split('\n')[0]||'Letra';
 if(el.textContent!==text){el.textContent=text;animate(el,[{transform:'translateY(7px)',opacity:.15},{transform:'none',opacity:1}],240)}
}
function updateControls(){
 const cover=$('#cover');if(!cover)return;
 cover.classList.toggle('running',!!state.playing);
 replaceControls();
 $('#retry').hidden=!state.error;
}
function full(change=false){
 const t=current();if(!t)return;
 const open=player.hidden||folding;folding=false;player.hidden=false;
 if(air&&!state.video)return stationPlayer(t,open);
 const style=state.video?'video':db.style,light=paperStyle(style);
 const like=I('likeNow','heart','Favorito','',fav(t),22);
 player.classList.toggle('paper',light);
 if(change&&!open&&player.dataset.style===style&&$('#cover'))return switchPoster(t);
 posterTicket++;player.classList.toggle('hasHalo',!!state.video&&db.videoHalo!==false); const oldPoster=$('#cover img');
 player.dataset.style=style;player.classList.toggle('ready',!!state.videoReady);player.classList.toggle('cinema',!!db.cinema);player.style.setProperty('--ratio',Math.max(1.4,state.aspect||16/9));
 player.innerHTML=((!light&&(db.dynamic||state.video&&db.videoHalo!==false))?artwork(t,true,'ambient'):'')+`<div class="playerBody">
 <div class="top">${I('minimize','down','Minimizar')}${`<div class="avSwitch" style="visibility:${state.video||videoCapable(t)?'visible':'hidden'}">${B('audioOnly',tr('Canción','Song'),!state.video?'selected':'')+B('videoOnly',tr('Vídeo','Video'),state.video?'selected':'')}</div>`}${light?like:''}${B('dj',hibiImage(),'djKey','','DJ Hibi')}${state.video?I('screenOptions','tune','Ajustar vídeo'):I('nowMenu','more','Opciones')}</div>
 <div id="cover" class="${style}${state.playing?' running':''}">${artwork(t,true)+sleeve(style)}</div>
 <div class="playerInfo"><div class="line trackBar"><div class="grow"><div class="trackTitle cut">${esc(t.title)}</div>${B('artist',esc(t.artist),'artist cut')}</div>${light?'':like+I('queue','up','A continuación','',false,18)}</div>
 <div class="timeline"><canvas id="barSeek" aria-hidden="true"></canvas><input id="seek" aria-label="Posición" type="range" min="0" max="1000" step="1" value="0">
 <div class="meta"><span id="pos"></span>${volumeButton()}<button id="retry" data-do="toggle" ${state.error?'':'hidden'}>Reintentar</button><span id="duration"></span></div></div>
 <div class="transport">${transport()}</div></div>
 <div class="dock">${B('lyrics',icon('lyrics',false,21)+'<strong class="cut" id="verse"></strong>'+icon('expand',false,16),'lyricCard','','Letra')}
 ${(light?I('queue','list','A continuación'):'')+I('looks','custom','Personalizar')+I('eq','eq','Sonido')+I('playback','tune','Reproducción')}</div></div>`;
 const poster=$('#cover img');poster.dataset.trackId=t.id;
 syncSurface();
 if(!open&&!state.video&&oldPoster?.naturalWidth&&!poster.complete){
  oldPoster.className='previousArt';delete oldPoster.dataset.hd;
  $('#cover').append(oldPoster);
  const finish=()=>{const fading=animate(oldPoster,[{opacity:1},{opacity:0}],240);if(fading)fading.onfinish=()=>oldPoster.remove();else oldPoster.remove()};
  poster.addEventListener('load',finish,{once:true});setTimeout(()=>oldPoster.remove(),6000);
 }
 progress();
 if(open)morph(true);
 else if(change===true&&!state.video){
  animate($('#cover'),[{transform:`translateX(${switchDir*34}%) scale(.91)`,opacity:.75},{transform:'none',opacity:1}],420);
  animate($('.trackBar'),[{transform:`translateX(${switchDir*18}px)`,opacity:0},{transform:'none',opacity:1}],320);
  animate($('.ambient'),[{opacity:0},{opacity:1}],540);
  switchDir=1;
 }
 requestAnimationFrame(videoBox);
}
function progress(){
 const d=state.dur||current()?.duration*1000||0,ratio=d?Math.min(1,state.ms/d):0;
 if($('#miniBar'))$('#miniBar').style.width=(ratio*94)+'%';
 if($('#seek')&&!rangeHeld){
   const el=$('#seek');el.value=Math.round(ratio*1000);el.style.setProperty('--progress',ratio*100+'%');
   $('#pos').textContent=time(state.ms/1000);$('#duration').textContent=time(d/1000);
 }
 if(dialog==='lyrics')syncLyrics();if(!player.hidden)syncPreview();if(db.lineStyle==='bars')paintPulse();
}
  function parseLrc(lrc) {
    var lines = [], meta = {};
    var rawLines = String(lrc).replace(/\r\n?/g, '\n').split('\n');
    var metaRe = /^\[(ti|ar|al|by|length|offset):(.*)\]$/i;
    var timeRe = /\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?\]/g;
    var wordRe = /<(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?>/g;

    function toMs(min, sec, frac) {
      var f = frac ? parseInt(String(frac).padEnd(3, '0').slice(0, 3), 10) : 0;
      return (parseInt(min, 10) * 60 + parseInt(sec, 10)) * 1000 + f;
    }

    for (var r = 0; r < rawLines.length; r++) {
      var raw = rawLines[r];
      if (!raw.trim()) continue;

      var mm = raw.match(metaRe);
      if (mm) { meta[mm[1].toLowerCase()] = mm[2].trim(); continue; }

      var stamps = [], m;
      timeRe.lastIndex = 0;
      while ((m = timeRe.exec(raw)) !== null) {
        stamps.push(toMs(m[1], m[2], m[3]));
      }
      if (!stamps.length) continue;

      var textPart = raw.replace(timeRe,'');

      var wordTags = [], m2;
      wordRe.lastIndex = 0;
      while ((m2 = wordRe.exec(textPart)) !== null) {
        wordTags.push({
          time: toMs(m2[1], m2[2], m2[3]),
          start: m2.index,
          end: wordRe.lastIndex
        });
      }

      var words = [];
      for (var wi = 0; wi < wordTags.length; wi++) {
        var wStart = wordTags[wi].end;
        var wEnd = (wi + 1 < wordTags.length) ? wordTags[wi + 1].start : textPart.length;
        var wText = textPart.slice(wStart, wEnd).trim();
        if (wText) words.push({ text: wText, startTime: wordTags[wi].time, end:wordTags[wi+1]?.time });
      }

      var cleanText = textPart.replace(wordRe, '').replace(/\s+/g, ' ').trim();

      for (var si = 0; si < stamps.length; si++) {
        var offset = si === 0 ? 0 : (stamps[si] - stamps[0]);
        lines.push({
          startTime: stamps[si],
          endTime: null,
          text: cleanText,
          _words: words.map(function (w) {
            return { text: w.text, startTime: w.startTime + offset, endTime:w.end==null?null:w.end+offset };
          })
        });
      }
    }

    const shift=Number(meta.offset);
    if(Number.isFinite(shift)&&shift)for(const l of lines){
      l.startTime-=shift;
      for(const w of l._words){w.startTime-=shift;if(w.endTime!=null)w.endTime-=shift}
    }
    lines.sort(function (a, b) { return a.startTime - b.startTime; });

    for (var i = 0; i < lines.length; i++) {
      lines[i].endTime = (i + 1 < lines.length)
        ? lines[i + 1].startTime
        : lines[i].startTime + 5000;
    }

    if (meta.length) {
      var parts = String(meta.length).split(':');
      if (parts.length === 2) {
        var lenMs = (parseInt(parts[0], 10) * 60 + parseFloat(parts[1])) * 1000;
        var last = lines[lines.length - 1];
        if (last && lenMs > last.startTime) last.endTime = lenMs;
      }
    }

    for (var j = 0; j < lines.length; j++) {
      var line = lines[j];
      var ws = line._words;
      for (var w = 0; w < ws.length; w++) {
        if(ws[w].endTime==null)ws[w].endTime = (w + 1 < ws.length) ? ws[w + 1].startTime : line.endTime;
      }
      line.words = ws;
      delete line._words;
    }

    return { meta: meta, lines: lines };
  }

var PRESETS = [
  {n:'Neón', s:{font:6, hl:'#4dffb4', glow:'#4dffb4', glowAmt:34, shadow:6, theme:5, align:'center'}},
  {n:'Elegante', s:{font:3, hl:'#ffd84d', glow:'#ffd84d', glowAmt:14, shadow:16, theme:2, align:'left', size:30}},
  {n:'Retro', s:{font:7, hl:'#ff4fa3', glow:'#ff4fa3', glowAmt:28, shadow:10, theme:4, align:'center', size:30}},
  {n:'Minimal', s:{font:9, hl:'#ffffff', glow:'#ffffff', glowAmt:6, shadow:0, theme:5, align:'left', size:26, effect:'glow'}},
  {n:'Urbano', s:{font:5, hl:'#ffd84d', glow:'#ff7a45', glowAmt:22, shadow:18, theme:3, align:'right', size:36}}
];
const verseStyles=Object.fromEntries(PRESETS.map(p=>[p.n,p.s]));
let activeLyrics=[],wordFrame,clockStamp=0,externalClock,verseClock=-1,verseSong='';
function lyricCredit(t){
 const c=db.lyricSource[t.id];
 if(!c||c.provider!=='Unison')return '';
 const link=(path,value,label)=>B('credit',esc(label),'credit','https://unison.betterlyrics.org/'+path+'/'+encodeURIComponent(value));
 return '<div class="credits">'+link('song',c.videoId,'Lyrics from Unison')+' · '+link('curator',c.keyId,c.displayName)+'</div>'
}
function lyricContent(t,lines,text){
 return (lines.length?lines.map((l,i)=>B('line',verseMarkup(l)+subLine(t,i),'lyric',l.s)).join(''):
  '<p class="lyric plain">'+esc(text??'Buscando la letra…')+subLine(t)+'</p>')+lyricCredit(t)
}
function refreshVerse(){
 const t=current(),pane=$('#lyricPane');
 if(!t||!pane||dialog!=='lyrics')return;
 const text=db.lyrics[t.id];
 activeLyrics=letterLines(text||'');lastLine=-2;offsetScroll=0;
 pane.innerHTML=lyricContent(t,activeLyrics,text);
 words=$$('#lyricPane button.lyric');syncLyrics();shareWords()
}
function letterLines(raw){
 return parseLrc(raw).lines.filter(l=>l.text).map(l=>({...l,s:l.startTime/1000}))
}
function verseMarkup(l){
 if(!l.words.length||db.wordMode==='line'||db.letterMotion!=='sweep')return '<span>'+esc(l.text)+'</span>';
 return l.words.map(w=>`<b class="segment" data-ink="${esc(w.text)}">${esc(w.text)}</b>`).join(' ')
}
function shareWords(){
 const id=current()?.id,text=db.lyrics[id];
 if(id&&text&&!text.startsWith('No hay letra'))send('verseData',{id,text,offset:Math.round((db.offset[id]||0)*1000)})
}
function paintWords(idx,ms){
 const line=activeLyrics[idx];if(!line)return;
 const nodes=words[idx].querySelectorAll('.segment');
 nodes.forEach((node,i)=>{
  const w=line.words[i],p=Math.max(0,Math.min(1,(ms-w.startTime)/Math.max(1,w.endTime-w.startTime)));
  const right=((1-p)*100).toFixed(1)+'%';
  if(node.style.getPropertyValue('--edge')!==right)node.style.setProperty('--edge',right);
  node.classList.toggle('lifting',p>0&&p<1)
 })
}
function tickWord(){
 cancelAnimationFrame(wordFrame);
 if(!foreground||dialog!=='lyrics'||!state.playing||!motion()||externalClock!=null||!words.length)return;
 wordFrame=requestAnimationFrame(now=>{
  if(now-(tickWord.last||0)>=45){tickWord.last=now;syncLyrics()}else tickWord()
 })
}
window.LyricsView={
 setTime(ms){externalClock=Number.isFinite(ms)?ms:null;syncLyrics()},
 setWordMode(mode){if(['line','word'].includes(mode)){db.wordMode=mode;save();if(dialog==='lyrics')lyrics()}},
 load(lrc){if(current()&&typeof lrc==='string'){lyricBusy='';delete db.lyricSource[current().id];db.lyrics[current().id]=lrc;save();lyrics()}}
};









let words=[],followTimer,letterOptions=false;
function lyrics(){
 const t=current();if(!t)return;
 if(db.lyrics[t.id]?.startsWith('No hay letra disponible.'))delete db.lyrics[t.id];
 const text=db.lyrics[t.id],offset=db.offset[t.id]||0;
 if(text==null && lyricBusy!==t.id){lyricBusy=t.id;send('lyrics',{...t,duration:state.dur>0?Math.round(state.dur/1000):t.duration})}
 const lines=letterLines(text||'');activeLyrics=lines;const preset=verseStyles[db.lyricPreset]||{hl:'#ffffff',glow:'#96b4ff',glowAmt:15};
 lastLine=-2;offsetScroll=0;
 const settings=`<div class="lyricOptions" ${letterOptions?'':'hidden'}>
  <div class="line">${I('size','minus','Reducir texto','-2')}<input id="fontSize" aria-label="Tamaño de letra" type="range" min="20" max="56" step="2" value="${db.letterSize}">${I('size','plus','Ampliar texto','2')}<b id="pts">${db.letterSize}</b></div>
  <div class="choices">${[['sweep','Karaoke'],['float','Elevar'],['steady','Fijo']].map(([k,l])=>choice('letterMotion',l,k,db.letterMotion===k)).join('')+I('lyricAlign','align','Alinear texto','',db.letterAlign==='center')+I('soft','blur','Difuminar otras líneas','',db.softLines)}</div>
 <div class="choices">${choice('wordMode','Palabra','word',db.wordMode!=='line')+choice('wordMode','Línea','line',db.wordMode==='line')}</div>
 <div class="choices">${PRESETS.map(p=>choice('lyricPreset',p.n,p.n,db.lyricPreset===p.n)).join('')}</div>
  ${action('pickLrc','upload','Importar LRC')}<div class="meta">${choice('offset','− 0,1 s','-0.1',false)}${B('offset',offset.toFixed(1)+' s','choice','reset','Restablecer sincronización')}${choice('offset','+ 0,1 s','0.1',false)}</div></div>`;
 show('lyrics','Letra',`${artwork(t,true,'lyrBlur')}<div class="line songHead">${artwork(t,false,'square')+title(t.title,t.artist)}${B('letters','Aa','typeBtn'+(letterOptions?' active':''),'','Tamaño y animación')+B('translate',languageIcon,'icon'+(translated(t)?' active':''),'','Traducir letra')+I('reloadLyrics','sync','Volver a buscar')}</div>
 ${settings}<div id="lyricPane" class="${db.letterMotion}${db.softLines?' soft':''}" style="--ink:${preset.hl};--shine:${preset.glow};--spread:${preset.glowAmt/2}px;text-align:${db.letterAlign}">
 ${lyricContent(t,lines,text)}</div>
 <div class="lyricFoot">${I('prev','rewind','Anterior')+I('toggle',state.play?'pause':'play','Reproducir o pausar')+I('next','skip','Siguiente')}</div>`);
 words=$$('#lyricPane button.lyric');
 const pauseScroll=()=>{offsetScroll=Date.now()+3400;clearTimeout(followTimer);followTimer=setTimeout(()=>{lastLine=-2;if(dialog==='lyrics')syncLyrics()},3500)};
 $('#lyricPane').ontouchstart=pauseScroll;$('#lyricPane').onwheel=pauseScroll;
 setSize(db.letterSize,false);syncLyrics(); wakeLyrics(); shareWords();
}
function setSize(size,write=true){
 db.letterSize=Math.min(56,Math.max(20,Number(size)));if(write)save();
 document.documentElement.style.setProperty('--lyricSize',db.letterSize+'px');
 if($('#pts')){
  $('#pts').textContent=db.letterSize;$('#fontSize').value=db.letterSize;
  $('#fontSize').style.setProperty('--progress',(db.letterSize-20)/36*100+'%');
 }
 lastLine=-2;
}
function syncLyrics(){
 if(!foreground||!words.length||dialog!=='lyrics')return;
 tickWord();
 const id=current()?.id;
 let ms=externalClock??(state.ms+(state.playing&&motion()?Math.min(550,performance.now()-clockStamp)*(state.speed||1):0));
 if(externalClock==null&&state.playing&&verseSong===id&&verseClock>ms&&verseClock-ms<180)ms=verseClock;
 verseSong=id;verseClock=ms;
 const pos=ms/1000+(db.offset[id]||0);
 let idx=-1;
 for(let i=0;i<words.length&&+words[i].dataset.a<=pos;i++)idx=i;
 const el=words[idx];
 if(el&&db.letterMotion==='sweep'&&activeLyrics[idx]?.words.length&&db.wordMode!=='line'){paintWords(idx,pos*1000);
  const from=+el.dataset.a,to=+(words[idx+1]?.dataset.a||state.dur/1000||from+5);
  el.style.setProperty('--sung',(100*Math.min(1,Math.max(0,(pos-from)/Math.max(.2,to-from))))+'%');
 }
 if(lastLine===idx)return;
 lastLine=idx;
 words.forEach((line,i)=>{
  line.classList.toggle('active',idx===i);line.classList.toggle('distant',Math.abs(idx-i)>1);
 });
 if(!el)return;
 if(db.letterMotion==='float')animate(el,[{transform:'translateY(12px) scale(.94)',opacity:.38},{transform:'none',opacity:1}],450);
 if(Date.now()>offsetScroll){
  const pane=$('#lyricPane');
  pane.scrollTo({top:pane.scrollTop+el.getBoundingClientRect().top-pane.getBoundingClientRect().top-pane.clientHeight*.36,
   behavior:motion()&&db.letterMotion!=='steady'?'smooth':'instant'});
 }
}
let dismiss;
function show(key,name,html){
 if(dialog==='importList'&&key!=='importList')cancelImport();
 if(dialog==='dj'&&key!=='dj'||stationVisible()&&$('.hibiMic.recording'))leaveHibi();
 dismiss?.cancel();dismiss=null;
 shade.style.pointerEvents='';sheet.style.transform='';
 if(dialog&&dialog!==key)animate(sheet,[{transform:'translateY(18px)',opacity:.7},{transform:'none',opacity:1}],240);
 const y=dialog===key?sheet.scrollTop:0;
 if(drag&&key!=='queue')endDrag(false);
 dialog=key;sheet.dataset.view=key;shade.hidden=false; sheet.classList.remove('quiet');clearTimeout(quietTimer);
 sheet.innerHTML=`<header><h2 class="grow cut">${esc(name)}</h2>${I('close','close','Cerrar')}</header>`+html;
 sheet.scrollTop=y;videoBox();
}
function close(){
 if(!dialog)return;
 if(dialog==='importList')cancelImport();
 if(dialog==='dj')leaveHibi();
 if(dialog==='lyrics'){clearTimeout(followTimer);words=[]}
 if(dialog==='matching')csvProgress--;
 if(drag)endDrag(false);
 dialog='';videoBox();
 const done=()=>{shade.hidden=true;sheet.innerHTML='';sheet.style.transform='';shade.style.pointerEvents='';dismiss=null};
 if(!motion()){done();return}
 shade.style.pointerEvents='none';
 animate(sheet,[{transform:sheet.style.transform||'none'},{transform:'translateY(32%)'}],200);
 dismiss=animate(shade,[{opacity:1},{opacity:0}],190);
 if(dismiss)dismiss.onfinish=done;else done();
}
let playlistRow=null;
function menu(t,index=-1){
 if(!t)return;modalSong=t;
 const owner=db.lists[page()?.pl];
 playlistRow=owner&&owner.tracks[index]===t?{owner,index}:null;
 const online=t.id.startsWith('https://'),saved=library.some(s=>s.id===t.id);
 show('menu',t.title,`<div class="line">${artwork(t,false,'square')+title(t.artist,t.album||'')}</div>`+
 action('like','heart',fav(t)?'Quitar de favoritos':'Añadir a favoritos')+action('toList','list','Añadir a una playlist')+
 action('enqueue','next','Reproducir después','next')+action('enqueue','queue','Añadir al final')+
 action('viewArtist','user','Ver artista')+action('radio','disc','Radio de la canción')+
 (online&&!saved?action('download','download','Descargar para escuchar sin conexión'):'')+
 (online&&t.id===current()?.id&&t.source==='YouTube'?action('video','video',state.video?'Volver al audio':'Ver vídeo'):'')+
 (t.id===current()?.id?action('localVideo','video','Elegir vídeo del teléfono'):'')+ action('findVideo','search','Buscar videoclip')+action('platforms','link','Otras plataformas')+action('share','share','Compartir')+
 (playlistRow?action('detach','close','Quitar de esta playlist'):'')+
 (saved?action('forget','trash',online?'Borrar descarga':'Quitar de la biblioteca'):''));
}
function toggleLike(t){
 if(!t)return;
 if(fav(t)){db.likes=db.likes.filter(s=>s.id!==t.id);$('#loveCat').hidden=true}else {db.likes.unshift(t);celebrate()}
 save();syncVoiceIndex();
 if(page()?.key==='likes'||(tab==='home'&&!page()&&player.hidden))draw();
 if(!player.hidden&&current()?.id===t.id){
  const btn=$('#player [data-do=likeNow]');
  btn.classList.toggle('active',fav(t));btn.innerHTML=icon('heart',fav(t),22);
  animate(btn,[{transform:'scale(.68)'},{transform:'scale(1.22)'},{transform:'none'}],390);
 }
}
let drag=null;
function queueView(){
 if(drag)return;
 const opening=dialog!=='queue';
 const tracks=queue.map((t,i)=>row(t,i,'queue')).join('');
 show('queue','A continuación',`<div class="buttons queueActions">${primary('saveQueue','list','Crear playlist')+choice('trim','Vaciar cola','',false)}</div>
 <div class="queueRows">${tracks}</div>`);
 const live=$(".queueRows .current");if(live){live.setAttribute("aria-current","true");if(opening&&live.offsetTop>sheet.clientHeight-90)sheet.scrollTop=Math.max(0,live.offsetTop-88)}
}
function endDrag(commit){
 if(!drag)return;
 const {source,target,rows,frame}=drag;
 cancelAnimationFrame(frame);drag=null;
 rows.forEach(el=>{el.classList.remove('lift');el.style.transform=''});
 sheet.classList.remove('reordering');
 if(commit&&target!==source)send('move',{i:source,to:target});
}
function dragFrame(){
 if(!drag)return;
 const p=drag,box=sheet.getBoundingClientRect();
 if(p.y<box.top+64)sheet.scrollTop-=9;
 if(p.y>box.bottom-58)sheet.scrollTop+=9;
 const dy=p.y-p.y0+sheet.scrollTop-p.start;
 p.target=Math.max(0,Math.min(p.rows.length-1,Math.round(p.source+dy/p.height)));
 p.rows.forEach((el,i)=>{
  const n=i===p.source?dy:i>p.source&&i<=p.target?-p.height:i<p.source&&i>=p.target?p.height:0;
  el.style.transform=`translate3d(0,${n}px,0)${i===p.source?' scale(1.015)':''}`;
 });
 p.frame=requestAnimationFrame(dragFrame);
}
sheet.addEventListener('pointerdown',e=>{
 const handle=e.target.closest('.grip');
 if(!handle||!e.isPrimary||e.button!==0||drag)return;
 const source=+handle.dataset.a,rows=$$('.queueRows .row');
 drag={source,target:source,rows,y:e.clientY,y0:e.clientY,start:sheet.scrollTop,height:rows[source].offsetHeight,id:e.pointerId};
 sheet.classList.add('reordering');rows[source].classList.add('lift');
 handle.setPointerCapture(e.pointerId);e.preventDefault();dragFrame();
});
sheet.addEventListener('pointermove',e=>{if(drag?.id===e.pointerId)drag.y=e.clientY});
sheet.addEventListener('pointerup',e=>{if(drag?.id===e.pointerId){drag.y=e.clientY;cancelAnimationFrame(drag.frame);dragFrame();endDrag(true)}});
sheet.addEventListener('pointercancel',()=>endDrag(false));
sheet.addEventListener('lostpointercapture',()=>endDrag(false));
sheet.addEventListener('keydown',e=>{
 if(!e.target.matches('.grip')||!['ArrowUp','ArrowDown'].includes(e.key))return;
 e.preventDefault();const i=+e.target.dataset.a,to=i+(e.key==='ArrowUp'?-1:1);
 if(to>=0&&to<queue.length)send('move',{i,to});
});
function avatarView(){
 show('avatar','Foto de perfil',action('choosePicture','user','Elegir foto de la galería','avatar')+'<div class="photos">'+[0,1,2].map(i=>B('photo',`<span class="monogram tint${i}">${esc(trimmedName().charAt(0).toUpperCase())}</span>`,'avatar'+(db.avatar===i?' chosen':''),i,'Color '+(i+1))).join('')+'</div>');
}
const skins={ripple:'Ondas',turntable:'Vinilo',immersive:'Inmersivo',classic:'Esencial',vinyl:'Tocadiscos',poster:'Instantánea',disc:'Disco',compact:'Nocturno'};
const designChoices={backdrop:{art:'Portada',tint:'Color',black:'Negro'},shape:{plain:'Libres',circle:'Círculo',pill:'Cápsula',glass:'Cristal',squircle:'Cuadrado',halo:'Aro'},lineStyle:{solid:'Sólida',thin:'Fina',bars:'Barras',wave:'Onda',light:'Luz',steps:'Tramos'},homeStyle:{flow:'Portada',quick:'Compacto'}};
const designTitles={backdrop:'Fondo',shape:'Botones',lineStyle:'Progreso',homeStyle:'Inicio'};
function styleScene(t,k,name){
 const content=`<span class="scene ${k}">
   ${artwork(t,false,'wash')}<span class="sceneTop">${icon('down',false,13)}${icon('more',false,14)}</span>
   <span class="sceneArt">${artwork(t)+sleeve(k)}</span>
   <span class="sceneNames"><b class="cut">${esc(t?.title||'Título')}</b><small class="cut">${esc(t?.artist||'Artista')}</small></span>
   <span class="sceneLine"></span>
   <span class="sceneControls">${icon('rewind',true,17)}<i>${icon('play',true,21)}</i>${icon('skip',true,17)}</span>
  </span><span class="skinLabel">${name}${k===db.style?icon('check',false,16):''}</span>`;
 return B('style',content,'skin'+(db.style===k?' selected':''),k,name);
}
function looks(){
 const t=current()||db.history[0]||feedTracks()[0]||library[0];
 const chips=(cmd,values,chosen)=>'<div class="choices">'+(Array.isArray(values)?values:Object.entries(values)).map(([k,v])=>choice(cmd,v,k,String(chosen)===k)).join('')+'</div>';
 const setting=(key,label)=>B('pref',esc(label)+`<span class="switch ${db[key]?'on':''}"></span>`,'setting',key);
 const modes=Object.entries(designChoices).map(([key,values])=>section(designTitles[key])+`<div class="modeGrid">${Object.entries(values).map(([k,v])=>B('design',`<span class="glyph ${key} ${k}">${key==='backdrop'&&k==='art'?artwork(t):key==='shape'?icon('play',true,16):key==='homeStyle'?icon(k==='flow'?'flow':'grid',false,23):''}</span><small>${v}</small>`,'mode'+(db[key]===k?' selected':''),key+'/'+k)).join('')}</div>`).join('');
 show('looks','Personalizar',`<div class="studio">${Object.entries(skins).map(([key,name])=>styleScene(t,key,name)).join('')}</div>
 <div class="studioDots">${Object.keys(skins).map(k=>`<i class="${db.style===k?'on':''}"></i>`).join('')}</div>
 <div class="editBody">${modes}
 ${section('Color de acento')}${chips('colorMode',{manual:'Personal',auto:'Portada',neutral:'Neutro'},db.colorMode)}${colorEditor()}<div class="buttons swatches">${['#c8adff','#ff91ad','#85bfff','#87edc2','#ffc35e','#ffffff'].map(c=>B('theme',db.theme===c?icon('check',false,20):'','dotColor',c,c).replace('class="dotColor"',`class="dotColor" style="background:${c}"`)).join('')}</div>
 <div class="radiusBox"><div class="line"><strong class="grow">Esquinas</strong><b id="radiusNumber">${db.radius} px</b></div>
 <input type="range" min="0" max="44" aria-label="Radio de la portada" id="radius" value="${db.radius}" style="--progress:${100*db.radius/44}%">${artwork(t)}</div>
 ${section('Tipografía')+chips('face',{sans:'Natural',round:'Redonda',serif:'Editorial'},db.face)}
 ${section('Movimiento')+chips('tempo',[['0.7','Ágil'],['1','Fluido'],['1.4','Suave'],['0','Sin animación']],db.motion?db.tempo:0)}
 ${setting('blur','Desenfoque')+setting('dock','Navegación flotante')}</div>`);
 const rail=$('.studio'),active=rail.querySelector('.selected');
 rail.scrollLeft=active.offsetLeft-(rail.clientWidth-active.offsetWidth)/2;
 rail.onscroll=()=>{
  const box=rail.getBoundingClientRect(),focus=box.x+box.width/2;
  const cards=$$('.skin');
  const picked=cards.findIndex(el=>{const b=el.getBoundingClientRect();return b.left<=focus&&b.right>=focus});
  if(picked>=0)$$('.studioDots i').forEach((el,i)=>el.classList.toggle('on',i===picked));
 };
}
const presets={Plano:[0,0,0,0,0],Graves:[6,4,0,1,2],Voces:[-2,1,4,3,0],Rock:[5,2,-1,3,5],Suave:[2,1,0,-1,-3]};
function sound(){
 const fx=db.fx;
 const slider=(s,key,v,min,max,unit)=>`<label><div class="meta"><b>${s}</b><span id="v${key}">${v}${unit}</span></div><input type="range" data-eq="${key}" aria-label="${s}" min="${min}" max="${max}" value="${v}" style="--progress:${100*(v-min)/(max-min)}%"></label>`;
 show('eq','Sonido',action('volumePanel','headphones','Volumen de Nextbox','',volumeLabel())+action('fxOn','eq',fx.on?'Efectos activados':'Efectos desactivados')+pulseGraph()+
 `<div class="choices">${Object.keys(presets).map(s=>choice('preset',s,s,false)).join('')}</div>`+
 fx.bands.map((v,i)=>slider(['60 Hz','230 Hz','910 Hz','3,6 kHz','14 kHz'][i],i,v,-12,12,' dB')).join('')+
 slider('Refuerzo de graves','bass',fx.bass,0,1000,'')+slider('Espacio estéreo','space',fx.space,0,1000,'')+
 '<p class="sub">Bandas aproximadas. Los efectos dependen del dispositivo y de la salida de audio.</p>'+action('output','headphones','Salida de audio'));
}
function playback(){
 show('playback','Reproducción',section('Velocidad')+`<div class="buttons">${[.75,1,1.25,1.5,2].map(v=>choice('speed',v+'×',v,state.speed===v)).join('')}</div>`+
 action('cachePanel','library','Caché de reproducción','',cacheSummary())+section('Calidad de audio')+'<div class="choices">'+choice('quality','Automática','auto',!state.low&&state.automatic!==false)+choice('quality','Máxima','high',!state.low&&state.automatic===false)+choice('quality','Ahorro','low',!!state.low)+'</div><p class="sub">Se aplica al abrir una pista. Automática reduce la calidad si la conexión es lenta o se atasca.</p>'+action('mobileWarm','headphones','Precarga con datos móviles','',state.low?'Suspendida en modo ahorro':state.mobileWarm?'Activada · hasta 192 KB por pista · 3 próximas':'Desactivada')+action('silence','eq','Omitir silencios','',state.skipSilence?'Activado':'Desactivado')+
 section('Resolución de vídeo')+`<div class="choices">${[360,720,1080].map(h=>choice('height',h+'p',h,(state.height||720)===h)).join('')}</div><p class="sub">Se usa la resolución disponible más cercana. El ahorro de datos da prioridad a 360p.</p>`+action('sleep','moon','Temporizador')+action('output','tune','Ajustes de sonido de Android'));
}
function timer(){
 const remaining=state.sleep===-1?'Al terminar la canción':state.sleep>Date.now()?Math.ceil((state.sleep-Date.now())/60000)+' min restantes':'Desactivado';
 show('sleep','Temporizador','<div class="sleepCat">'+mascot('sleep')+'<strong>'+remaining+'</strong></div>'+[15,30,45,60,-1,0].map(v=>action('setSleep',v?'clock':'close',v===-1?'Al terminar la canción':v===0?'Desactivar':v+' minutos',v)).join(''));
}
function statistics(period=''){
 let top=popular(period),total=top.reduce((n,t)=>n+t.seconds,0),artists={};
 for(let t of top)artists[t.artist]=(Number(artists[t.artist])||0)+t.seconds;
 let best=Object.keys(artists).sort((a,b)=>artists[b]-artists[a])[0];
 show('stats','Tu actividad',`<div class="choices">${choice('period','Todo','',!period)+[...new Set(Object.keys(stats).map(k=>k.slice(0,4)))].map(k=>choice('period',k,k,k===period)).join('')+Object.keys(stats).sort().reverse().map(k=>choice('period',k,k,k===period)).join('')}</div>
 <div class="rec"><span class="eyebrow">Tiempo de escucha</span><h1>${Math.floor(total/60)} min</h1><p>${best?'Artista principal · '+esc(best):'Reproduce una canción para empezar.'}</p></div>`+
 top.slice(0,30).map(t=>`<div class="row">${artwork(t)+title(t.title,t.artist)}<small>${time(t.seconds)}</small></div>`).join(''));
}
function source(){show('source','Fuente de búsqueda',Object.entries(providers).map(([key,v])=>action('provider',db.src===key?'check':'music',v,key)).join('')+'<p class="sub">Los servicios en línea pueden variar según tu región y la disponibilidad de cada pista.</p>')}
let batch=[];
function askName(cmd,heading,value=''){
 show(cmd,heading,`<label class="field nameInput"><input id="name" maxlength="60" placeholder="Nombre" value="${esc(value)}"></label>`+primary('confirmName','check','Guardar'));$('#name').focus();
}
function addTo(i,tracks){
 const p=db.lists[i];p.tracks=uniq([...p.tracks,...tracks]);save();close();draw();toast('Guardado en '+p.name);
}
function pickList(tracks){
 batch=songs(tracks);if(!batch.length)return toast('No hay canciones para guardar');
 show('toList','Guardar en una playlist',action('fromBatch','plus','Crear playlist')+db.lists.map((p,i)=>B('attach',playlistArt15(p)+title(p.name,p.tracks.length+' canciones'),'action',i)).join(''));
}
const transfers=new Map();
function transferPanel(){
 const active=[...transfers.values()].filter(t=>t.status!=='failed');
 const failed=[...transfers.values()].filter(t=>t.status==='failed');
 const t=active.find(t=>t.status!=='queued')||active[0];
 const pct=t?.total>0?Math.min(100,Math.floor(t.bytes/t.total*100)):0;
 const progress=t?.status==='retry'?'Reintentando…':t?.total>0?pct+' %':t?.bytes?(t.bytes/1048576).toFixed(1)+' MB':'Preparando…';
 return (t?`<div class="transferCard"><div class="line">${icon('download',false,20)}<b class="cut grow">${esc(t.song.title)}</b><small>${progress}</small></div>
 <progress max="100" ${t.total>0?'value="'+pct+'"':''}></progress>
 <small>${active.length===1?'Guardando sin conexión':active.length+' descargas pendientes'}</small></div>`:'')+
 failed.map(f=>action('retryDownload','sync',f.song.title,f.song.id,'Descarga incompleta · Toca para reintentar')).join('');
}
function showTransfer(v){
 const {song,status}=v;
 if(status==='done'){transfers.delete(song.id);toast('Descarga lista · '+song.title)}
 else{
  transfers.set(song.id,v);
  if(status==='failed')toast('No se pudo guardar. Reintenta en Biblioteca.');
 }
 const box=$('#transfers');if(box)box.innerHTML=transferPanel();
}
function download(tracks){
 batch=tracks.filter(t=>t.id.startsWith('https://')&&!library.some(s=>s.id===t.id));
 if(!batch.length)return toast('No hay canciones nuevas para descargar');
 show('rights','Guardar sin conexión',`<p class="sub">Guarda solo música que tengas autorización para descargar. Se guardarán hasta ${batch.length} pistas en el almacenamiento privado de Nextbox. Mantén la app abierta hasta que terminen.</p><br>`+primary('confirmDownload','download','Descargar'));
}
function dataView(){
 let size=library.reduce((s,t)=>s+(t.bytes||0),0);
 show('data','Biblioteca y datos',action('cachePanel','music','Caché de reproducción','',cacheSummary())+action('list','download','Descargas','offline',(size/1048576).toFixed(1)+' MB')+action('export','upload','Exportar copia JSON')+action('restore','download','Importar copia JSON')+action('clearHistory','trash','Borrar historial reciente')+'<p class="sub">La copia incluye listas, favoritos, letras y preferencias. Los audios y permisos de archivos se gestionan en el dispositivo.</p>');
}
function restore(doc){
 try{
  const r=JSON.parse(doc.text);
  if(r.format!=='nyxbox-1'||!Array.isArray(r.data.lists)||!Array.isArray(r.data.likes))throw Error();
  const valid=t=>typeof t?.id==='string'&&typeof t.title==='string'&&t.kind==='song'&&/^(https:\/\/|content:\/\/)/.test(t.id);
  const playlists=r.data.lists.filter(p=>typeof p.name==='string'&&Array.isArray(p.tracks)).map(p=>({name:p.name.slice(0,60),tracks:p.tracks.filter(valid)}));
  db.lists.push(...playlists);db.likes=uniq([...db.likes,...r.data.likes.filter(valid)]);
  for(const [id,l] of Object.entries(r.data.lyrics||{}))if(typeof l==='string'&&id.includes(':')){db.lyrics[id]=l;db.lyricSource[id]=r.data.lyricSource?.[id]||{};db.offset[id]=Number(r.data.offset?.[id])||0;}
  if(/^#[a-f0-9]{6}$/i.test(r.data.theme))db.theme=r.data.theme;if(['manual','auto','neutral'].includes(r.data.colorMode))db.colorMode=r.data.colorMode;
  if(['sans','round','serif'].includes(r.data.face))db.face=r.data.face;
  if([0,1,2].includes(r.data.avatar))db.avatar=r.data.avatar;
  if([.7,1,1.4].includes(r.data.tempo))db.tempo=r.data.tempo;
  if(typeof r.data.dock==='boolean')db.dock=r.data.dock;
  if(Number.isInteger(r.data.radius)&&r.data.radius>=0&&r.data.radius<=44)db.radius=r.data.radius;
  for(const [k,values] of Object.entries(designChoices))if(Object.prototype.hasOwnProperty.call(values,r.data[k]))db[k]=r.data[k];
  for(const key of ['uiLang','djLang'])if(['es','en'].includes(r.data[key]))db[key]=r.data[key];
  if(['left','center'].includes(r.data.letterAlign))db.letterAlign=r.data.letterAlign;
  if(['float','sweep','steady'].includes(r.data.letterMotion))db.letterMotion=r.data.letterMotion;
  if(typeof r.data.hibiBreaks==='boolean')db.hibiBreaks=r.data.hibiBreaks;
  if(typeof r.data.softLines==='boolean')db.softLines=r.data.softLines;
  if(Number.isInteger(r.data.letterSize)&&r.data.letterSize>=20&&r.data.letterSize<=56)db.letterSize=r.data.letterSize;
  if(Object.prototype.hasOwnProperty.call(skins,r.data.style))db.style=r.data.style;
  for(let k of ['dynamic','motion','blur'])if(typeof r.data[k]==='boolean')db[k]=r.data[k];
  if(Object.prototype.hasOwnProperty.call(providers,r.data.src))db.src=r.data.src;
  save();syncVoiceIndex();close();navigate('library');toast('Copia combinada con tu biblioteca');
 }catch{toast('Selecciona una copia JSON de Nextbox')}
}


function parseTable(text){
 const sep=(text.split(/\r?\n/,1)[0].match(/[;,\t]/)||[','])[0];
 let out=[],row=[],s='',quote=false;
 for(let i=0;i<=text.length;i++){
  const c=text[i]??'\n';
  if(c==='"'){
   if(quote&&text[i+1]==='"'){s+='"';i++}else quote=!quote;
  }else if(!quote&&(c===sep||c==='\n')){
   row.push(s.trim());s='';
   if(c==='\n'){if(row.some(Boolean))out.push(row);row=[]}
  }else if(c!=='\r')s+=c;
 }
 return out;
}
const clean=s=>(s||'').toLowerCase().normalize('NFD').replace(/\p{M}/gu,'').replace(/[^\p{L}\p{N}]+/gu,' ').trim();
let csvFound=[],csvMissing=[],csvName='';
function readCsv(text){
 const data=parseTable(text),headers=(data.shift()||[]).map(clean);
 const column=names=>headers.findIndex(h=>names.includes(h));
 let ti=column(['titulo','cancion','name','track name','track title','song name','title','track','nombre de la cancion']);
 let ai=column(['artist','artista','artist name s','artist name','artist names','artists','artist s','nombre del artista']);
 let pi=column(['playlist name','playlist','lista']);
 if(ti<0||!data.length){toast('El archivo necesita una columna Title, Track Name o Título.');return}
 csvName=data[0][pi]||'Mi importación';csvFound=[];csvMissing=[];
 const items=all();
 for(const r of data){
  const song=r[ti],artist=r[ai]||'';if(!song)continue;
  const match=items.find(t=>clean(t.title)===clean(song)&&(!clean(artist)||clean(artist).includes(clean(t.artist))||clean(t.artist).includes(clean(artist))));
  if(match)csvFound.push(match);else csvMissing.push((song+' '+artist).trim());
 }
 csvReport();
}
function csvReport(){
 show('csv','Importar CSV',`<p class="sub">${csvFound.length} canciones encontradas · ${csvMissing.length} por identificar. Revisa los títulos antes de guardar.</p><br>`+
 (csvFound.length?primary('csvSave','check','Guardar coincidencias'):'')+
 (csvMissing.length?action('csvMatch','search','Buscar coincidencias en línea','','Se consultarán los títulos y artistas pendientes'):'')+
 csvFound.slice(0,50).map((t,i)=>action('csvDrop','close',t.title,i,t.artist)).join('')+
 (csvMissing.length?section('Sin coincidencia')+csvMissing.slice(0,30).map(s=>'<p class="sub">'+esc(s)+'</p>').join(''):''));
}
let csvProgress=0, csvTodo=[];
function csvStep(){
 if(dialog!=='matching')return;
 if(!csvTodo.length)return csvReport();
 show('matching','Identificando canciones',`<p class="sub">${esc(csvTodo[0])}</p><br><p>${csvTodo.length} por consultar en este lote</p><br>`+primary('cancelCsv','close','Detener y revisar'));
 send('search',{src:db.src==='local'?'yt':db.src,q:csvTodo[0],kind:'song',token:--csvProgress});
}

function polish(items){
 if(!Array.isArray(items))return;
 for(const t of items){
  if(!t||t.kind!=='song'||!t.id?.startsWith('https:')||!t.title)continue;
  const raw=t.originalTitle||t.title;
  let s=raw.replace(/[\p{Extended_Pictographic}\p{Emoji_Modifier}\p{Regional_Indicator}\uFE0F\u200D]/gu,' ')
   .replace(/(^|\s)#[\p{L}\d_]+/gu,' ').replace(/\s+/g,' ').trim();
  const by=(t.artist||'').trim().replace(/\s+- Topic$/i,'').toLowerCase();
  const parts=s.split(/\s+[-–—|:]\s+/);
  if(by&&parts.length>1&&parts[0].toLowerCase()===by)parts.shift();
  if(by&&parts.length>1&&parts.at(-1).toLowerCase()===by)parts.pop();
  s=parts.join(' – ').replace(/[\[(【]\s*(?:(?:official|oficial|music|musical|lyrics?|letras?|audio|v[ií]deo|visualizer|hd|4k|720p|1080p|con letra|en español)\s*)+[\])】]/gi,' ')
   .replace(/\s+(?:[-–—|]\s*)?(?:(?:official|oficial|music video|lyrics?|letras?|audio|v[ií]deo|visualizer|hd|4k|720p|1080p)\s*)+$/i,'')
   .replace(/[|–— -]+$/,'').replace(/\s+/g,' ').trim();
  if(s&&s!==raw){t.originalTitle=raw;t.title=s}
 }
}
let clipTarget='',quietTimer,translatedText=null,requestedText=null;
const videoSearch=()=>['video','clips'].includes(kind);
const languageIcon='<svg width="23" height="23" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 5h12M8 2v3M12 5C11 11 7 14 3 16M5 8c1 3 3 5 6 6m1 7 5-12 5 12m-8-4h6"/></svg>';
function wakeLyrics(){
 clearTimeout(quietTimer);sheet.classList.remove('quiet');
 if(dialog==='lyrics'&&!letterOptions)quietTimer=setTimeout(()=>{if(dialog==='lyrics'&&!letterOptions)sheet.classList.add('quiet')},3100)
}
let justRevealed=false;
sheet.addEventListener('pointerdown',()=>{
 justRevealed=sheet.classList.contains('quiet');
 if(dialog==='lyrics')wakeLyrics()
},{passive:true});
sheet.addEventListener('click',e=>{if(justRevealed&&dialog==='lyrics'&&e.detail){e.stopPropagation();justRevealed=false}},true);
function lyricPayload(t){
 const raw=db.lyrics[t.id]||'',lines=letterLines(raw);
 return lines.length?lines.map(l=>l.text).join('\n'):raw
}
function translated(t){return translatedText?.id===t.id&&translatedText.raw===db.lyrics[t.id]}
function subLine(t,i){
 if(!translated(t))return '';
 const value=i==null?translatedText.text:translatedText.lines[i];
 return value?'<small class="subLine">'+esc(value)+'</small>':''
}
function translationDialog(failed=false){
 const t=current();if(!t)return;
 if(!db.lyrics[t.id]||db.lyrics[t.id].startsWith('No hay letra'))return toast('Primero necesitas una letra');
 show('language','Traducir al español',
 (translated(t)?action('original','lyrics','Solo original'):'')+
 (failed?'<p class="sub">El traductor del teléfono no pudo traducir estas líneas. Puedes abrir otra aplicación.</p>':
 '<p class="sub">Selecciona el idioma original. La traducción en pantalla requiere un servicio compatible en el teléfono.</p>'+
 '<div class="choices">'+Object.entries({en:'Inglés',ja:'Japonés',ko:'Coreano',pt:'Portugués',fr:'Francés',it:'Italiano',de:'Alemán',zh:'Chino'}).map(([k,v])=>choice('language',v,k,false)).join('')+'</div>')+
 action('outside','link','Abrir en otra aplicación')+action('lyrics','lyrics','Volver a la letra'))
}
function translationResult(v){
 const t=current();
 if(!t||v.id!==t.id||requestedText?.raw!==db.lyrics[t.id])return;
 const lines=v.text?.split(/\r?\n/)||[];
 if(!v.text?.trim()||letterLines(requestedText.raw).length&&lines.length!==letterLines(requestedText.raw).length){
  if(dialog==='lyrics'||dialog==='language')translationDialog(true);return
 }
 translatedText={...v,lines,raw:requestedText.raw};
 if(dialog==='lyrics'||dialog==='language')lyrics()
}
const accent=()=>db.colorMode==='neutral'?'#ebebef':db.colorMode==='auto'&&/^#[\da-f]{6}$/i.test(state.tint)?state.tint:db.theme;
function colorEditor(){
 return db.colorMode==='manual'?`<div class="colorEdit"><i></i><input aria-label="Tono" type="range" id="hue" min="0" max="359" value="${db.hue??263}"><input autocomplete="off" aria-label="Color hexadecimal" id="hex" maxlength="7" value="${esc(db.theme)}"></div>`:''
}
document.addEventListener('input',({target:el})=>{
 if(el.id!=='hue'&&el.id!=='hex')return;
 if(el.id==='hue'){
  db.hue=+el.value;
  $('#hex').value='#'+[0,8,4].map(n=>{const k=(n+db.hue/30)%12;return Math.round(255*(.7-.3*Math.max(-1,Math.min(k-3,9-k,1)))).toString(16).padStart(2,'0')}).join('')
 }
 const val=$('#hex').value.replace(/^#/,'');
 if(/^[\da-f]{6}$/i.test(val)){db.theme='#'+val;apply();save()}
});
const pulseActions={
 localVideo(){close();full();send('pick',{type:6,id:current().id})},
 externalClip(v){send('open',{url:(v==='v'?'https://vimeo.com/search?q=':'https://www.dailymotion.com/search/')+encodeURIComponent(q)})},
 screenOptions(){
  show('screen','Videoclip','<div class="choices">'+choice('crop','Completo','fit',!db.cinema)+choice('crop','Inmersivo','fill',!!db.cinema)+'</div>'+
   action('videoHalo','blur',db.videoHalo!==false?'Desactivar fondo difuminado':'Activar fondo difuminado')+   section('Sincronización')+`<div class="meta">${choice('shift','− 0,5 s','-500',false)}<b id="videoShift">${((state.videoOffset||0)/1000).toFixed(1)} s</b>${choice('shift','+ 0,5 s','500',false)}</div>`+
   action('otherVideo','search','Elegir otro videoclip')+action('localVideo','video','Elegir vídeo del teléfono')+action('nowMenu','more','Opciones de la canción'))
 },
 crop(v){db.cinema=v==='fill';save();full();close()},
 shift(i){send('offsetVideo',{i:+i})},
 otherVideo(){modalSong=current();commands.findVideo()},
 colorMode(v){db.colorMode=v;apply();save();looks()},
 translate(){translationDialog()},
 original(){translatedText=null;lyrics()},
 outside(){send('translator',{text:lyricPayload(current()).slice(0,18000)})},
 language(from){
  const t=current();requestedText={id:t.id,raw:db.lyrics[t.id]};
  send('translate',{id:t.id,text:lyricPayload(t),from});lyrics();toast('Traduciendo…')
 }
};

let bins=[],listening=false;
function syncMeter(){
 const on=(dialog==='eq'||!player.hidden&&db.lineStyle==='bars'&&!dialog)&&motion();
 if(listening!==on){listening=on;send('meter',{on})}
 if(on||dialog==='eq')requestAnimationFrame(paintPulse)
}
function pulseGraph(){
 return '<div class="graph"><canvas id="curve" aria-label="Ecualizador de cinco bandas. Arrastra los puntos o usa los controles inferiores"></canvas><div><span>60</span><span>230</span><span>910</span><span>3,6k</span><span>14k</span></div></div>'
}
function drawOn(el,fn){
 if(!el||!el.clientWidth)return;
 const w=el.clientWidth,h=el.clientHeight,d=Math.min(2,devicePixelRatio);
 if(el.width!==Math.round(w*d)||el.height!==Math.round(h*d)){el.width=Math.round(w*d);el.height=Math.round(h*d)}
 const c=el.getContext('2d');c.setTransform(d,0,0,d,0,0);c.clearRect(0,0,w,h);fn(c,w,h)
}
function paintPulse(){
 const hue=accent();
 if(dialog==='eq')drawOn($('#curve'),(c,w,h)=>{
  const step=(w-40)/4;
  c.lineWidth=1;c.strokeStyle='#ffffff17';c.beginPath();
  for(let i=0;i<=4;i++){
   let x=20+i*step,y=16+(h-32)*i/4;c.moveTo(x,0);c.lineTo(x,h);c.moveTo(0,y);c.lineTo(w,y)
  }c.stroke();
  const grad=c.createLinearGradient(0,h,0,0);grad.addColorStop(0,hue+'0a');grad.addColorStop(.65,hue+'94');grad.addColorStop(1,'#ffffffbf');c.fillStyle=grad;
  bins.forEach((n,i)=>{const b=w/bins.length,amp=n*.009*h;c.fillRect(i*b+1,h-amp,b-2,amp)});
  const pts=db.fx.bands.map((v,i)=>[20+i*step,h/2-v*(h-32)/24]);
  c.beginPath();c.moveTo(0,pts[0][1]);c.lineTo(...pts[0]);
  for(let i=1;i<5;i++){let [x,y]=pts[i];c.bezierCurveTo(x-step/2,pts[i-1][1],x-step/2,y,x,y)}
  c.lineTo(w,pts[4][1]);c.lineWidth=2.7;c.strokeStyle=hue;c.stroke();
  c.lineTo(w,h);c.lineTo(0,h);c.closePath();c.globalAlpha=.4;c.fill();c.globalAlpha=1;
  for(const [x,y] of pts){
   c.beginPath();c.arc(x,y,10,0,Math.PI*2);c.fillStyle=hue+'44';c.fill();
   c.beginPath();c.arc(x,y,5,0,Math.PI*2);c.fillStyle='#fff';c.fill()
  }
 });
 if(db.lineStyle==='bars'&&!player.hidden&&!dialog)drawOn($('#barSeek'),(c,w,h)=>{
  const count=Math.floor(w/5),progress=+$('#seek').value/1000;c.lineCap='round';c.lineWidth=3;
  for(let i=0;i<count;i++){
   const p=(i+.5)/count,x=p*w,amp=1.5+(bins[Math.floor(p*bins.length)]||0)*.095;
   c.strokeStyle=player.classList.contains('paper')?(p<=progress?'#202126':'#c6c7cd'):(p<=progress?hue:'#ffffff61');c.beginPath();c.moveTo(x,h/2-amp);c.lineTo(x,h/2+amp);c.stroke()
  }
 })
}
sheet.addEventListener('pointerdown',e=>{
 const el=e.target;if(el.id!=='curve')return;
 const r=el.getBoundingClientRect(),i=Math.max(0,Math.min(4,Math.round((e.clientX-r.left-20)*4/(r.width-40))));
 el.setPointerCapture(e.pointerId);
 const slide=ev=>{
  const slider=$('[data-eq="'+i+'"]');slider.value=Math.round(24*(.5-(ev.clientY-r.top-16)/(r.height-32)));slider.dispatchEvent(new Event('input',{bubbles:true}))
 };
 slide(e);el.onpointermove=slide;el.onlostpointercapture=()=>{el.onpointermove=null;save()}
});
const covers=new Map(),coverPending=new Map(),wanted=new Map();
function mosaic(tracks,big=false){
 const unique=[...new Map(tracks.filter(t=>t?.cover).map(t=>[t.cover,t])).values()];
 const items=unique.length>=4?unique.slice(0,4):unique.slice(0,1);
 return `<span class="mosaic ${items.length===4?'four':''}">${items.map(t=>artwork(t,big)).join('')||icon('list',false,23)}${items.length===4?whiteCat:''}</span>`
}
function listArt(t){
 if(t.kind!=='list'||t.source!=='YouTube')return artwork(t);
 const tracks=covers.get(t.id)||feed.extra?.find(g=>g.parent===t.id)?.items;
 if(tracks)return mosaic(tracks);
 wanted.set(t.id,t);
 return `<span class="mosaic pending" data-mosaic="${esc(t.id)}">${icon('list',false,22)}</span>`
}
function onMosaic(v){
 const id=coverPending.get(v.token);coverPending.delete(v.token);
 const tracks=songs(Array.isArray(v.data)?v.data:v.data?.tracks||[]).filter(t=>t.cover).slice(0,4);
 covers.set(id,tracks);
 $$('[data-mosaic]').filter(el=>el.dataset.mosaic===id).forEach(el=>el.outerHTML=mosaic(tracks))
}
const lazyCover=new IntersectionObserver(entries=>entries.forEach(({target,isIntersecting})=>{
 if(!isIntersecting)return;
 lazyCover.unobserve(target);
 const t=wanted.get(target.dataset.mosaic);
 if(!t||covers.has(t.id)||[...coverPending.values()].includes(t.id))return;
 const token=++feedSerial;coverPending.set(token,t.id);send('collection',{id:t.id,browse:t.browse,token})
}));
let nextSlide=0,decorating;
function decorate(){
 decorating=0;
 $$('[data-mosaic]:not([data-seen])').forEach(el=>{el.dataset.seen='1';lazyCover.observe(el)});
 for(const node of $$('.trackTitle,.miniContent strong,.row strong,.songHead strong,.pick strong,.card strong')){
  if(node.classList.contains('ticker')||!motion()||!node.clientWidth||node.scrollWidth<=node.clientWidth+3)continue;
  const label=document.createElement('span');label.textContent=node.textContent;node.replaceChildren(label);node.classList.add('ticker');
  const diff=label.offsetWidth-node.clientWidth;
  if(diff>1)label.animate([{transform:'none',offset:.1},{transform:'translateX(-'+diff+'px)',offset:.9},{transform:'translateX(-'+diff+'px)'}],{iterations:Infinity,direction:'alternate',duration:Math.max(4800,diff*38)})
 }
}
new MutationObserver(events=>{
 if(!foreground||decorating||events.every(e=>['pos','duration','verse','miniBar'].includes(e.target.id)))return;
 decorating=requestAnimationFrame(decorate)
}).observe(document.body,{childList:true,subtree:true});
main.addEventListener('pointerdown',()=>nextSlide=Date.now()+8500,{passive:true});
setInterval(()=>{
 const rail=$('.heroes');
 if(!foreground||!rail||rail.children.length<2||document.hidden||dialog||!player.hidden||!motion()||main.scrollTop>80||Date.now()<nextSlide||touch)return;
 const i=(Math.round(rail.scrollLeft/rail.clientWidth)+1)%rail.children.length;
 nextSlide=Date.now()+6100;
 if(!i){rail.scrollLeft=0;animate(rail,[{opacity:.4},{opacity:1}],550)}
 else rail.scrollTo({left:i*rail.clientWidth,behavior:'smooth'});
 animate(rail.children[i].querySelector('.story'),[{opacity:.3,transform:'translateY(12px)'},{opacity:1,transform:'none'}],620)
},900);

const bell='<svg width="23" height="23" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="M18.5 10c0-9-13-9-13 0 0 5-3 5-2 7h17c1-2-2-2-2-7ZM10 20q2 3 4 0M12 2v1"/></svg>';
const whiteCat='<svg class="whiteCat" viewBox="0 0 84 84" aria-hidden="true"><path transform="translate(42 42)" fill="white" fill-rule="evenodd" d="M-31,-8L-27,-34L-11,-20Q0,-24 11,-20L27,-34L31,-8L33,8Q33,32 0,35Q-33,32 -33,8Z M-19,2Q-20,-5 -13,-4Q-10,-4 -9,1L-7,10Q-6,17 -13,16Q-16,16 -17,11Z M19,2Q20,-5 13,-4Q10,-4 9,1L7,10Q6,17 13,16Q16,16 17,11Z"/></svg>';
let shimmerId=0;
function loadingCat(){
 const k='waiting'+(++shimmerId);
 return '<span class="waitingCat">'+"<svg viewBox=\"0 0 200 200\" xmlns=\"http://www.w3.org/2000/svg\" aria-label=\"Cargando\">\n      <defs>\n        \n        <path id=\"catShape\" d=\"\n          M -31 -8 L -11 -20 Q 0 -24 11 -20 L 31 -8 L 33 8 Q 33 32 0 35 Q -33 32 -33 8 Z\n          M -27 -34 L -11 -20 L -31 -8 Z\n          M 27 -34 L 11 -20 L 31 -8 Z\" />\n\n        \n        <mask id=\"catMask\" maskUnits=\"userSpaceOnUse\" x=\"0\" y=\"0\" width=\"200\" height=\"200\">\n          <use href=\"#catShape\" transform=\"translate(100 100) scale(1.85)\"\n               fill=\"#ffffff\" stroke=\"#ffffff\" stroke-width=\"3\" stroke-linejoin=\"round\" />\n        </mask>\n\n        \n        <linearGradient id=\"catBase\" x1=\"100\" y1=\"30\" x2=\"100\" y2=\"168\" gradientUnits=\"userSpaceOnUse\">\n          <stop offset=\"0%\"   stop-color=\"#ffffff\" />\n          <stop offset=\"55%\"  stop-color=\"#f3f0fd\" />\n          <stop offset=\"100%\" stop-color=\"#dfd7f6\" />\n        </linearGradient>\n\n        \n        <linearGradient id=\"shimmerGrad\" x1=\"0%\" y1=\"0%\" x2=\"100%\" y2=\"28%\">\n          <stop offset=\"0%\"   stop-color=\"#ffffff\" stop-opacity=\"0\" />\n          <stop offset=\"25%\"  stop-color=\"#c6a6ff\" stop-opacity=\"0.30\" />\n          <stop offset=\"45%\"  stop-color=\"#ffffff\" stop-opacity=\"0.95\" />\n          <stop offset=\"55%\"  stop-color=\"#ffffff\" stop-opacity=\"0.95\" />\n          <stop offset=\"72%\"  stop-color=\"#a97cf2\" stop-opacity=\"0.28\" />\n          <stop offset=\"100%\" stop-color=\"#ffffff\" stop-opacity=\"0\" />\n        </linearGradient>\n      </defs>\n\n      \n      <g mask=\"url(#catMask)\">\n        <rect x=\"0\" y=\"0\" width=\"200\" height=\"200\" fill=\"url(#catBase)\" />\n\n        <g class=\"shimmer\">\n          <rect x=\"0\" y=\"0\" width=\"82\" height=\"200\" fill=\"url(#shimmerGrad)\" />\n        </g>\n      </g>\n\n      \n      <g transform=\"translate(76 111) rotate(-14)\">\n        <rect class=\"eye\" x=\"-9\" y=\"-18.5\" width=\"18\" height=\"37\" rx=\"9\" fill=\"#110f17\" />\n      </g>\n      <g transform=\"translate(124 111) rotate(14)\">\n        <rect class=\"eye\" x=\"-9\" y=\"-18.5\" width=\"18\" height=\"37\" rx=\"9\" fill=\"#110f17\" />\n      </g>\n    </svg>".replace(/catShape|catMask|catBase|shimmerGrad|catClip/g,x=>k+x)+'</span>'
}
const profilePic=t=>/^pic\/[a-f0-9-]{36}\.jpg$/.test(t||'');
function playlistArt15(p,big=false){
 return profilePic(p.image)?`<span class="mosaic">${artwork({cover:p.image},false)}</span>`:mosaic(p.tracks,big)
}
let draft='',importSerial=0;
function createPlaylist(items=[],name='',image=''){
 batch=songs(items);draft=image;
 show('newList','Crear playlist',`<div class="createScene">${artwork(draft?{cover:draft}:batch[0],false,'listBackdrop')}
 ${B('choosePicture',playlistArt15({tracks:batch,image:draft},true)+'<b>'+icon('edit',false,18)+'</b>','pickPoster','draft','Cambiar portada')}
 <input id="name" placeholder="Mi playlist" value="${esc(name)}" maxlength="100" autocomplete="off">
 <p class="sub">${batch.length?batch.length+' canciones':'Añade canciones cuando quieras'}</p>
 ${primary('confirmName','check','Crear playlist')}</div>`);
 if(!name)$('#name').focus()
}
const platforms=`<div class="providers15">
 <svg viewBox="0 0 40 40" aria-label="Spotify"><circle cx="20" cy="20" r="19" fill="#1ed760"/><g fill="none" stroke="#08130c" stroke-linecap="round"><path d="M8 14Q21 10 32 16.5" stroke-width="3.4"/><path d="M9.5 20Q20 16.7 30 22" stroke-width="2.9"/><path d="M11 25.8Q20 23 28.5 27.5" stroke-width="2.5"/></g></svg>
 <svg viewBox="0 0 40 40" aria-label="Apple Music"><defs><linearGradient id="appleRed" x2="0" y2="1"><stop stop-color="#ff5e77"/><stop offset="1" stop-color="#fa233b"/></linearGradient></defs><rect width="38" height="38" x="1" y="1" rx="9" fill="url(#appleRed)"/><path fill="#fff" d="M14 12q0-1.5 1.4-1.8l12.8-2.6q1.5-.3 1.5 1.3v17.2c0 6-9 6.7-9 1.9 0-3.1 3-3.6 5.7-4.1q1.4-.3 1.4-1.5v-9.1L16 15.7v13c0 6.2-9.1 6.5-9.1 1.9 0-3 2.9-3.6 5.7-4.1Q14 26.2 14 25Z"/></svg>
 <svg viewBox="0 0 40 40" aria-label="YouTube Music"><circle cx="20" cy="20" r="19" fill="#ff0033"/><circle cx="20" cy="20" r="12" stroke="white" fill="none"/><path d="M17 13v14l11-7Z" fill="white"/></svg>
 <svg viewBox="0 0 42 40" aria-label="SoundCloud" fill="#ff6615"><path d="M19 29V11a11 11 0 0 1 15 7c10-1 10 11 1 11Z"/>${[7,12,17,15,19].map((n,i)=>`<rect x="${i*3.5}" y="${28-n}" width="2.5" height="${n}" rx="1"/>`).join('')}</svg>
 <svg viewBox="0 0 40 40" aria-label="Bandcamp"><circle cx="20" cy="20" r="19" fill="#459eb5"/><path d="M6 27l8-14h20l-8 14Z" fill="white"/></svg></div>`;
let publicBatch=null;
function cancelImport(){
 if(importSerial){send('cancelImport');importSerial=0}
 publicBatch=null
}
function keepPublic(){
 const p=publicBatch;if(!p?.songs.length)return;
 cancelImport();polish(p.songs);createPlaylist(p.songs,p.name)
}
function importProgress(v){
 if(dialog!=='importList'||!importSerial||v.token!==importSerial)return;
 if(v.total){
  publicBatch={...v,songs:[]};
  show('importList','Importar playlist',platforms+'<h3 class="cut">'+esc(v.name)+'</h3><progress class="listMeter" value="0" max="'+v.total+'"></progress><p role="status" id="importCount" class="sub">Buscando coincidencias…</p><div id="keepPublic"></div>')
  return
 }
 const p=publicBatch;if(!p)return;
 if(v.song)p.songs.push(v.song);
 $('.listMeter').value=v.checked;
 $('#importCount').textContent=v.done?p.songs.length+' de '+p.available+' canciones encontradas.'+(p.limited?' La vista pública puede estar incompleta.':''):v.checked+' de '+p.total+' revisadas · '+p.songs.length+' encontradas';
 if(v.done&&!p.songs.length){cancelImport();return importView('No encontré coincidencias de título y artista. Prueba más tarde.')}
 if(p.songs.length&&(v.done||!$('#keepPublic button')))$('#keepPublic').innerHTML=primary('keepPublic','check',v.done?'Revisar playlist':'Usar las encontradas')
}
function importView(status=''){
 show('importList','Importar playlist',platforms+`<label class="field">${icon('link')}<input type="url" id="url" placeholder="https://…" autocomplete="off"></label><p class="sub">${esc(status)}</p>`+primary('openList','link','Importar'))
}
const newActions={
 inbox(){readInbox();send('newsRefresh')},
 choosePicture(id){send('pick',{type:7,id})},
 resetImage(){delete db.lists[page().pl].image;save();close();draw()},
 floatControl(){send('bubble',{on:!state.bubble})},
 videoHalo(){db.videoHalo=db.videoHalo===false;save();player.classList.toggle('hasHalo',db.videoHalo);if(!db.videoHalo)$('#halo')?.remove();close()},
 keepPublic,importList(){importView()},
 openList(){
  let url;try{url=new URL($('#url').value.trim())}catch{return toast('Revisa el enlace')}
  const external=url.hostname==='open.spotify.com'||url.hostname==='music.apple.com';
  if(external){
   const valid=url.hostname==='open.spotify.com'?/^\/(?:intl-[a-z]{2}\/)?(?:embed\/)?playlist\/[\da-zA-Z]{22}\/?$/:/^\/[a-zA-Z]{2}\/playlist\/(?:[^/]+\/)?pl\.[A-Za-z0-9_-]{5,100}\/?$/;
   if(!valid.test(url.pathname))return toast('Pega el enlace público de una playlist');
   url.search='';url.hash=''
  }
  if(url.protocol!=='https:'||url.username||url.password||url.port||!external&&!/(^|\.)(youtube\.com|youtu\.be|soundcloud\.com|bandcamp\.com)$/i.test(url.hostname))return toast('Usa un enlace público compatible');
  if(/(^|\.)(youtube\.com|youtu\.be)$/.test(url.hostname)){
   const id=url.searchParams.get('list');if(!id)return toast('Falta el identificador de la lista');
   url=new URL('https://www.youtube.com/playlist?list='+encodeURIComponent(id))
  }
  publicBatch=null;importSerial=++token;send('importUrl',{id:url.href,token:importSerial});
  show('importList','Buscando playlist',shimmer(3,true))
 },
 wordMode(v){db.wordMode=v;save();lyrics()},
 lyricPreset(v){db.lyricPreset=v;db.letterMotion='sweep';const p=verseStyles[v];db.letterSize=p.size||30;db.letterAlign=p.align;save();apply();lyrics()}
};
function replaceControls(){
 const host=$('.transport'),signature=[state.shuffle,state.repeat,!!state.play,!!state.waiting].join('/');
 if(!host||host.dataset.signature===signature)return;
 host.dataset.signature=signature;
 const template=document.createElement('template');template.innerHTML=stationVisible()?stationControls():transport();
 [...template.content.children].forEach((el,i)=>{
  const live=host.children[i];if(!live)return;
  live.className=el.className;
  if(live.innerHTML!==el.innerHTML&&!(el.querySelector('.waitingCat')&&live.querySelector('.waitingCat')))live.innerHTML=el.innerHTML
 })
}
let posterTicket=0;
function switchPoster(t){
 const ticket=++posterTicket,cover=$('#cover'),name=$('.trackTitle'),artist=$('.trackBar .artist');
 name.classList.remove('ticker');name.textContent=t.title;artist.textContent=t.artist||'';
 const like=$('#player [data-do=likeNow]');like.classList.toggle('active',fav(t));like.innerHTML=icon('heart',fav(t),22);
 if(stationVisible()){updateControls();progress();return}
 const selector=$('.top .avSwitch');if(selector)selector.style.visibility=videoCapable(t)||state.video?'visible':'hidden';
 // Adopt the image into the live document before waiting for network events.
 // Images owned by a template can remain inert, including for cached URLs.
 const old=cover.querySelector('img:not(.previousArt)');
 cover.querySelectorAll('.previousArt').forEach(el=>el.remove());
 if(old){old.className='previousArt';delete old.dataset.hd}
 cover.insertAdjacentHTML('afterbegin',artwork(t,true));
 const img=cover.querySelector('img');
 img.dataset.trackId=t.id;
 const active=()=>ticket===posterTicket&&cover.isConnected&&current()?.id===t.id&&img.isConnected;
 const ambient=player.querySelector('.ambient:not(.fadingArt)');
 if(ambient){
  const next=img.cloneNode();next.className='ambient';delete next.dataset.hd;
  ambient.after(next);ambient.className='ambient fadingArt';
  animate(next,[{opacity:0},{opacity:1}],260);setTimeout(()=>ambient.remove(),300)
 }
 let retired=false;
 const retire=()=>{
  if(retired||!old||!active())return;
  retired=true;
  const fade=foreground&&animate(old,[{opacity:1},{opacity:0}],170);
  if(fade)fade.onfinish=()=>old.remove();else old.remove();
 };
 const reveal=()=>{
  if(!active()||!img.naturalWidth)return;
  retire();cover.classList.remove('pendingCover');
  if(img.dataset.hd&&!pendingArt.has(img.dataset.raw))resolveArt(img)
 };
 cover.classList.add('pendingCover');
 img.addEventListener('load',reveal,{once:true});
 if(img.complete&&img.naturalWidth)reveal();
 setTimeout(retire,240);
 animate(name,[{opacity:.45,transform:'translateY(5px)'},{opacity:1,transform:'none'}],240);
 updateControls();progress();switchDir=1
}
let preload=[];
function warmCovers(){
 if(!foreground||document.hidden||!queue.length||state.low||navigator.connection?.saveData||(!state.mobileWarm&&navigator.connection?.type==='cellular'))return;
 preload=[1,2].map(n=>queue[state.idx+n]?.cover).filter(src=>src&&/^https:\/\/|^art\//.test(src)).map(src=>{const im=new Image();im.fetchPriority='low';im.src=src;return im})
}
let foreground=true;
function setActive(v){
 foreground=v;document.body.classList.toggle('suspended',!v);
 if(!v){cancelAnimationFrame(wordFrame);preload=[];document.getAnimations().filter(a=>a.effect?.target?.closest('.ticker')).forEach(a=>a.pause())}
 else{document.getAnimations().filter(a=>a.effect?.target?.closest('.ticker')).forEach(a=>a.play());syncLyrics();warmCovers();decorate()}
}
document.addEventListener('visibilitychange',()=>setActive(!document.hidden));

const commands={
 ...socialActions,
 ...pulseActions,
 loadCsv(){send('pick',{type:5})},
 csvSave(){batch=uniq(csvFound);askName('newList','Crear playlist',csvName)},
 csvDrop(i){csvFound.splice(+i,1);csvReport()},
 csvMatch(){csvTodo=csvMissing.slice(0,50);dialog='matching';csvStep()},
 cancelCsv(){csvProgress--;csvReport()},
 begin(){db.name=$('#nick').value.trim();db.started=true;save();draw(true);getFeed()},
 tab:navigate,back:goBack,close,player:full,minimize:hidePlayer,looks,eq:sound,playback,source,sleep:timer,lyrics,queue:queueView,data:dataView,
 heartFeature(id){toggleLike([...feedItems(),...db.history,...all()].find(t=>t.id===id))},
 refresh(){getFeed(true)},
 feature(id){const t=feedItems().find(s=>s.id===id);if(!t)return;if(t.kind!=='song')return remote(t);
  const a=feedTracks();start(a,a.findIndex(s=>s.id===id))},
 recent(id){const a=uniq([...db.history,...library,...db.likes]);start(a,a.findIndex(t=>t.id===id))},
 findVideo(id){
  const t=id?feedTracks().find(x=>x.id===id):modalSong;if(!t)return;
  const query=[t.artist,t.title].filter(Boolean).join(' ');
   clipTarget=t.id===current()?.id?t.id:'';  db.src='yt';kind='video';navigate('search');$('#query').value=query;$('#query').blur();searchNow(query);
 },
 watch(id){const tracks=feedTracks(),a=tracks.find(t=>t.id===id)?.clip?tracks.filter(t=>t.clip):tracks;start(a,a.findIndex(t=>t.id===id),true)},
 shelf(i){
  if(i==='quick'||i==='clips')return push({name:i==='quick'?'Selección rápida':'Vídeos musicales',tracks:feedTracks().filter(t=>i==='quick'||t.clip),clips:i==='clips'});
  const g=feedGroups()[+i];if(g)push({name:g.title,tracks:g.items});
 },
 history:i=>start(db.history,+i),likes:i=>start(db.likes,+i),
 row(i){const t=visibleTracks[+i],clip=tab==='search'&&!page()&&videoSearch();
   if(clip&&clipTarget){
    if(clipTarget!==current()?.id)return toast('La canción cambió. Busca el vídeo desde la canción actual.');
    if(!videoKey(t))return toast('Elige otro videoclip para esta canción.');
    send('clip',{track:clipTarget,url:t.id});clipTarget='';full();return
   }
   start(visibleTracks,+i,!!page()?.clips||clip)},menu:i=>menu(visibleTracks[+i],+i),nowMenu:()=>menu(current()),
 albumStart(){if(state.shuffle)send('shuffle');start(songs(visibleTracks))},
 playAll:()=>start(songs(visibleTracks)),random(){const a=uniq([...all(),...db.history]);start(a,Math.floor(Math.random()*a.length))},
 mix(){if(!state.shuffle)send('shuffle');let a=songs(visibleTracks);start(a,Math.floor(Math.random()*a.length))},
 more(){take+=80;draw()},filter(v){filter=v;take=60;draw()},
 group(name){const k=filter==='artists'?'artist':'album';push({name,album:k==='album',tracks:all().filter(t=>t[k]===name)})},
 list:key=>push({key,name:names[key]}),playlist:i=>push({pl:+i}),
 genre(value){clipTarget='';if(db.src==='local')db.src='yt';kind='song';q=value;navigate('search');$('#query').blur();searchNow(value)},
 localSearch(){clipTarget='';q='';db.src='local';navigate('search');$('#query').focus()},
 submit(){searchNow($('#query').value);$('#query').blur()},
 provider(v){clipTarget='';db.src=v;kind='song';save();syncVoiceIndex();close();draw();if(q)searchNow()},
 kind(v){kind=v;if(!videoSearch())clipTarget='';searchNow()},
 retryCollection(){let p=page();p.failed=false;p.busy=true;p.token=++token;draw();send(p.station?'station':'collection',{token,id:p.cover.id,name:p.name,browse:p.cover.browse,videoId:videoKey(p.cover),artist:p.cover.kind==='artist'})},
 like(){close();toggleLike(modalSong)},likeNow(){toggleLike(current())},
 toList:()=>pickList([modalSong]),saveAll:()=>createPlaylist(visibleTracks,page()?.name||q||''),saveQueue:()=>createPlaylist(queue),
 add(){show('add','Añadir a Biblioteca',action('pickAudio','music','Archivos de audio del teléfono')+action('newList','plus','Crear playlist')+action('restore','download','Recuperar copia de seguridad'))},
 ...newActions,

 pickAudio(){close();filter='local';navigate('library');send('pick',{type:1})},
 pickLrc(){send('pick',{type:2,id:current().id})},
 credit:url=>send('open',{url}),
 reloadLyrics(){delete db.lyrics[current().id];lyricBusy='';lyrics()},
 restore(){send('pick',{type:3})},
 export(){const {likes,lists,lyrics,lyricSource,offset,theme,colorMode,style,dynamic,motion,blur,src,avatar,radius,dock,tempo,face,backdrop,shape,lineStyle,homeStyle,letterSize,letterAlign,letterMotion,softLines,uiLang,djLang,hibiBreaks}=db;send('export',{data:JSON.stringify({format:'nyxbox-1',data:{likes,lists,lyrics,lyricSource,offset,theme,colorMode,style,dynamic,motion,blur,src,avatar,radius,dock,tempo,face,backdrop,shape,lineStyle,homeStyle,letterSize,letterAlign,letterMotion,softLines,uiLang,djLang,hibiBreaks}})})},
 clearHistory(){searchCache.clear();db.history=[];db.searches=[];save();close();draw();toast('Historial borrado')},
 rename:()=>askName('rename','Nombre de perfil',db.name),newList(){createPlaylist()},fromBatch(){createPlaylist(batch)},
 attach:i=>addTo(+i,batch),
 confirmName(){
  const s=$('#name').value.trim();if(!s)return toast('Escribe un nombre');
  if(dialog==='newList'){db.lists.push({name:s,image:draft,tracks:batch.slice()});batch=[];close();save();push({pl:db.lists.length-1});return}
  if(dialog==='rename')db.name=s;else if(dialog==='renameList')db.lists[page().pl].name=s;
  save();close();draw();
 },
 editList(){show('edit','Opciones de playlist',action('sharePlaylist','share','Compartir playlist')+action('choosePicture','edit','Cambiar portada',String(page().pl))+(db.lists[page().pl].image?action('resetImage','sync','Restaurar portada automática'):'')+action('renameList','edit','Cambiar nombre')+action('pickTracks','plus','Añadir canciones')+action('downloadList','download','Descargar todas')+action('deleteList','trash','Eliminar playlist'))},
 renameList(){askName('renameList','Cambiar nombre',db.lists[page().pl].name)},
 deleteList(){show('delete','¿Eliminar esta playlist?',primary('confirmDelete','trash','Eliminar playlist'))},
 confirmDelete(){db.lists.splice(page().pl,1);save();close();stack.pop();navigate('library')},
 pickTracks(){const p=db.lists[page().pl];batch=all().filter(t=>!p.tracks.some(s=>s.id===t.id));show('tracks','Añadir canciones',batch.map((t,i)=>action('pickOne','plus',t.title,i,t.artist)).join('')||empty('music','Puedes añadir más desde el buscador.'))},
 pickOne(i){addTo(page().pl,[batch[+i]]);commands.pickTracks()},
 detach(){
  const row=playlistRow;playlistRow=null;close();
  if(!row||row.owner!==db.lists[page()?.pl]||row.owner.tracks[row.index]!==modalSong)return;
  row.owner.tracks.splice(row.index,1);save();draw()
 },
 enqueue(v){send('enqueue',{song:modalSong,next:v==='next'});close();toast('Añadida a la cola')},
 skip:i=>send('skip',{i:+i}),raise:i=>send('move',{i:+i,to:+i-1}),lower:i=>send('move',{i:+i,to:+i+1}),remove:i=>send('remove',{i:+i}),trim:()=>send('clear'),
 artistRelease(i){const t=page()?.profile?.albums?.[+i];if(t)remote(t)},
 artist(){modalSong=current();commands.viewArtist()},
 viewArtist(){const t=modalSong;close();hidePlayer();if(t.artistUrl||t.artistBrowse)remote({id:t.artistUrl||'https://music.youtube.com/channel/'+t.artistBrowse,browse:t.artistBrowse,kind:'artist',title:t.artist,cover:t.cover});else if(!t.id.startsWith('https:'))push({name:t.artist,tracks:all().filter(s=>s.artist===t.artist)});else commands.genre(t.artist)},
 radio(){const t=modalSong;if(!videoCapable(t))return commands.genre(t.artist+' '+t.title+' mix');
  const p={name:'Radio de '+t.title,cover:t,tracks:[],busy:true,token:++token,station:true};push(p);send('station',{videoId:videoKey(t),token:p.token})},

 platforms(){show('platforms','Abrir en otra app',action('platform','link','YouTube Music','https://music.youtube.com/search?q=')+action('platform','link','Spotify','https://open.spotify.com/search/')+action('platform','link','Apple Music','https://music.apple.com/ec/search?term='))},
 platform(base){send('open',{url:base+encodeURIComponent(modalSong.title+' '+modalSong.artist)})},
 download:()=>download([modalSong]),downloadList:()=>download(visibleTracks),
 retryDownload(id){const f=transfers.get(id);if(f?.status==='failed')send('download',{song:f.song})},
 confirmDownload(){batch.forEach(song=>send('download',{song}));toast('Descargas en cola · '+batch.length);batch=[];close()},
 forget(){show('forget','¿Quitar de este dispositivo?',primary('confirmForget','trash','Quitar de Nextbox'))},
 confirmForget(){send('forget',{id:modalSong.id});close()},
 audioOnly(){if(state.video)send('video')},videoOnly(){if(!state.video)send('video')},
 video(){close();send('video');full()},
 line:s=>send('seek',{ms:Math.max(0,(+s-(db.offset[current().id]||0))*1000)}),
 offset(s){const id=current().id;db.offset[id]=s==='reset'?0:Math.round(((db.offset[id]||0)+Number(s))*10)/10;save();$('[data-do=offset][data-a=reset]').textContent=db.offset[id].toFixed(1)+' s';syncLyrics();shareWords()},
 letters(){letterOptions=!letterOptions;$('.lyricOptions').hidden=!letterOptions;$('.typeBtn').classList.toggle('active',letterOptions);lastLine=-2;syncLyrics()},
 size(v){setSize(db.letterSize+Number(v));syncLyrics()},
 letterMotion(v){db.letterMotion=v;save();lyrics()},
 lyricAlign(){db.letterAlign=db.letterAlign==='left'?'center':'left';save();lyrics()},
 soft(){db.softLines=!db.softLines;save();lyrics()},
 avatar:avatarView,photo(v){delete db.photo;db.avatar=+v;save();draw();close()},
 face(v){db.face=v;save();apply();looks()},
 tempo(v){db.motion=+v!==0;db.tempo=+v||1;save();apply();looks();animate($('.studio'),[{opacity:.25,transform:'translateX(22px)'},{opacity:1,transform:'none'}],460)},
 design(v){const [key,value]=v.split('/');if(!designChoices[key]?.[value])return;
  db[key]=value;db.dynamic=db.backdrop==='art';save();apply();if(key==='homeStyle'&&tab==='home'&&!page())draw();if(!player.hidden)full();looks()},
 theme(v){db.colorMode='manual';db.theme=v;save();apply();looks()},style(v){if(!skins[v])return;db.style=v;save();if(!player.hidden){full();animate($('#cover'),[{opacity:.25,transform:'scale(.82)'},{opacity:1,transform:'none'}],400)}looks()},
 pref(k){db[k]=!db[k];save();apply();if(!player.hidden)full();looks()},
 fxOn(){db.fx.on=!db.fx.on;save();send('eq',db.fx);sound()},
 preset(k){db.fx.bands=[...presets[k]];db.fx.on=true;save();send('eq',db.fx);sound()},
 speed(v){state.speed=+v;send('speed',{value:+v});playback()},
 silence(){state.skipSilence=!state.skipSilence;send('silence');playback()},
 height(v){state.height=+v;send('height',{i:+v});playback()},
 quality(mode){state.low=mode==='low';state.automatic=mode==='auto';send('quality',{mode});playback()},
 mobileWarm(){if(state.low)return toast('Cambia la calidad para permitir la precarga');state.mobileWarm=!state.mobileWarm;send('mobileWarm');playback()},
 setSleep(v){send('sleep',{i:+v});close();toast(+v?'Temporizador activado':'Temporizador desactivado')},
 stats(){send('stats');statistics()},period:statistics,
 about(){show('about','Nextbox 2.0.0','<p class="sub">Reproductor independiente para Android. Las recomendaciones de Inicio provienen del catálogo público de YouTube Music para Ecuador. Usa AndroidX Media3, NewPipe Extractor, Kokoro, Vosk, LRCLIB, Unison y lyrics.ovh. La disponibilidad del catálogo depende de cada servicio.</p>'+action('licenses','library','Licencias y atribuciones')+action('repo','link','Código y créditos en GitHub'))},
 licenses:()=>send('open',{url:'https://github.com/Box-Hibi/NyxBox/blob/main/CREDITOS.md'}),
 repo:()=>send('open',{url:'https://github.com/Box-Hibi/NyxBox'})
};
document.addEventListener('click',e=>{
 if(e.target===shade)return close();
 const btn=e.target.closest('button');if(!btn)return;
 const cmd=btn.dataset.do;
 if(btn.matches('.primary,.icon,.choice,.mode,.navitem,.lyricCard')&&motion()){
  const face=btn.querySelector('svg');
  animate(btn,[{transform:'scale(.91,1.05)'},{transform:'scale(1.07,.93)'},{transform:'scale(.98,1.04)'},{transform:'none'}],410);
  if(face)animate(face,[{transform:'perspective(100px) rotateY(-80deg) scale(.68)'},{transform:'perspective(100px) rotateY(15deg) scale(1.12)'},{transform:'none'}],365);
 }
 if(cmd==='next'||cmd==='prev')switchDir=cmd==='next'?1:-1;
 if(['toggle','next','prev','shuffle','repeat','output'].includes(cmd))send(cmd);
 else if(commands[cmd])commands[cmd](btn.dataset.a);
});
document.addEventListener('keydown',e=>{
 if(e.target.id==='djPrompt'&&e.key==='Enter'&&!e.isComposing){e.preventDefault();commands.djAsk()}
});
document.addEventListener('input',e=>{
 const el=e.target;
 if(el.id==='fontSize'){setSize(+el.value);return}
 if(el.id==='radius'){
  db.radius=+el.value;$('#radiusNumber').textContent=el.value+' px';
  el.style.setProperty('--progress',100*db.radius/44+'%');apply();
 }
 if(el.id==='seek'){
  rangeHeld=true;el.style.setProperty('--progress',el.value/10+'%');
  $('#pos').textContent=time((state.dur||current().duration*1000)*el.value/1000000);
 }
 if(el.id==='query'){
  clearTimeout(searchTimer);
  if(!el.value.trim()||db.src==='local')searchNow(el.value,false);
  else searchTimer=setTimeout(()=>searchNow(el.value,false),320);
 }
 if(el.dataset.eq!=null){
  const k=el.dataset.eq;if(isNaN(+k))db.fx[k]=+el.value;else db.fx.bands[k]=+el.value;
  $('#v'+k).textContent=el.value+(isNaN(+k)?'':' dB');
  el.style.setProperty('--progress',100*(el.value-el.min)/(el.max-el.min)+'%');
  db.fx.on=true;send('eq',db.fx);paintPulse();const fxButton=$('[data-do=fxOn] strong');if(fxButton)fxButton.textContent='Efectos activados';
 }
});
document.addEventListener('change',e=>{
 if(e.target.id==='radius')save();
 if(e.target.id==='seek'){rangeHeld=false;send('seek',{ms:Math.round((state.dur||current().duration*1000)*e.target.value/1000)})}
 if(e.target.dataset.eq!=null){save();sound()}
});
document.addEventListener('keydown',e=>{
 if(e.key==='Escape')goBack();
 if(e.key!=='Enter')return;
 const key={djPrompt:'djAsk',nick:'begin',name:'confirmName',query:'submit',url:'openList'}[e.target.id];
 if(key)commands[key]();
});
let touch,press;
function settle(el){
 if(!el?.style.transform)return;
 const transform=el.style.transform;el.style.transform='';
 animate(el,[{transform},{transform:'none'}],290);
}
document.addEventListener('touchstart',e=>{
 const el=e.target.closest('#cover,#mini,#player,#sheet');
 if(!el||e.target.closest('input,#curve,button.icon,#lyricPane,.previews,.queueRows,.studio')||e.touches.length!==1||state.video&&el.id==='cover')return;
 const p=e.touches[0];touch={x:p.clientX,y:p.clientY,id:el.id,el};
 if(el.id==='cover')press=setTimeout(()=>{touch=null;looks()},550);
},{passive:true});
document.addEventListener('touchmove',e=>{
 if(!touch)return;
 const dx=e.touches[0].clientX-touch.x,dy=e.touches[0].clientY-touch.y;
 if(Math.hypot(dx,dy)<8)return;
 clearTimeout(press);
 if(!motion())return;
 if(!touch.axis)touch.axis=Math.abs(dx)>Math.abs(dy)?'x':'y';
 if(touch.axis==='x'&&['mini','cover'].includes(touch.id))touch.el.style.transform=`translateX(${dx*.48}px) scale(${1-Math.min(.09,Math.abs(dx)/1800)})`;
 if(touch.axis==='y'&&dy>0&&['cover','player'].includes(touch.id)&&player.scrollTop<2)
  player.style.transform=`translateY(${dy*.76}px) scale(${1-Math.min(.14,dy/1900)})`;
 if(touch.axis==='y'&&dy<0&&touch.id==='mini')mini.style.transform=`translateY(${dy*.45}px)`;
 if(touch.axis==='y'&&dy>0&&touch.id==='sheet'&&sheet.scrollTop===0)sheet.style.transform=`translateY(${dy*.65}px)`;
},{passive:true});
document.addEventListener('touchcancel',()=>{settle(touch?.el);settle(player);touch=null;clearTimeout(press);rangeHeld=false});
document.addEventListener('touchend',e=>{
 clearTimeout(press);if(!touch)return;
 const p=e.changedTouches[0],dx=p.clientX-touch.x,dy=p.clientY-touch.y,{id,el}=touch;touch=null;
 if(dy>70&&Math.abs(dx)<dy&&(id==='player'||id==='cover')&&player.scrollTop<2){hidePlayer();return}
 if(Math.abs(dx)>55&&Math.abs(dx)>Math.abs(dy)&&['cover','mini'].includes(id)){switchDir=dx<0?1:-1;send(dx<0?'next':'prev')}
 else if(dy>85&&id==='sheet'&&sheet.scrollTop===0)close();
 else if(dy<-50&&id==='mini')full();else if(dy<-70&&id==='cover')queueView();
 settle(el);if(el!==player)settle(player);
},{passive:true});
function receive(name,v){
 if(socialEvent(name,v))return;
 if(name==='foreground'){setActive(v);if(v){syncSurface();if(!player.hidden)requestAnimationFrame(videoBox)}return}
 if(name==='picture'){
  if(!profilePic(v.url))return;
  if(v.id==='avatar')db.photo=v.url;
  else if(v.id==='draft'){if(dialog==='newList')createPlaylist(batch,$('#name').value,v.url);return}
  else if(db.lists[+v.id])db.lists[+v.id].image=v.url;
  save();close();draw();return
 }
 if(name==='importProgress')return importProgress(v);
 if(name==='importUrl'){
  if(dialog!=='importList'||v.token!==importSerial)return;
  importSerial=0;
  if(!v.data?.tracks?.length)return importView('Sin canciones disponibles. Comprueba que la playlist sea pública y que tengas conexión.');
  polish(v.data.tracks);createPlaylist(v.data.tracks,v.data.name||'Mi playlist');
  if(v.data.more)toast('Se importó una parte de la playlist');return
 }
 if(name==='halo'){
  if(!state.video||db.videoHalo===false||player.hidden||dialog)return;
  let el=$('#halo');if(!el){el=document.createElement('img');el.id='halo';player.prepend(el)}
  el.src='data:image/jpeg;base64,'+v;return
 }
 if(name==='spectrum'){if(state.playing){bins=v;paintPulse()}return}
 if(name==='translation')return translationResult(v);
 if(name==='collection'&&coverPending.has(v.token))return onMosaic(v);
 if(name==='library')polish(v);
 if(v?.queue)polish(v.queue);
 if(name==='feed')v.data?.forEach(g=>polish(g.items));
 if(['search','collection','station'].includes(name))polish(v.data?.tracks||v.data);
 if(name==='inset'){document.documentElement.style.setProperty('--safe',v+'px');return}
 if(name==='ready'){connected=true;syncVoiceIndex();getFeed();return}
 if((name==='feed'||name==='collection')&&requests.has(v.token))return feedAnswer(v);
 if(name==='transfer')return showTransfer(v);
 if(name==='toast')return toast(v);
 if(name==='stats'){stats=v;if(tab==='user'&&!page())draw();if(dialog==='stats')statistics();return}
 if(name==='library'){library=v;offlineCovers.clear();for(const item of library)if(item.localCover)offlineCovers.set(item.id,item.localCover);
  if(current()&&offlineCovers.has(current().id)){drawMini();if(!player.hidden&&!folding)switchPoster(current())}
  if(tab==='library'||page()?.key||tab==='home'&&!page()&&player.hidden)draw();return}
 if(name==='state'){
  const priorTrack=current(),before=priorTrack?.id,old=state;
  state=v;refreshMixer();if(v.queue){if(drag)endDrag(false);queue=v.queue;}clockStamp=performance.now();if(old.bubble!==v.bubble&&tab==='user'&&!page())draw();
  const t=current(),changed=t?.id!==before||t?.cover!==priorTrack?.cover||t?.title!==priorTrack?.title||t?.artist!==priorTrack?.artist;if(changed||old.tint!==v.tint)document.documentElement.style.setProperty('--accent',accent());
  if(changed)bins=[];if(changed){if(t?.id!==before)externalClock=null;warmCovers();shareWords()}
  if(v.video&&(old.videoReady!==v.videoReady||old.aspect!==v.aspect)){
   player.classList.toggle('ready',!!v.videoReady);player.style.setProperty('--ratio',Math.max(1.4,v.aspect||16/9));requestAnimationFrame(videoBox)
  }
  if($('#videoShift'))$('#videoShift').textContent=((v.videoOffset||0)/1000).toFixed(1)+' s';
  if(opening&&opening===t?.id&&state.video){opening='';drawMini();full()}
  if(changed && t && (state.play||state.playing)){
   db.history=uniq([t,...db.history]).slice(0,100);save();
  }
  if(t && state.playing && db.history[0]?.id!==t.id){db.history=uniq([t,...db.history]).slice(0,100);save()}
  if(!t && dialog==='queue')close();
  document.body.classList.toggle('isPlaying',!!state.playing);
  if('onAir' in v&&(air!==v.onAir||airCaption!==(v.hibiCaption||'')||air&&old.playing!==v.playing))setAir({active:v.onAir,caption:v.hibiCaption});
  const radioChange=!player.hidden&&stationVisible()!==!!(air&&!v.video);
  if(starting&&v.onAir&&t){starting=false;clearTimeout(startLimit);full()}
  if(radioChange||changed||v.queue||old.idx!==v.idx||['play','playing','repeat','shuffle','waiting','video','format','error'].some(k=>old[k]!==state[k])){
   drawMini();
   if(!player.hidden&&!folding&&t){
    if(radioChange||changed||old.video!==state.video)full(changed);
    else updateControls();
   }
   if(dialog==='queue'&&(changed||v.queue||old.idx!==v.idx))queueView();
   if(dialog==='lyrics'&&!changed&&state.play!==old.play&&$('.lyricFoot [data-do=toggle]'))$('.lyricFoot [data-do=toggle]').innerHTML=playIcon();
   if(dialog==='lyrics'&&t?.id!==before){verseClock=-1;if(t)lyrics();else close()}
   if(changed&&tab==='home'&&!page()&&t&&player.hidden)draw();
   if(changed)$$('main [data-track]').forEach(el=>el.classList.toggle('current',el.dataset.track===t?.id));
  }
  progress();return;
 }
 if(name==='search' && v.token===csvProgress && dialog==='matching'){
  const needle=csvTodo.shift(),candidate=songs(v.data||[]).find(t=>clean(needle).includes(clean(t.title)));
  if(candidate){csvFound.push(candidate);csvMissing.splice(csvMissing.indexOf(needle),1)}
  if(v.error){csvReport();toast('No se pudo consultar el catálogo. Conservé las coincidencias.');return}
  setTimeout(csvStep,400);return;
 }
 if(name==='search' && busy && v.token===searchTicket){
  busy=false;failed=!!v.error;
  if(!failed&&v.data?.length){
   if(searchCache.size>=20)searchCache.delete(searchCache.keys().next().value);
   searchCache.set(pendingKey,{at:Date.now(),data:v.data});
  }
  results=uniq([...localMatches,...(v.data||[])]);if(tab==='search'&&!page())refreshResults();
 }
 if(name==='artistMeta'){
  const p=stack.find(p=>p.token===v.token);if(!p?.profile||!v.data)return;
  for(const key of ['subscribers','cover','description'])if(!p.profile[key]&&v.data[key])p.profile[key]=v.data[key];
  if(page()===p)draw();return;
 }
 if(name==='collection'||name==='station'){
  let p=stack.find(p=>p.token===v.token);if(!p)return;
  p.busy=false;p.profile=v.data?.profile;p.tracks=Array.isArray(v.data)?v.data:v.data?.tracks||[];p.failed=!!v.error;
  if(p.profile&&(!p.profile.subscriberLabel||!p.profile.cover)&&p.profile.subscribers==null){
   const id=p.cover.browse?'https://www.youtube.com/channel/'+p.cover.browse:p.cover.id;
   send('artistMeta',{id,token:p.token});
  }
  if(p===page())draw();
 }
 if(name==='lyrics'){
  if(lyricBusy!==v.id)return;lyricBusy='';
  const hit=typeof v.data==='string'?{text:v.data}:v.data||{};
  const {text,...source}=hit;
  if(text){db.lyrics[v.id]=text;db.lyricSource[v.id]=source;save()}
  if(current()?.id===v.id){
   syncPreview();
   if(text)refreshVerse();
   else if(dialog==='lyrics'&&$('#lyricPane'))$('#lyricPane').innerHTML='<p>Sin letra disponible.</p>'+B('reloadLyrics','Reintentar','choice')+B('pickLrc','Importar LRC','choice')
  }
 }
 if(name==='lrc'){lyricBusy='';delete db.lyricSource[v.id];db.lyrics[v.id]=v.text;save();syncPreview();if(current()?.id===v.id)refreshVerse()}
 if(name==='import')restore(v);
 if(name==='csv')readCsv(v.text);
}
window.addEventListener('offline',()=>{
 requests.clear();feedError=true;
 if(busy){busy=false;failed=true;token++;refreshResults()}
 if(tab==='home'&&!page())draw();
});
window.addEventListener('online',()=>{if(feedError||!feedItems().length)getFeed(true);if(failed&&tab==='search'&&q)searchNow(q,false)});
window.receive=receive;
polish(db.history);polish(db.likes);db.lists.forEach(p=>polish(p.tracks));feedGroups().forEach(g=>polish(g.items));
draw();send('ready',{motion:motion()});
