'use strict';
const $=s=>document.querySelector(s), $$=s=>[...document.querySelectorAll(s)];
const main=$('main'), player=$('#player'), mini=$('#mini'), sheet=$('#sheet'), shade=$('#shade');
const esc=(s='')=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const send=(cmd,data={})=>window.Nyx?.send(cmd,JSON.stringify(data));
const demos=['Órbita violeta','Marea baja','Sol de neón'].map((title,i)=>({title,artist:['Luma Norte','Isla Cero','Río Prisma'][i],id:'demo:'+i,art:i,duration:[40,48,32][i],source:'NyxBox',kind:'song',album:'Horizontes'}));
let db={name:'',theme:'#c8adff',style:'classic',motion:true,blur:true,dynamic:true,likes:[],lists:[],history:[],searches:[],lyrics:{},offset:{},fx:{bands:[0,0,0,0,0],on:false,bass:0,space:0},src:'yt'};
try{Object.assign(db,JSON.parse(localStorage.getItem('nyx1')||'{}'))}catch{}
const save=()=>{try{localStorage.setItem('nyx1',JSON.stringify(db))}catch{toast('No queda espacio para guardar los cambios')}};
let state={idx:0,ms:0,dur:0,repeat:0,speed:1},queue=[],library=[],stats={},tab='home',stack=[],dialog='',modalSong=null;
let q='',kind='song',filter='all',results=[],busy=false,failed=false,token=0,lyricBusy='',lastLine=-1,offsetScroll=0,searchTimer,toastTimer,rangeHeld=false,connected=false;
const current=()=>queue[state.idx], songs=a=>a.filter(t=>t.kind==='song'), fav=t=>db.likes.some(s=>s.id===t?.id);
const uniq=a=>[...new Map(a.map(t=>[t.id,t])).values()];
const all=()=>uniq([...library,...db.likes,...db.lists.flatMap(p=>p.tracks),...demos]);
const page=()=>stack[stack.length-1];
function toast(s){const t=$('#toast');t.hidden=false;t.textContent=s;clearTimeout(toastTimer);toastTimer=setTimeout(()=>t.hidden=true,2700)}
function time(sec){let n=Math.floor(Math.max(0,sec||0));return Math.floor(n/60)+':'+String(n%60).padStart(2,'0')}
function apply(){
 const root=document.documentElement.style;
 root.setProperty('--accent',db.theme);root.setProperty('--glass',db.blur?'blur(24px)':'none');root.setProperty('--motion',db.motion?'.25s':'0s');
}
const B=(cmd,content,cls='',arg='',label='')=>`<button class="${cls}" data-do="${cmd}" data-a="${esc(arg)}" ${label?'aria-label="'+esc(label)+'"':''}>${content}</button>`;
const I=(cmd,key,name,arg='',active=false,size=23)=>B(cmd,icon(key,active&&key==='heart',size),'icon'+(active?' active':''),arg,name);
const action=(cmd,key,name,arg='',hint='',tile=false)=>B(cmd,icon(key)+`<span class="grow">${esc(name)}${hint?'<small>'+esc(hint)+'</small>':''}</span>`+icon('arrow',false,17),'action'+(tile?' tile':''),arg);
const choice=(cmd,label,val,on)=>B(cmd,esc(label),'choice'+(on?' active':''),val);
const primary=(cmd,key,label,arg='')=>B(cmd,icon(key,false,19)+esc(label),'primary',arg);
const empty=(key,s)=>`<div class="empty">${icon(key,false,36)}${esc(s)}</div>`;
const section=(s,cmd='',arg='')=>`<div class="section"><h2>${esc(s)}</h2>${cmd?B(cmd,'Ver todo','',arg):''}</div>`;
const head=(s,btn='')=>`<header>${stack.length?I('back','back','Volver'):''}<h1 class="grow">${esc(s)}</h1>${btn}</header>`;
const title=(s,sub)=>`<span class="grow"><strong>${esc(s)}</strong><small>${esc(sub)}</small></span>`;
function artwork(t,wide=false,cls=''){
 let url=t?.cover||'';
 const art=t?.art??hash(t?.id)%6;
 if(!/^https:\/\/[a-zA-Z0-9.-]+\//.test(url)&&!/^art\/[a-f0-9-]+\.jpg$/.test(url))url=landscape(art,wide);
 return `<img class="${cls}" alt="" data-art="${art}" src="${esc(url)}">`;
}
window.addEventListener('error',e=>{if(e.target.tagName==='IMG' && !e.target.src.startsWith('data:'))e.target.src=landscape(+e.target.dataset.art||0)},true);
function row(t,i,mode='row'){
 let x=mode==='queue',info=t.kind!=='song'?t.kind==='artist'?'Artista':(t.artist||'Lista'):(t.artist||'Artista')+(t.downloaded?' · Descargada':'');
 return `<div class="row ${current()?.id===t.id?'current':''}" data-track="${esc(t.id)}">${B(x?'skip':'row',artwork(t)+title(t.title,info),'line grow',i)}
 ${x?I('raise','up','Subir',i)+I('lower','down','Bajar',i)+I('remove','close','Quitar',i):
 (t.duration?'<span class="duration">'+time(t.duration)+'</span>':'')+(t.kind==='song'?I('menu','more','Opciones de '+t.title,i):I('row','arrow','Abrir',i))}</div>`;
}
let visibleTracks=[],take=60;
function rows(items,emptyText='Todavía no hay canciones aquí.'){
 visibleTracks=items;
 return items.length?items.slice(0,take).map((t,i)=>row(t,i)).join('')+(items.length>take?B('more','Mostrar más','choice'):''):empty('music',emptyText);
}
const rail=(list,cmd)=>`<div class="rail">${list.slice(0,12).map((t,i)=>B(cmd,artwork(t)+`<strong>${esc(t.title)}</strong><small>${esc(t.artist)}</small>`,'card',i)).join('')}</div>`;
const trimmedName=()=>db.name.trim()||'Oyente';
function home(){
 const featured=[...demos];if(db.history.length)featured.unshift(db.history[0]);
 
 const heroes=featured.map((t,i)=>B('feature',artwork(t,true)+`<span class="badge eyebrow">${icon('star',true,15)}${i===0&&db.history.length?'Volver a escuchar':'Sesión Nyx · 0'+(t.art+1)}</span><h1>${esc(t.title)}</h1><p class="cut">${esc(t.artist)}</p><span class="icon">${icon('play',true,24)}</span>`,'hero',t.id)).join('');
 return `<header><div class="brand line">${logo}NyxBox</div><div class="line">${I('list','clock','Historial','history')+B('tab',esc(trimmedName()[0].toUpperCase()),'avatar','user','Perfil')}</div></header>
 <div class="heroes rail">${heroes}</div><div class="dots">${featured.map((_,i)=>`<span class="${i?'':'on'}"></span>`).join('')}</div>
 ${db.history.length?section('Escuchaste hace poco','list','history')+rail(db.history,'history'):''}
 ${section(db.likes.length?'Tus favoritas':'Sesiones sin conexión','list',db.likes.length?'likes':'demos')+rail(db.likes.length?db.likes:demos,db.likes.length?'likes':'demos')}
 ${section('Para descubrir','tab','search')}
 <div class="grid">${genres.slice(0,4).map(genre).join('')}</div>
 ${section('Tu mezcla')+primary('random','shuffle','Sorpréndeme')+rows(uniq([...popular(),...all()]).slice(0,8))}`;
}
const genres=['Lo-fi','Pop latino','Indie','Electrónica','K-pop','Rock','Anime','Salsa','Instrumental','Reguetón','Jazz','Bachata'];
const genre=(g,i)=>B('genre',esc(g)+artwork({art:(i+3)%6}),'genre',g).replace('class="genre"',`class="genre" style="background:${palettes[(i+3)%6][4]}"`);
const providers={yt:'YouTube Music',sc:'SoundCloud',bc:'Bandcamp',local:'Mi música'};
function searchView(){
 return head('Buscar',I('source','tune','Fuentes'))+`<div class="field">${icon('search')}<input id="query" type="search" autocomplete="off" placeholder="Canción, artista o enlace" value="${esc(q)}" enterkeyhint="search">${I('submit','arrow','Buscar')}</div>
 <div class="choices">${Object.entries(providers).map(([v,n])=>choice('provider',n,v,db.src===v)).join('')}</div>
 <div id="results">${searchResults()}</div>`;
}
function searchResults(){
 if(!q)return (db.searches.length?section('Búsquedas recientes')+`<div class="choices">${db.searches.map(s=>choice('genre',s,s,false)).join('')}</div>`:'')+
 section('Explorar por género')+`<div class="grid">${genres.map(genre).join('')}</div>`;
 const types=({yt:['song','artist','album','list','video'],sc:['song','artist','list'],bc:[],local:[]})[db.src];
 const names={song:'Canciones',artist:'Artistas',album:'Álbumes',list:'Listas',video:'Vídeos'};
 return `<div class="choices">${types.map(v=>choice('kind',names[v],v,kind===v)).join('')}</div>`+
 (busy?empty('search','Buscando en '+providers[db.src]+'…'):failed?empty('link','No se pudo consultar esta fuente. Prueba otra o revisa la conexión.')+primary('submit','repeat','Reintentar'):
 (songs(results).length>1?`<div class="buttons">${primary('playAll','play','Reproducir')+choice('saveAll','Guardar lista','',false)}</div>`:'')+rows(results,'No hay coincidencias. Prueba con otro nombre.'));
}
function refreshResults(){const el=$('#results');if(el)el.innerHTML=searchResults()}
function searchNow(value=q,remember=true){
 clearTimeout(searchTimer);token++;take=60;
 q=value.trim();failed=false;busy=false;results=[];
 if(q){
  if(remember){db.searches=[q,...db.searches.filter(s=>s!==q)].slice(0,12);save()}
  if(db.src==='local')results=all().filter(t=>(t.title+' '+t.artist+' '+t.album).toLowerCase().includes(q.toLowerCase()));
  else{busy=true;send('search',{q,kind,src:db.src,token})}
 }
 refreshResults();
}
function libraryView(){
 const list=db.lists.map((p,i)=>B('playlist',artwork(p.tracks[0]||{art:i%6},false,'square')+title(p.name,p.tracks.length+' canciones')+icon('arrow',false,18),'action',i)).join('');
 const filters={all:'Todo',local:'Locales',offline:'Descargas',lists:'Listas',artists:'Artistas',albums:'Álbumes'};
 const types=`<div class="choices">${Object.entries(filters).map(([v,n])=>choice('filter',n,v,v===filter)).join('')}</div>`;
 const controls=`<div class="grid">${[['heart','Favoritos','likes'],['download','Descargas','offline'],['clock','Historial','history'],['bars','Más sonadas','top']].map(([k,s,v])=>B('list',icon(k)+s,'quick',v)).join('')}</div>`;
 const lists=section('Tus listas')+action('newList','plus','Crear lista')+action('importList','link','Importar lista')+list;
 let body=controls+lists+section('Canciones')+rows(all());
 if(filter==='lists')body=lists;
 if(filter==='local'||filter==='offline')body=rows(group(filter),filter==='local'?'Usa el botón + para añadir audio del teléfono.':'Abre el menú de una canción en línea y elige Descargar.');
 if(filter==='artists'||filter==='albums'){
   const key=filter==='artists'?'artist':'album';
   body=[...new Set(all().map(t=>t[key]).filter(Boolean))].map(n=>action('group',key==='artist'?'user':'disc',n,n,'',true)).join('')||empty('disc','No hay metadatos disponibles.');
 }
 return head('Biblioteca',`<div class="tools">${I('localSearch','search','Buscar en mi música')+I('add','plus','Añadir')}</div>`)+types+body;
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
const group=k=>({history:db.history,likes:db.likes,local:library.filter(t=>!t.downloaded),offline:library.filter(t=>t.downloaded),demos,top:popular(),all:all()})[k]||[];
const names={likes:'Favoritos',history:'Historial',offline:'Descargas',demos:'Sesiones sin conexión',top:'Más sonadas',all:'Canciones'};
function tracksOf(p){return p.key?group(p.key):p.pl!==undefined?db.lists[p.pl]?.tracks||[]:p.tracks||[]}
function detail(p){
 const a=tracksOf(p),pl=p.pl!==undefined,name=pl?db.lists[p.pl]?.name:p.name;
 const duration=a.reduce((sum,t)=>sum+(+t.duration||0),0);
 return head('',pl?I('editList','more','Editar lista'):I('saveAll','list','Guardar en una lista'))+`<div class="coverHero">${artwork(p.cover||a[0])}<h1>${esc(name)}</h1>
 <p class="sub">${a.length} pistas · ${Math.round(duration/60)} min</p>
 <div class="buttons">${a.length?primary('playAll','play','Reproducir')+I('mix','shuffle','Mezclar')+I('downloadList','download','Descargar lista'):''}${pl?I('pickTracks','plus','Añadir canciones'):''}</div></div>`+
 (p.busy?empty('disc','Cargando…'):p.failed?empty('link','No se pudo abrir esta colección.')+primary('retryCollection','repeat','Reintentar'):rows(a));
}
function user(){
 const top=popular(),mins=Math.floor(top.reduce((a,t)=>a+t.seconds,0)/60);
 return head('Perfil',I('rename','edit','Editar nombre'))+`<div class="profile"><button class="avatar" data-do="rename">${esc(trimmedName()[0].toUpperCase())}</button>${title(trimmedName(),'Perfil local · NyxBox')}</div>
 <div class="rec"><span class="eyebrow">Tu actividad</span><div class="stats"><span><b>${mins}</b><small>minutos</small></span><span><b>${top.length}</b><small>canciones</small></span><span><b>${db.likes.length}</b><small>favoritas</small></span></div>${action('stats','bars','Ver estadísticas')}</div>`+
 section('Preferencias')+action('looks','star','Apariencia','','Colores, portada y movimiento',true)+action('eq','eq','Sonido','','Ecualizador y efectos',true)+
 action('playback','headphones','Reproducción','','Velocidad, calidad y temporizador',true)+action('source','link','Fuentes','',providers[db.src],true)+
 action('data','library','Datos y almacenamiento','','Copias de seguridad y descargas',true)+action('about','moon','Acerca de NyxBox','','Versión 1.0.0',true);
}
function welcome(){
 $('footer').hidden=true;
 main.innerHTML=`<div class="splash"><div class="line brand">${logo}NyxBox</div>${artwork({art:0},true,'artwork')}<h1>Tu música,<br>a tu ritmo.</h1><p>Elige un nombre para tu perfil. Puedes cambiarlo después. Tu biblioteca se guarda en este dispositivo.</p><label class="field">${icon('user')}<input id="nick" maxlength="28" placeholder="Tu nombre (opcional)" enterkeyhint="done"></label>${primary('begin','arrow','Empezar a escuchar')}</div>`;
}
const nav={home:'Inicio',search:'Buscar',library:'Biblioteca',user:'Perfil'};
function draw(reset=false){
 apply();if(!db.started)return welcome();
 $('footer').hidden=false;
 const y=reset?0:main.scrollTop;
 const scrolls=$$('.rail,.choices').map(el=>el.scrollLeft);
 main.innerHTML=page()?detail(page()):({home,search:searchView,library:libraryView,user})[tab]();
 main.scrollTop=y;
 if(!reset)$$('.rail,.choices').forEach((el,i)=>el.scrollLeft=scrolls[i]||0);
 const heroes=$('.heroes');
 if(heroes)heroes.onscroll=()=>$$('.dots span').forEach((el,i)=>el.classList.toggle('on',Math.round(heroes.scrollLeft/(heroes.firstElementChild.offsetWidth+10))===i));
 $('nav').innerHTML=Object.entries(nav).map(([key,label])=>B('tab',icon(key,false,23)+label,'navitem'+(key===tab?' active':''),key)).join('');
 drawMini();
}
function navigate(key){
 const again=tab===key;
 stack=[];tab=key;take=60;hidePlayer();close();draw(true);
 if(key==='user')send('stats');
 if(key==='search' && again && !q)$('#query').focus();
}
function push(p){
 p.scroll=main.scrollTop;stack.push(p);take=60;hidePlayer();close();draw(true);
}
function goBack(){
 if(dialog){close();return true}
 if(!player.hidden){hidePlayer();return true}
 if(stack.length){const p=stack.pop();draw(true);main.scrollTop=p.scroll;return true}
 if(tab!=='home'){navigate('home');return true}
 return false;
}
window.backNyx=goBack;

function start(a,index=0){
 const t=a[index];if(!t)return;
 if(t.kind!=='song')return remote(t);
 const list=songs(a),i=list.indexOf(t);
 send('start',{queue:list,i});close();
}
function remote(t){
 const p={name:t.title,cover:t,tracks:[],busy:true,token:++token};
 push(p);send('collection',{id:t.id,artist:t.kind==='artist',token:p.token});
}
function drawMini(){
 const t=current();
 if(!t){mini.innerHTML='';hidePlayer();return}
 mini.innerHTML=`<div class="miniContent">${B('player',artwork(t)+title(t.title,state.waiting?'Cargando…':state.error?'Toca para reintentar':t.artist),'line grow')}
 ${I('likeNow','heart','Favorito','',fav(t),21)+I('toggle',state.play?'pause':'play','Reproducir o pausar')+I('next','next','Siguiente')}</div><div id="miniBar"></div>`;
 progress();
}
function hidePlayer(){player.hidden=true;player.innerHTML='';videoBox()}
function videoBox(){
 const box=$('#cover.video');
 if(!box||dialog||player.hidden){send('texture',{w:0});return}
 const rect=box.getBoundingClientRect(),d=devicePixelRatio;
 send('texture',{x:Math.round(rect.x*d),y:Math.round(rect.y*d),w:Math.round(rect.width*d),h:Math.round(rect.height*d)});
}
window.addEventListener('resize',videoBox);player.onscroll=videoBox;
function transport(){
 return I('shuffle','shuffle','Aleatorio','',state.shuffle)+I('prev','prev','Anterior','',false,29)+
 B('toggle',icon(state.play?'pause':'play',true,32),'icon playBtn','','Reproducir o pausar')+I('next','next','Siguiente','',false,29)+
 B('repeat',icon('repeat')+(state.repeat===1?'<sup>1</sup>':''),'icon'+(state.repeat?' active':''),'','Modo de repetición');
}
function full(){
 const t=current();if(!t)return;
 player.hidden=false;
 player.innerHTML=(db.dynamic && db.blur?artwork(t,false,'ambient'):'')+`<div class="playerBody">
 <div class="top">${I('minimize','down','Minimizar')}<div class="grow"><span class="eyebrow">Reproduciendo</span><small>${esc(t.source)}</small></div>${I('nowMenu','more','Opciones')}</div>
 <div id="cover" class="${state.video?'video':db.style}${state.playing?' running':''}">${artwork(t)}</div>
 <div class="playerInfo"><div class="line"><div class="grow"><div class="trackTitle cut">${esc(t.title)}</div>${B('artist',esc(t.artist),'artist cut')}</div>${I('likeNow','heart','Favorito','',fav(t),27)}</div>
 <div><input id="seek" aria-label="Posición" type="range" min="0" max="1000" step="1" value="0">
 <div class="meta"><span id="pos"></span>${B('info',esc(state.error?'Reintentar':state.waiting?'Cargando…':state.format||t.source),'capsule')}<span id="duration"></span></div></div>
 <div class="transport">${transport()}</div></div>
 <div class="dock">${[['lyrics','lyrics','Letra'],['queue','queue','Cola'],['eq','eq','Sonido'],['sleep','moon','Reloj'],['looks','disc','Estilo']].map(([cmd,k,s])=>B(cmd,icon(k)+s)).join('')}</div></div>`;
 progress();requestAnimationFrame(videoBox);
}
function progress(){
 const d=state.dur||current()?.duration*1000||0,ratio=d?Math.min(1,state.ms/d):0;
 if($('#miniBar'))$('#miniBar').style.width=(ratio*94)+'%';
 if($('#seek')&&!rangeHeld){
   const el=$('#seek');el.value=Math.round(ratio*1000);el.style.setProperty('--progress',ratio*100+'%');
   $('#pos').textContent=time(state.ms/1000);$('#duration').textContent=time(d/1000);
 }
 if(dialog==='lyrics')syncLyrics();
}
function letterLines(text){
 const a=[];
 for(const line of text.split(/\r?\n/)){
  const re=/\[(\d+):(\d+(?:[.:]\d+)?)\]/g;
  const content=line.replace(re,'').trim();
  for(const m of line.matchAll(re))if(content)a.push({s:+m[1]*60+Number(m[2].replace(':','.')),text:content});
 }
 return a.sort((a,b)=>a.s-b.s);
}
function lyrics(){
 const t=current();if(!t)return;
 let text=db.lyrics[t.id],offset=db.offset[t.id]||0;
 if(text==null && t.id.startsWith('demo:'))text='Pieza instrumental · '+t.album;
 if(text==null && lyricBusy!==t.id){lyricBusy=t.id;send('lyrics',t)}
 let lines=letterLines(text||'');
 lastLine=-1;offsetScroll=0;
 show('lyrics','Letra',`<div class="line">${title(t.title,t.artist)}${I('pickLrc','upload','Importar LRC')+I('reloadLyrics','repeat','Volver a buscar')}</div>
 <div id="lyricPane">${lines.length?lines.map(l=>B('line',esc(l.text),'lyric',l.s)).join(''):
 '<p class="lyric active">'+esc(text??'Buscando la letra…')+'</p>'}</div>
 <div class="meta">${choice('offset','− 0,5 s','-0.5',false)}<span>${offset.toFixed(1)} s</span>${choice('offset','+ 0,5 s','0.5',false)}</div>`);
 $('#lyricPane').ontouchstart=()=>offsetScroll=Date.now()+3500;
 syncLyrics();
}
function syncLyrics(){
 let lines=$$('#lyricPane button');if(!lines.length)return;
 const pos=state.ms/1000+(db.offset[current()?.id]||0);
 let idx=-1;
 for(let i=0;i<lines.length;i++)if(+lines[i].dataset.a<=pos)idx=i;
 if(idx===lastLine)return;
 lastLine=idx;lines.forEach((el,i)=>el.classList.toggle('active',i===idx));
 if(lines[idx]&&Date.now()>offsetScroll)$('#lyricPane').scrollTop+=lines[idx].getBoundingClientRect().top-$('#lyricPane').getBoundingClientRect().top-$('#lyricPane').clientHeight*.33;
}
function show(key,name,html){
 const y=dialog===key?sheet.scrollTop:0;
 dialog=key;shade.hidden=false;
 sheet.innerHTML=`<header><h2 class="grow cut">${esc(name)}</h2>${I('close','close','Cerrar')}</header>`+html;
 sheet.scrollTop=y;videoBox();
}
function close(){if(dialog==='matching')csvProgress--;dialog='';shade.hidden=true;sheet.innerHTML='';videoBox()}
function menu(t){
 if(!t)return;modalSong=t;
 const online=t.id.startsWith('https://'),saved=library.some(s=>s.id===t.id);
 show('menu',t.title,`<div class="line">${artwork(t,false,'square')+title(t.artist,t.source)}</div>`+
 action('like','heart',fav(t)?'Quitar de favoritos':'Añadir a favoritos')+action('toList','list','Añadir a una lista')+
 action('enqueue','next','Reproducir después','next')+action('enqueue','queue','Añadir al final')+
 action('viewArtist','user','Ver artista')+action('radio','disc','Radio de la canción')+
 (online&&!saved?action('download','download','Descargar para escuchar sin conexión'):'')+
 (online&&t.id===current()?.id&&t.source==='YouTube'?action('video','video',state.video?'Volver al audio':'Ver vídeo'):'')+
 action('platforms','link','Otras plataformas')+action('share','share','Compartir')+
 (page()?.pl!==undefined?action('detach','close','Quitar de esta lista'):'')+
 (saved?action('forget','trash',online?'Borrar descarga':'Quitar de la biblioteca'):''));
}
function toggleLike(t){
 if(!t)return;
 if(fav(t))db.likes=db.likes.filter(s=>s.id!==t.id);else db.likes.unshift(t);
 save();draw();if(!player.hidden)full();
 toast(fav(t)?'Guardada en Favoritos':'Quitada de Favoritos');
}
function queueView(){show('queue','A continuación',`<div class="buttons">${choice('trim','Vaciar cola','',false)+choice('saveQueue','Guardar lista','',false)}</div>`+queue.map((t,i)=>row(t,i,'queue')).join(''))}
function looks(){
 show('looks','Apariencia',section('Color de acento')+`<div class="buttons">${['#c8adff','#ff9db4','#9acbff','#98edd7','#ffc779','#e1e2eb'].map(c=>B('theme',db.theme===c?'✓':'','dotColor',c,c).replace('class="dotColor"',`class="dotColor" style="background:${c}"`)).join('')}</div>`+
 section('Reproductor')+`<div class="buttons">${Object.entries({classic:'Estudio',vinyl:'Vinilo',poster:'Póster'}).map(([k,v])=>choice('style',v,k,db.style===k)).join('')}</div>`+
 [['dynamic','Fondo de la portada'],['blur','Desenfoque'],['motion','Animaciones']].map(([k,v])=>action('pref',db[k]?'check':'close',v,k,db[k]?'Activado':'Desactivado')).join(''));
}
const presets={Plano:[0,0,0,0,0],Graves:[6,4,0,1,2],Voces:[-2,1,4,3,0],Rock:[5,2,-1,3,5],Suave:[2,1,0,-1,-3]};
function sound(){
 const fx=db.fx;
 const slider=(s,key,v,min,max,unit)=>`<label><div class="meta"><b>${s}</b><span id="v${key}">${v}${unit}</span></div><input type="range" data-eq="${key}" aria-label="${s}" min="${min}" max="${max}" value="${v}" style="--progress:${100*(v-min)/(max-min)}%"></label>`;
 show('eq','Sonido',action('fxOn','eq',fx.on?'Efectos activados':'Efectos desactivados')+
 `<div class="choices">${Object.keys(presets).map(s=>choice('preset',s,s,false)).join('')}</div>`+
 fx.bands.map((v,i)=>slider(['60 Hz','230 Hz','910 Hz','3,6 kHz','14 kHz'][i],i,v,-12,12,' dB')).join('')+
 slider('Refuerzo de graves','bass',fx.bass,0,1000,'')+slider('Espacio estéreo','space',fx.space,0,1000,'')+
 '<p class="sub">Bandas aproximadas. Los efectos dependen del dispositivo y de la salida de audio.</p>'+action('output','headphones','Salida de audio'));
}
function playback(){
 show('playback','Reproducción',section('Velocidad')+`<div class="buttons">${[.75,1,1.25,1.5,2].map(v=>choice('speed',v+'×',v,state.speed===v)).join('')}</div>`+
 action('low','headphones','Calidad de audio','',state.low?'Ahorro de datos':'Mejor calidad disponible')+action('sleep','moon','Temporizador')+action('output','tune','Ajustes de sonido de Android'));
}
function timer(){
 const remaining=state.sleep===-1?'Al terminar la canción':state.sleep>Date.now()?Math.ceil((state.sleep-Date.now())/60000)+' min restantes':'Desactivado';
 show('sleep','Temporizador','<p class="sub">'+remaining+'</p>'+[15,30,45,60,-1,0].map(v=>action('setSleep',v?'clock':'close',v===-1?'Al terminar la canción':v===0?'Desactivar':v+' minutos',v)).join(''));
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
 show(cmd,heading,`<label class="field"><input id="name" maxlength="60" placeholder="Nombre" value="${esc(value)}"></label>`+primary('confirmName','check','Guardar'));$('#name').focus();
}
function addTo(i,tracks){
 const p=db.lists[i];p.tracks=uniq([...p.tracks,...tracks]);save();close();draw();toast('Guardado en '+p.name);
}
function pickList(tracks){
 batch=songs(tracks);if(!batch.length)return toast('No hay canciones para guardar');
 show('toList','Guardar en una lista',action('fromBatch','plus','Crear lista')+db.lists.map((p,i)=>action('attach','list',p.name,i,p.tracks.length+' canciones')).join(''));
}
function download(tracks){
 batch=tracks.filter(t=>t.id.startsWith('https://')&&!library.some(s=>s.id===t.id));
 if(!batch.length)return toast('No hay canciones nuevas para descargar');
 show('rights','Guardar sin conexión',`<p class="sub">Guarda solo música que tengas autorización para descargar. Se guardarán hasta ${batch.length} pistas en el almacenamiento privado de NyxBox. Mantén la app abierta hasta que terminen.</p><br>`+primary('confirmDownload','download','Descargar'));
}
function dataView(){
 let size=library.reduce((s,t)=>s+(t.bytes||0),0);
 show('data','Biblioteca y datos',action('list','download','Descargas','offline',(size/1048576).toFixed(1)+' MB')+action('export','upload','Exportar copia JSON')+action('restore','download','Importar copia JSON')+action('clearHistory','trash','Borrar historial reciente')+'<p class="sub">La copia incluye listas, favoritos, letras y preferencias. Los audios y permisos de archivos se gestionan en el dispositivo.</p>');
}
function restore(doc){
 try{
  const r=JSON.parse(doc.text);
  if(r.format!=='nyxbox-1'||!Array.isArray(r.data.lists)||!Array.isArray(r.data.likes))throw Error();
  const valid=t=>typeof t?.id==='string'&&typeof t.title==='string'&&t.kind==='song'&&/^(https:\/\/|content:\/\/|demo:[012]$)/.test(t.id);
  const playlists=r.data.lists.filter(p=>typeof p.name==='string'&&Array.isArray(p.tracks)).map(p=>({name:p.name.slice(0,60),tracks:p.tracks.filter(valid)}));
  db.lists.push(...playlists);db.likes=uniq([...db.likes,...r.data.likes.filter(valid)]);
  for(const [id,l] of Object.entries(r.data.lyrics||{}))if(typeof l==='string'&&id.includes(':'))db.lyrics[id]=l;
  if(/^#[a-f0-9]{6}$/i.test(r.data.theme))db.theme=r.data.theme;
  if(['classic','vinyl','poster'].includes(r.data.style))db.style=r.data.style;
  for(let k of ['dynamic','motion','blur'])if(typeof r.data[k]==='boolean')db[k]=r.data[k];
  if(Object.prototype.hasOwnProperty.call(providers,r.data.src))db.src=r.data.src;
  save();close();navigate('library');toast('Copia combinada con tu biblioteca');
 }catch{toast('Selecciona una copia JSON de NyxBox')}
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
 (csvMissing.length?action('csvMatch','search','Buscar coincidencias en línea','','Se enviarán los títulos y artistas a '+providers[db.src==='local'?'yt':db.src]):'')+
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
const commands={
 loadCsv(){send('pick',{type:5})},
 csvSave(){batch=uniq(csvFound);askName('newList','Guardar lista',csvName)},
 csvDrop(i){csvFound.splice(+i,1);csvReport()},
 csvMatch(){csvTodo=csvMissing.slice(0,50);dialog='matching';csvStep()},
 cancelCsv(){csvProgress--;csvReport()},
 begin(){db.name=$('#nick').value.trim();db.started=true;save();draw(true)},
 tab:navigate,back:goBack,close,player:full,minimize:hidePlayer,looks,eq:sound,playback,source,sleep:timer,lyrics,queue:queueView,data:dataView,
 feature(id){const a=uniq([...db.history,...demos]);start(a,a.findIndex(t=>t.id===id))},
 history:i=>start(db.history,+i),likes:i=>start(db.likes,+i),demos:i=>start(demos,+i),
 row:i=>start(visibleTracks,+i),menu:i=>menu(visibleTracks[+i]),nowMenu:()=>menu(current()),
 playAll:()=>start(songs(visibleTracks)),random(){const a=uniq([...all(),...db.history]);start(a,Math.floor(Math.random()*a.length))},
 mix(){if(!state.shuffle)send('shuffle');let a=songs(visibleTracks);start(a,Math.floor(Math.random()*a.length))},
 more(){take+=80;draw()},filter(v){filter=v;take=60;draw()},
 group(name){const k=filter==='artists'?'artist':'album';push({name,tracks:all().filter(t=>t[k]===name)})},
 list:key=>push({key,name:names[key]}),playlist:i=>push({pl:+i}),
 genre(value){if(db.src==='local')db.src='yt';kind='song';q=value;navigate('search');$('#query').blur();searchNow(value)},
 localSearch(){q='';db.src='local';navigate('search');$('#query').focus()},
 submit(){searchNow($('#query').value);$('#query').blur()},
 provider(v){db.src=v;kind='song';save();close();draw();if(q)searchNow()},
 kind(v){kind=v;searchNow()},
 retryCollection(){let p=page();p.failed=false;p.busy=true;p.token=++token;draw();send('collection',{token,id:p.cover.id,artist:p.cover.kind==='artist'})},
 like(){close();toggleLike(modalSong)},likeNow(){toggleLike(current())},
 toList:()=>pickList([modalSong]),saveAll:()=>pickList(visibleTracks),saveQueue:()=>pickList(queue),
 add(){show('add','Añadir a Biblioteca',action('pickAudio','music','Archivos de audio del teléfono')+action('newList','plus','Crear lista')+action('importList','link','Importar lista')+action('restore','download','Recuperar copia de seguridad'))},
 importList(){show('importList','Importar lista',`<p class="sub">Pega el enlace público de una lista de YouTube, SoundCloud o Bandcamp. Al ver los resultados, toca Guardar lista.</p><br><label class="field"><input type="url" id="url" placeholder="https://…"></label>`+primary('openList','link','Buscar canciones')+action('loadCsv','list','Importar archivo CSV','','Listas exportadas con título y artista')+action('restore','download','Importar JSON de NyxBox'))},
 openList(){const s=$('#url').value.trim();if(!/^https:\/\/([\w.-]+\.)?(youtube\.com|youtu\.be|soundcloud\.com|bandcamp\.com)\//.test(s))return toast('Usa un enlace público compatible');commands.genre(s)},
 pickAudio(){close();filter='local';navigate('library');send('pick',{type:1})},
 pickLrc(){send('pick',{type:2,id:current().id})},
 reloadLyrics(){delete db.lyrics[current().id];lyricBusy='';lyrics()},
 restore(){send('pick',{type:3})},
 export(){const {likes,lists,lyrics,theme,style,dynamic,motion,blur,src}=db;send('export',{data:JSON.stringify({format:'nyxbox-1',data:{likes,lists,lyrics,theme,style,dynamic,motion,blur,src}})})},
 clearHistory(){db.history=[];db.searches=[];save();close();draw();toast('Historial borrado')},
 rename:()=>askName('rename','Nombre de perfil',db.name),newList(){batch=[];askName('newList','Nueva lista')},fromBatch(){askName('newList','Nueva lista')},
 attach:i=>addTo(+i,batch),
 confirmName(){
  const s=$('#name').value.trim();if(!s)return toast('Escribe un nombre');
  if(dialog==='newList'){db.lists.push({name:s,tracks:uniq(batch)});batch=[];close();save();push({pl:db.lists.length-1});return}
  if(dialog==='rename')db.name=s;else if(dialog==='renameList')db.lists[page().pl].name=s;
  save();close();draw();
 },
 editList(){show('edit','Opciones de lista',action('renameList','edit','Cambiar nombre')+action('pickTracks','plus','Añadir canciones')+action('downloadList','download','Descargar todas')+action('deleteList','trash','Eliminar lista'))},
 renameList(){askName('renameList','Cambiar nombre',db.lists[page().pl].name)},
 deleteList(){show('delete','¿Eliminar esta lista?',primary('confirmDelete','trash','Eliminar lista'))},
 confirmDelete(){db.lists.splice(page().pl,1);save();close();stack.pop();navigate('library')},
 pickTracks(){const p=db.lists[page().pl];batch=all().filter(t=>!p.tracks.some(s=>s.id===t.id));show('tracks','Añadir canciones',batch.map((t,i)=>action('pickOne','plus',t.title,i,t.artist)).join('')||empty('music','Puedes añadir más desde el buscador.'))},
 pickOne(i){addTo(page().pl,[batch[+i]]);commands.pickTracks()},
 detach(){const p=db.lists[page().pl];p.tracks=p.tracks.filter(t=>t.id!==modalSong.id);save();close();draw()},
 enqueue(v){send('enqueue',{song:modalSong,next:v==='next'});close();toast('Añadida a la cola')},
 skip:i=>send('skip',{i:+i}),raise:i=>send('move',{i:+i,to:+i-1}),lower:i=>send('move',{i:+i,to:+i+1}),remove:i=>send('remove',{i:+i}),trim:()=>send('clear'),
 artist(){modalSong=current();commands.viewArtist()},
 viewArtist(){const t=modalSong;close();hidePlayer();if(t.artistUrl)remote({id:t.artistUrl,kind:'artist',title:t.artist,cover:t.cover});else if(!t.id.startsWith('https:'))push({name:t.artist,tracks:all().filter(s=>s.artist===t.artist)});else commands.genre(t.artist)},
 radio(){const t=modalSong;commands.genre(t.artist+' '+t.title+' mix')},
 share(){let t=modalSong;send('share',{text:t.title+' — '+t.artist+(t.id.startsWith('https:')?'\n'+t.id:'')})},
 platforms(){show('platforms','Abrir en otra app',action('platform','link','YouTube Music','https://music.youtube.com/search?q=')+action('platform','link','Spotify','https://open.spotify.com/search/')+action('platform','link','Apple Music','https://music.apple.com/ec/search?term='))},
 platform(base){send('open',{url:base+encodeURIComponent(modalSong.title+' '+modalSong.artist)})},
 download:()=>download([modalSong]),downloadList:()=>download(visibleTracks),
 confirmDownload(){batch.forEach(song=>send('download',{song}));toast('Descargas en cola · '+batch.length);batch=[];close()},
 forget(){show('forget','¿Quitar de este dispositivo?',primary('confirmForget','trash','Quitar de NyxBox'))},
 confirmForget(){send('forget',{id:modalSong.id});close()},
 video(){close();send('video');full()},
 line:s=>send('seek',{ms:Math.max(0,(+s-(db.offset[current().id]||0))*1000)}),
 offset(s){const id=current().id;db.offset[id]=(db.offset[id]||0)+Number(s);save();lyrics()},
 info(){
  if(state.error)return send('toggle');
  let t=current();show('info','Información del audio',`<div class="panel">${esc(t.title)}<br><small>${esc(t.artist)}</small></div><p>${esc(t.source)} · ${esc(state.format||'Audio')} ${state.rate>0?' · '+Math.round(state.rate/1000)+' kbps':''} ${state.hz>0?' · '+(state.hz/1000)+' kHz':''}</p>`+action('playback','tune','Reproducción')+action('output','headphones','Salida de audio'));
 },
 theme(v){db.theme=v;save();apply();looks()},style(v){db.style=v;save();if(!player.hidden)full();looks()},
 pref(k){db[k]=!db[k];save();apply();if(!player.hidden)full();looks()},
 fxOn(){db.fx.on=!db.fx.on;save();send('eq',db.fx);sound()},
 preset(k){db.fx.bands=[...presets[k]];db.fx.on=true;save();send('eq',db.fx);sound()},
 speed(v){state.speed=+v;send('speed',{value:+v});playback()},
 low(){state.low=!state.low;send('low');playback();toast('Se aplicará al cargar otra canción')},
 setSleep(v){send('sleep',{i:+v});close();toast(+v?'Temporizador activado':'Temporizador desactivado')},
 stats(){send('stats');statistics()},period:statistics,
 about(){show('about','NyxBox 1.0.0','<p class="sub">Reproductor independiente para Android. Música de prueba y arte generados en el dispositivo. Usa AndroidX Media3, NewPipe Extractor y LRCLIB. La disponibilidad del catálogo depende de cada servicio.</p>'+action('repo','link','Código y créditos en GitHub'))},
 repo:()=>send('open',{url:'https://github.com/Box-Hibi/NyxBox'})
};
document.addEventListener('click',e=>{
 if(e.target===shade)return close();
 const btn=e.target.closest('button');if(!btn)return;
 const cmd=btn.dataset.do;
 if(['toggle','next','prev','shuffle','repeat','output'].includes(cmd))send(cmd);
 else if(commands[cmd])commands[cmd](btn.dataset.a);
});
document.addEventListener('input',e=>{
 const el=e.target;
 if(el.id==='seek'){
  rangeHeld=true;el.style.setProperty('--progress',el.value/10+'%');
  $('#pos').textContent=time((state.dur||current().duration*1000)*el.value/1000000);
 }
 if(el.id==='query'){clearTimeout(searchTimer);searchTimer=setTimeout(()=>searchNow(el.value,false),420)}
 if(el.dataset.eq!=null){
  const k=el.dataset.eq;if(isNaN(+k))db.fx[k]=+el.value;else db.fx.bands[k]=+el.value;
  $('#v'+k).textContent=el.value+(isNaN(+k)?'':' dB');
  el.style.setProperty('--progress',100*(el.value-el.min)/(el.max-el.min)+'%');
  db.fx.on=true;send('eq',db.fx);
 }
});
document.addEventListener('change',e=>{
 if(e.target.id==='seek'){rangeHeld=false;send('seek',{ms:Math.round((state.dur||current().duration*1000)*e.target.value/1000)})}
 if(e.target.dataset.eq!=null){save();sound()}
});
document.addEventListener('keydown',e=>{
 if(e.key==='Escape')goBack();
 if(e.key!=='Enter')return;
 const key={nick:'begin',name:'confirmName',query:'submit',url:'openList'}[e.target.id];
 if(key)commands[key]();
});
let touch,press;
document.addEventListener('touchstart',e=>{
 const el=e.target.closest('#cover,#mini,#player,#sheet');
 if(!el || e.target.closest('input,button.icon') || e.touches.length!==1)return;
 const p=e.touches[0];touch={x:p.clientX,y:p.clientY,id:el.id};
 if(el.id==='cover')press=setTimeout(()=>{touch=null;looks()},620);
},{passive:true});
document.addEventListener('touchmove',e=>{
 if(touch && Math.hypot(e.touches[0].clientX-touch.x,e.touches[0].clientY-touch.y)>10)clearTimeout(press);
},{passive:true});
document.addEventListener('touchcancel',()=>{touch=null;clearTimeout(press);rangeHeld=false});
document.addEventListener('touchend',e=>{
 clearTimeout(press);if(!touch)return;
 const p=e.changedTouches[0],dx=p.clientX-touch.x,dy=p.clientY-touch.y,id=touch.id;touch=null;
 if(Math.abs(dx)>55 && Math.abs(dx)>Math.abs(dy) && ['cover','mini'].includes(id))send(dx<0?'next':'prev');
 else if(dy>70 && Math.abs(dx)<dy && (id==='player'||id==='cover') && player.scrollTop<2)hidePlayer();
 else if(dy>85 && id==='sheet' && sheet.scrollTop===0 && !e.target.closest('#lyricPane'))close();
 else if(dy<-50 && id==='mini')full();else if(dy<-70 && id==='cover')queueView();
},{passive:true});
function receive(name,v){
 if(name==='ready'){connected=true;return}
 if(name==='toast')return toast(v);
 if(name==='stats'){stats=v;if(tab==='user'&&!page())draw();if(dialog==='stats')statistics();return}
 if(name==='library'){library=v;if(tab==='library'||page()||tab==='home')draw();return}
 if(name==='state'){
  const before=current()?.id,old=state;
  state=v;if(v.queue)queue=v.queue;
  const t=current(),changed=t?.id!==before;
  if(changed && t && (state.play||state.playing)){
   db.history=uniq([t,...db.history]).slice(0,100);save();
  }
  if(t && state.playing && db.history[0]?.id!==t.id){db.history=uniq([t,...db.history]).slice(0,100);save()}
  if(!t && dialog==='queue')close();
  if(changed||v.queue||['play','playing','repeat','shuffle','waiting','video','format','error'].some(k=>old[k]!==state[k])){
   drawMini();
   if(!player.hidden && t)full();
   if(dialog==='queue')queueView();
   if(dialog==='lyrics'&&changed){if(t)lyrics();else close()}
   if(changed)$$('[data-track]').forEach(el=>el.classList.toggle('current',el.dataset.track===t?.id));
  }
  progress();return;
 }
 if(name==='search' && v.token===csvProgress && dialog==='matching'){
  const needle=csvTodo.shift(),candidate=songs(v.data||[]).find(t=>clean(needle).includes(clean(t.title)));
  if(candidate){csvFound.push(candidate);csvMissing.splice(csvMissing.indexOf(needle),1)}
  if(v.error){csvReport();toast('No se pudo consultar el catálogo. Conservé las coincidencias.');return}
  setTimeout(csvStep,400);return;
 }
 if(name==='search' && v.token===token){busy=false;failed=!!v.error;results=v.data||[];refreshResults()}
 if(name==='collection'){
  let p=stack.find(p=>p.token===v.token);if(!p)return;
  p.busy=false;p.tracks=v.data||[];p.failed=!!v.error;if(p===page())draw();
 }
 if(name==='lyrics'){
  if(lyricBusy!==v.id)return;lyricBusy='';
  db.lyrics[v.id]=v.data||'No hay letra disponible. Puedes importar un archivo LRC.';
  if(v.data)save();if(dialog==='lyrics'&&current()?.id===v.id)lyrics();
 }
 if(name==='lrc'){lyricBusy='';db.lyrics[v.id]=v.text;save();if(dialog==='lyrics')lyrics()}
 if(name==='import')restore(v);
 if(name==='csv')readCsv(v.text);
}
window.receive=receive;
draw();send('ready');
