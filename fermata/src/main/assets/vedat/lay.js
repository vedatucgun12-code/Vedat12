/* Vedat: "Arabadaki ana sayfa". The user's own arrangement of the home screen, for the car and for the
   phone separately. Nothing changes until an arrangement is saved; without one the usual home is shown.
   The player buttons of the usual home do the playing, drive.js draws the dials from the real GPS and
   sensor data, VedatMap.java shows the map. */
/* loaded before the page's script (a bridge call there stops the parser), started by it */
window.layInit=function(){
var TOP=36,HZ=1000;
/* id, name, smallest and first size in screen pixels, needs GPS or sensors */
var PARTS={dial:['Kadran alanı',150,110,300,200,1],keys:['Oynatma tuşları',200,56,330,90],cards:['Alt kartlar',240,56,520,90],
 mini:['Mini oynatıcı',200,60,300,80],speedo:['Kadran',100,100,180,180,1],wind:['Rüzgâr',150,80,260,140,1],
 queue:['Sıradakiler',150,100,220,200],rain:['Yağmurlu cam',130,90,220,150,1],map:['Harita',160,110,380,230,1],
 spd:['Hız',80,60,140,100,1],acc:['İvme',110,100,150,150,1]};
var CARDS=[['#music','Müzik','music'],['#videos','Video','video'],['#youtube','YouTube','youtube'],['#tv','TV','tv'],['#radio','Radyo','radio'],['#map','Harita','navmap'],['#dials','Kadranlar','dials'],['https://www.google.com','Web','web'],['#settings','Ayarlar','settings']];
/* the home screen card, or other drawing of the app, that stands for each part */
var ICONS={dial:'dials',mini:'music',cards:'▦',keys:'play',speedo:'kadran',wind:'waves',queue:'♫',rain:'weather',map:'navmap',spd:'88',acc:'g'};
function $(i){return document.getElementById(i)}
function el(tag,cls,html){var e=document.createElement(tag);if(cls)e.className=cls;if(html)e.innerHTML=html;return e}
function key(dev){return 'lay.'+dev}
/* what is stored is checked: a damaged entry shows the usual home */
function read(dev){var d=load(key(dev),null);if(!d||!d.items||!(d.cols>0)||!(d.rows>0))return null;
 for(var i in d.items){var r=d.items[i];if(!PARTS[i]||!r||r.length!==4||!r.every(function(n){return n>=0&&n<=48}))return null}
 return Object.keys(d.items).length?d:null}
var known=false;
function car(){return document.body.classList.contains('car')}
function portraitSize(){return[Math.min(screen.width,innerWidth,innerHeight)||innerWidth,Math.max(innerWidth,innerHeight)]}
function sizeOf(dev){if(dev==='car')return load('carsize',null)||[800,420];return car()?[412,800]:portraitSize()}
function needsDock(d){return!d.items.keys&&!d.items.mini}
function dockHeight(){var h=$('dock').getBoundingClientRect().height;return h>30?Math.round(h)+16:100}
/* the room for the parts, in screen pixels */
function area(d,size,dockH){return{x:6,y:TOP,w:size[0]-12,h:size[1]-TOP-6-(needsDock(d)?dockH:0)}}
function box(d,a,id){if(id==='map'&&d.full)return{l:a.x,t:a.y,w:a.w,h:a.h};
 var r=d.items[id],cw=a.w/d.cols,ch=a.h/d.rows;return{l:a.x+r[0]*cw+2,t:a.y+r[1]*ch+2,w:r[2]*cw-4,h:r[3]*ch-4}}

/* ---- icons: copies of the drawings the app already has, the originals stay as they are ---- */
/* their gradients are copied too: those of a hidden home screen are not painted */
function ownIds(svg){return svg.replace(/(id="|url\(#|url\(&quot;#|href="#)/g,'$1lay-')}
function defs(){
 if($('layicons'))return;var first=document.querySelector('.card svg.pic [fill^="url"]'),src=$('gA');
 if(!first||!src)return;var holder=el('div','',ownIds(src.closest('svg').outerHTML));holder.firstChild.id='layicons';document.documentElement.appendChild(holder.firstChild)}
function icon(name){
 var i=el('i','lico');i.setAttribute('aria-hidden','true');
 var card=document.querySelector('.card[data-id="'+name+'"] svg');
 if(card){defs();i.innerHTML=ownIds(card.outerHTML)}
 else if(name==='play')i.innerHTML=document.querySelector('#dock [data-cmd=prev]').innerHTML.replace(/<path[^>]*>/,'<path d="M8 5.5v13L19 12z"/>');
 else if(name==='waves')i.innerHTML=waves();
 else if((name==='kadran'||name==='g')&&window.vedatPaint){var c=document.createElement('canvas');c.width=c.height=120;vedatPaint(c.getContext('2d',{willReadFrequently:true}),name,120,120);i.appendChild(c)}
 else i.textContent=name;
 return i}

/* ---- the parts ---- */
function make(id,edit){
 var it=el('div','litem');it.dataset.id=id;var body;
 if(id==='mini'){body=el('a','lmini','<i></i><span><b></b><small></small></span>');body.href='#music'}
 else if(id==='keys'){body=el('div','lkeys');[['.shuf',''],['[data-cmd=prev]',''],['[data-cmd=play]','main'],['[data-cmd=next]',''],['.rept','']].forEach(function(k){
   var b=el('button',k[1]);b.dataset.q=k[0];b.setAttribute('aria-label',document.querySelector('#dock '+k[0]).getAttribute('aria-label'));
   b.onclick=function(){document.querySelector('#dock '+k[0]).click();setTimeout(tick,700)};body.appendChild(b)})}
 else if(id==='cards'){body=el('div','lcards');CARDS.forEach(function(c){var a=el('a');a.href=c[0];a.appendChild(icon(c[2]));a.appendChild(el('span')).textContent=c[1];body.appendChild(a)})}
 else if(id==='queue')body=el('div','lqueue');
 else if(id==='rain')body=el('div','lrain','<div class="stage rain">'+drops()+'<div class="num"><b class="lclk">--:--</b><span class="lkmh">--</span> km/sa</div></div>');
 else if(id==='spd')body=el('div','lspd','<b class="lkmh">--</b><small>km/sa</small>');
 else if(id==='map')body=el('div','lmap');
 else{body=document.createElement('canvas')}
 it.appendChild(body);
 if(id==='dial'||id==='speedo'||id==='wind'){if(!edit&&id==='dial')it.onclick=function(){location.hash='dials'}}
 if(PARTS[id][5]&&id!=='map')it.appendChild(el('div','lnote'));
 if(edit)it.appendChild(el('span','ltag')).textContent=PARTS[id][0];
 return it}
function clock(){var n=new Date();return('0'+n.getHours()).slice(-2)+':'+('0'+n.getMinutes()).slice(-2)}
function set(e,prop,v){if(e[prop]!==v)e[prop]=v}
/* brings one part up to date */
function fill(it,edit){
 var id=it.dataset.id,d=window.vedatData?vedatData():{};
 if(id==='mini'){var c=it.querySelector('i');var src=$('dcover').innerHTML;if(c.dataset.s!==src){c.dataset.s=src;c.innerHTML=src}
  set(it.querySelector('b'),'textContent',$('mtitle').textContent);set(it.querySelector('small'),'textContent',$('mfolder').textContent)}
 else if(id==='keys'){[].forEach.call(it.querySelectorAll('button'),function(b){var s=document.querySelector('#dock '+b.dataset.q);
   if(b.dataset.h!==s.innerHTML){b.dataset.h=s.innerHTML;b.innerHTML=s.innerHTML}
   b.classList.toggle('on',s.classList.contains('on'))});
  var narrow=it.clientWidth&&it.clientWidth<300;[].forEach.call(it.querySelectorAll('[data-q=".shuf"],[data-q=".rept"]'),function(b){b.classList.toggle('hide',!!narrow)})}
 else if(id==='queue'){var list=it.firstChild,rows=all('#queue .row'),k=rows.map(function(r){return r.textContent}).join('\n');
  if(list.dataset.k!==k){list.dataset.k=k;list.textContent='';rows.forEach(function(r){var b=el('button');b.textContent=(r.querySelector('span')||r).textContent;b.onclick=function(){r.click()};list.appendChild(b)});
   if(!rows.length)list.appendChild(el('p')).textContent='Sırada parça yok'}}
 else if(id==='rain'){var t=it.querySelector('.lclk');set(t,'textContent',clock());
  if(it.clientWidth)t.style.fontSize=Math.max(18,Math.min(42,it.clientWidth*.25,it.clientHeight*.3))+'px'}
 /* too low for two rows: one row that scrolls sideways */
 else if(id==='cards'){it.firstChild.classList.toggle('row1',it.clientHeight<100)}
 else if(id==='map'){mapFill(it,edit)}
 if(id==='rain'||id==='spd'){var v=d.kmh===null||d.kmh===undefined?'--':String(d.kmh);set(it.querySelector('.lkmh'),'textContent',v);
  if(id==='spd')it.querySelector('b').style.fontSize=Math.max(20,Math.min(it.clientHeight*.55,it.clientWidth*.36))+'px'}
 var cv=it.querySelector('canvas');
 if(cv&&window.vedatPaint){var w=it.clientWidth,h=it.clientHeight;if(!w||!h)return;var r=Math.min(2,devicePixelRatio||1);
  if(cv.width!==Math.round(w*r)||cv.height!==Math.round(h*r)){cv.width=Math.round(w*r);cv.height=Math.round(h*r)}
  var x=cv.getContext('2d');x.setTransform(r,0,0,r,0,0);x.clearRect(0,0,w,h);vedatPaint(x,id==='speedo'?'kadran':id==='wind'?'ruzgar':id==='acc'?'g':'dial',w,h)}
 var note=it.querySelector('.lnote');if(note)set(note,'textContent',edit?'':d.msg||'')}

/* ---- the home screen ---- */
var home=el('div','hide');home.id='lay';document.documentElement.appendChild(home);
var built='',gps=false,mapState='',mapAsked=false,placed=false;
function mapFill(it,edit){
 var body=it.firstChild,ok=load('mapok',false),state=edit?'edit':!ok?'ask':mapState==='ready'?'ready':mapState==='error'?'error':mapState==='unsupported'?'no':'wait';
 if(body.dataset.s===state)return;body.dataset.s=state;
 body.innerHTML=state==='edit'?'<span>Harita (araçta gerçek harita görünür)</span>':state==='ready'?'<button class="lcomp"></button><span class="lattr">OpenFreeMap © OpenMapTiles · © OpenStreetMap</span>':
  state==='ask'?'<span>Harita için önce izin verin</span><a href="#map">Haritayı aç</a>':
  '<span>'+(state==='error'?'Harita yüklenemedi · interneti kontrol edin':state==='no'?'Bu ekran haritayı çizemiyor':'Harita yükleniyor…')+'</span>';
 var c=body.querySelector('.lcomp');if(c){c.innerHTML=vedatCompass;c.onclick=function(e){e.preventDefault();e.stopPropagation();vedatTurnMap();mapOn()};vedatCompassShow()}}
var oldState=window.vedatMapState;
window.vedatMapState=function(s){if(oldState)oldState(s);if(s==='fresh')s='ready';var first=s==='ready'&&mapState!==s;mapState=s;var it=home.querySelector('[data-id=map]');if(it){mapFill(it);seeThrough()}if(first&&mapAsked)mapOn()};
function seeThrough(){document.documentElement.classList.toggle('mymap',mapAsked&&mapState==='ready'&&load('mapok',false))}
function current(){
 var h=location.hash;if(!known||(h&&h!=='#')||document.body.classList.contains('editing'))return null;
 var d=read(here);if(!d)return null;
 /* a layout is for the shape of screen it was made on */
 return(d.cols>d.rows)===(innerWidth>innerHeight)?d:null}
function place(){
 var d=current(),h=location.hash;
 if(!d){
  if(built){built='';home.textContent='';home.classList.add('hide');document.body.classList.remove('layout')}
  mapOff();return}
 var a=area(d,[innerWidth,innerHeight],dockHeight()),sig=JSON.stringify([here,d,innerWidth,innerHeight,a.h]);
 if(sig===built)return;built=sig;home.textContent='';
 var head=el('div','layhead','<span class="lclk"></span><a href="#settings" aria-label="Ayarlar">⚙</a>');home.appendChild(head);
 Object.keys(d.items).sort(function(x){return x==='map'?-1:1}).forEach(function(id){
  var it=make(id),b=box(d,a,id);it.style.cssText='left:'+b.l+'px;top:'+b.t+'px;width:'+b.w+'px;height:'+b.h+'px';
  if(id==='map'&&d.full)it.style.borderRadius='0';home.appendChild(it)});
 home.classList.remove('hide');document.body.classList.add('layout');
 /* the usual player stays under a layout that has no player of its own */
 $('dock').style.visibility='';document.body.classList.toggle('nodock',!needsDock(d))}
function mapOff(){
 if(!mapAsked)return;mapAsked=placed=false;document.documentElement.classList.remove('mymap');
 /* the map and dial screens run the map themselves */
 if(!window.driving)send('map?s=0')}
function mapOn(){
 var it=home.querySelector('[data-id=map]');
 if(!it||!load('mapok',false)){mapOff();return}
 var r=it.getBoundingClientRect(),d=vedatData();mapAsked=true;
 send('map?s=1&pan=0&vw='+innerWidth+'&r=&c='+accent.slice(1)+'&b='+[r.left,r.top,r.width,r.height].map(Math.round).join(','));
 if(d.lat!==undefined)send('cam?lat='+d.lat+'&lon='+d.lon+(d.h===null?'':'&h='+Math.round(d.h))+'&acc='+Math.round(d.acc||0)+(vedatNorth()?'&n=1':'')+'&z=16.4&t='+(vedatNorth()?30:45)+'&p=0,0,0,0&vw='+innerWidth+'&f=1'+(mapState==='ready'&&!placed?'&j=1':''));
 /* the first place is taken at once, without a flight from the last one */
 if(mapState==='ready'&&d.lat!==undefined)placed=true;
 seeThrough()}
/* the car's screen is on: it owns the GPS, a phone open beside it must not take it away */
function carBusy(){var c=load('caralive',null);return!car()&&!!c&&Date.now()-c[0]<4000}
function sensors(on){
 if(on&&!carBusy()){gps=true;send('drive?on=1')}
 else if(gps){gps=false;if(!on&&!window.driving&&!window.navigating)send('drive?on=0')}}
function tick(){
 if(document.hidden)return;
 if(car()&&known){save('caralive',[Date.now(),window.vedatData?vedatData().raw:null]);
  if(!location.hash&&innerWidth>innerHeight)save('carsize',[innerWidth,innerHeight])}
 place();editorTick();
 var need=!!ed;
 if(built){var d=current();if(d)need=Object.keys(d.items).some(function(i){return PARTS[i][5]});
  all('#lay .litem').forEach(function(i){fill(i)});
  var c=home.querySelector('.layhead .lclk');if(c)c.textContent=clock();
  mapOn()}
 sensors(need)}
var oldVedat=window.vedatState;
window.vedatState=function(o){oldVedat(o);var first=!known;known=true;if(first)tick();else if(built)all('#lay .litem').forEach(function(i){if(i.dataset.id!=='map')fill(i)})};
setInterval(tick,HZ);
/* dials move more often than once a second */
setInterval(function(){if(built&&!document.hidden)all('#lay [data-id=dial],#lay [data-id=speedo],#lay [data-id=wind],#lay [data-id=acc]').forEach(function(i){fill(i)})},200);

/* ---- the editor ---- */
var ed=null;
function cellsMin(d,a,id){return[Math.min(d.cols,Math.ceil(PARTS[id][1]/(a.w/d.cols))),Math.min(d.rows,Math.ceil(PARTS[id][2]/(a.h/d.rows)))]}
function edArea(){return area(ed.draft,ed.size,ed.size[0]>ed.size[1]?96:150)}
/* inside the screen and on nothing else; only a full screen map lies under the others */
function free(d,id,r){
 if(r[0]<0||r[1]<0||r[0]+r[2]>d.cols||r[1]+r[3]>d.rows)return false;
 if(d.full&&id==='map')return true;
 return Object.keys(d.items).every(function(o){if(o===id||(o==='map'&&d.full))return true;var q=d.items[o];
  return r[0]+r[2]<=q[0]||q[0]+q[2]<=r[0]||r[1]+r[3]<=q[1]||q[1]+q[3]<=r[1]})}
/* the first free spot, made smaller down to the part's smallest size if need be */
function spot(d,a,id){
 var m=cellsMin(d,a,id),w=Math.max(m[0],Math.min(d.cols,Math.round(PARTS[id][3]/(a.w/d.cols)))),h=Math.max(m[1],Math.min(d.rows,Math.round(PARTS[id][4]/(a.h/d.rows))));
 for(;;){for(var y=0;y<=d.rows-h;y++)for(var x=0;x<=d.cols-w;x++)if(free(d,id,[x,y,w,h]))return[x,y,w,h];
  if(w<=m[0]&&h<=m[1])return null;if(w>m[0])w--;if(h>m[1])h--}}
/* what fit before the usual player left or came back may not fit now */
function empty(dev){var l=dev==='car';return{v:1,cols:l?24:12,rows:l?12:24,full:false,items:{}}}
function starter(dev,size){
 var d=empty(dev);(dev==='car'?['mini','keys','map','cards']:['mini','keys','speedo','cards']).forEach(function(id){
  var s=spot(d,area(d,size,100),id);if(s)d.items[id]=s});return d}
function open(dev){
 var size=sizeOf(dev),d=read(dev);
 ed.dev=dev;ed.size=size;ed.sel=null;ed.dirty=false;
 ed.draft=d?JSON.parse(JSON.stringify(d)):starter(dev,size);
 say(d?'Kayıtlı düzeniniz':'Örnek düzen: "Bitti" demeden hiçbir şey değişmez');draw()}
function say(t){if($('laymsg'))$('laymsg').textContent=t}
function moving(){var c=load('caralive',null),v=c&&Date.now()-c[0]<4000?c[1]:window.vedatData?vedatData().raw:null;return v>5}
function add(id){
 var d=ed.draft;
 if(!d.items[id]){var s=spot(d,edArea(),id);
  if(!s){say('Yer yok: önce bir bileşeni küçültün veya kaldırın');return}
  d.items[id]=s}
 ed.sel=id;say(PARTS[id][0]+' seçildi');draw()}
function resize(id,w,h){
 var d=ed.draft,r=d.items[id],m=cellsMin(d,edArea(),id);
 w=Math.max(m[0],Math.min(d.cols,Math.round(w)));h=Math.max(m[1],Math.min(d.rows,Math.round(h)));
 var x=Math.min(r[0],d.cols-w),y=Math.min(r[1],d.rows-h);
 var tries=[[x,y,w,h],[x,y,w,r[3]],[x,y,r[2],h]];
 for(var i=0;i<3;i++)if(free(d,id,tries[i])){if(String(tries[i])!==String(r)){d.items[id]=tries[i];return true}return false}
 return false}
function move(id,x,y){
 var d=ed.draft,r=d.items[id];x=Math.max(0,Math.min(d.cols-r[2],Math.round(x)));y=Math.max(0,Math.min(d.rows-r[3],Math.round(y)));
 var tries=[[x,y],[x,r[1]],[r[0],y]];
 for(var i=0;i<3;i++){var t=[tries[i][0],tries[i][1],r[2],r[3]];if(free(d,id,t)){d.items[id]=t;return}}}
function full(){
 var d=ed.draft;
 if(!d.full){d.full=true;say('Harita sayfanın tamamını kaplar')}
 else{d.full=false;var r=d.items.map;
  if(!free(d,'map',r)){delete d.items.map;var s=spot(d,edArea(),'map');
   if(!s){d.items.map=r;d.full=true;say('Haritayı küçültmek için önce yer açın');draw();return}d.items.map=s}
  say('Harita kendi alanında')}
 draw()}
function remove(){var d=ed.draft;if(!ed.sel)return;delete d.items[ed.sel];if(ed.sel==='map')d.full=false;
 /* the usual player comes back under the parts and takes room: the grid keeps them clear of it */
 ed.sel=null;say('Kaldırıldı');draw()}
/* lays the preview out at the real screen's size, then shrinks it */
function positions(){
 var a=edArea(),d=ed.draft;
 all('#layed .litem').forEach(function(it){var b=box(d,a,it.dataset.id);
  it.style.left=b.l+'px';it.style.top=b.t+'px';it.style.width=b.w+'px';it.style.height=b.h+'px';
  it.classList.toggle('sel',it.dataset.id===ed.sel);fill(it,true)})}
function draw(){
 var d=ed.draft,stage=ed.stage,ids=Object.keys(d.items);
 stage.textContent='';
 var W=ed.size[0],H=ed.size[1],max=ed.root.clientWidth-24,maxH=Math.max(180,innerHeight*(W>H?.42:.46)),s=Math.min(max/W,maxH/H);
 ed.scale=s;stage.style.cssText='width:'+W+'px;height:'+H+'px;transform:scale('+s+')';
 ed.boxEl.style.width=W*s+'px';ed.boxEl.style.height=H*s+'px';
 stage.appendChild(el('div','layhead','<span>'+clock()+'</span><a>⚙</a>'));
 ids.sort(function(x){return x==='map'?-1:1}).forEach(function(id){stage.appendChild(make(id,true))});
 if(!ids.length)stage.appendChild(el('div','lempty')).textContent='Varsayılan ana sayfa kullanılır. Kendi düzeniniz için yukarıdan bileşen seçin.';
 else if(needsDock(d)){var k=el('div','ldock');k.style.height=((W>H?92:140)-16)+'px';k.textContent='Mevcut oynatıcı çubuğu';stage.appendChild(k)}
 positions();buttons()}
function buttons(){
 var d=ed.draft,lock=moving(),root=ed.root;
 [].forEach.call(root.querySelectorAll('[data-part]'),function(b){b.className=(b.dataset.part===ed.sel?'on ':'')+(d.items[b.dataset.part]?'used':'');b.disabled=lock});
 [].forEach.call(root.querySelectorAll('[data-act]'),function(b){var a=b.dataset.act;
  b.disabled=lock||(a!=='reset'&&a!=='done'&&a!=='full'&&!ed.sel)||(a==='full'&&!d.items.map)||(/^[wh]/.test(a)&&ed.sel==='map'&&d.full);
  if(a==='full')b.textContent=d.full?'Harita küçülsün':'Harita tüm ekran'});
 [].forEach.call(root.querySelectorAll('[data-side]'),function(b){b.classList.toggle('on',b.dataset.side===ed.dev)})}
function editorTick(){
 if(!ed||!ed.stage)return;var lock=moving();
 if(lock)say('Araç hareket ediyor: düzenleme yalnızca park hâlinde yapılır');else if(ed.locked)say('');
 ed.locked=lock;buttons();all('#layed .litem').forEach(function(i){fill(i,true)})}
/* one finger moves the part, two fingers change its width and height */
var points={},grab=null;
function two(){var p=Object.keys(points).map(function(k){return points[k]});return p.length<2?null:[Math.abs(p[0].x-p[1].x),Math.abs(p[0].y-p[1].y)]}
function down(e){
 if(moving())return;e.preventDefault();
 points[e.pointerId]={x:e.clientX,y:e.clientY};
 try{ed.boxEl.setPointerCapture(e.pointerId)}catch(x){}
 var t=two();
 if(t){if(ed.sel&&!(ed.sel==='map'&&ed.draft.full)){var r=ed.draft.items[ed.sel];grab={pinch:t,r:r.slice()}}else grab=null;return}
 var it=e.target.closest('.litem');ed.sel=it?it.dataset.id:null;
 grab=it&&!(ed.sel==='map'&&ed.draft.full)?{x:e.clientX,y:e.clientY,r:ed.draft.items[ed.sel].slice()}:null;
 positions();buttons()}
function drag(e){
 if(!points[e.pointerId])return;points[e.pointerId]={x:e.clientX,y:e.clientY};
 if(!grab||!ed.sel)return;
 var a=edArea(),d=ed.draft,cw=a.w/d.cols*ed.scale,ch=a.h/d.rows*ed.scale,t=two();
 if(grab.pinch){if(!t)return;var g=grab.pinch;
  /* fingers side by side change the width, above one another the height */
  resize(ed.sel,g[0]>30?grab.r[2]*t[0]/g[0]:grab.r[2],g[1]>30?grab.r[3]*t[1]/g[1]:grab.r[3])}
 else move(ed.sel,grab.r[0]+(e.clientX-grab.x)/cw,grab.r[1]+(e.clientY-grab.y)/ch);
 positions()}
function up(e){delete points[e.pointerId];grab=null}
function act(a){
 if(moving())return;var d=ed.draft,r=ed.sel&&d.items[ed.sel];
 if(a==='reset'){ed.draft=empty(ed.dev);ed.sel=null;say('Varsayılana dönüldü · kaydetmek için "Bitti"');draw();return}
 if(a==='done'){var n=Object.keys(d.items).length;
  if(n){if(!Object.keys(d.items).every(function(i){return free(d,i,d.items[i])})){say('Bileşenler çakışıyor');return}save(key(ed.dev),d)}
  else try{localStorage.removeItem(key(ed.dev))}catch(e){}
  location.hash='';return}
 if(a==='full'){full();return}
 if(!r)return;
 if(a==='del'){remove();return}
 var ok=resize(ed.sel,r[2]+(a==='w+'?1:a==='w-'?-1:0),r[3]+(a==='h+'?1:a==='h-'?-1:0));
 say(ok?'':a[1]==='+'?'Büyütmek için yer yok':'En küçük boyutta');positions()}
function editor(){
 var root=el('div');root.id='layed';document.documentElement.appendChild(root);ed={root:root,sel:null};
 if(car()){root.innerHTML='<h2>Arabadaki ana sayfa</h2><p>Android Auto ekranında sürükleyerek düzenleme yapılamaz. Araç park hâlindeyken telefondan: Ayarlar, Arabadaki ana sayfa.</p><a href="#">Ana sayfaya dön</a>';ed.stage=null;return}
 root.innerHTML='<h2>Arabadaki ana sayfa</h2><p>Seç, bir parmakla taşı, iki parmakla büyüt ya da küçült.</p>'+
  '<div class="ltabs"><button data-side="car">Araç ekranı</button><button data-side="phone">Telefon ekranı</button></div><div class="lchips"></div>'+
  '<div class="lbox"><div class="lstage"></div></div><div id="laymsg"></div>'+
  '<div class="ltools"><button data-act="w-">Genişlik −</button><button data-act="w+">Genişlik +</button><button data-act="h-">Yükseklik −</button><button data-act="h+">Yükseklik +</button><button data-act="del">Kaldır</button><button data-act="full"></button></div>'+
  '<div class="lfoot"><button data-act="reset">Sıfırla</button><button data-act="done">Bitti</button></div><p>Araç park hâlindeyken düzenleyin. Vazgeçmek için geri tuşu.</p>';
 var chips=root.querySelector('.lchips');Object.keys(PARTS).forEach(function(id){var b=el('button');b.dataset.part=id;b.appendChild(icon(ICONS[id]));b.appendChild(el('span')).textContent=PARTS[id][0];b.onclick=function(){if(!moving())add(id)};chips.appendChild(b)});
 ed.boxEl=root.querySelector('.lbox');ed.stage=root.querySelector('.lstage');
 [].forEach.call(root.querySelectorAll('[data-side]'),function(b){b.onclick=function(){open(b.dataset.side)}});
 [].forEach.call(root.querySelectorAll('[data-act]'),function(b){b.onclick=function(){act(b.dataset.act)}});
 ed.boxEl.addEventListener('pointerdown',down);ed.boxEl.addEventListener('pointermove',drag);
 ed.boxEl.addEventListener('pointerup',up);ed.boxEl.addEventListener('pointercancel',up);
 open('car')}
function pages(){
 var on=location.hash==='#layout';
 if(on&&!ed){known=true;editor()}
 else if(!on&&ed){ed.root.remove();ed=null;points={};grab=null}
 tick()}
addEventListener('hashchange',pages);
addEventListener('resize',function(){if(built)place();if(ed&&ed.stage)draw()});
setTimeout(pages,0);
};
