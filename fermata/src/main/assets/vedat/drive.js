/* Vedat: full screen map and dials. One map engine for both, real GPS and motion sensor data only:
   what a sensor doesn't deliver is shown as "--". Uses the helpers of home.html. */
/* loaded before the page's script (a bridge call there stops the parser), started by it */
window.driveInit=function(){
var VIEWS=[['ruzgar','Rüzgâr'],['motor','Motor'],['aurora','Aurora'],['yorunge','Yörünge'],['kure','Küre'],
 ['tunel','Tünel'],['mercek','Mercek'],['kokpit','Kokpit'],['ufuk','Ufuk'],['kadran','Kadran'],['harita','Harita']];
var MAPPED={mercek:1,kokpit:1,ufuk:1,harita:1};
var mode=null,view=load('dial','kokpit');
if(!VIEWS.some(function(v){return v[0]===view}))view='kokpit';

var root=document.createElement('div');root.id='drive';root.className='hide';
root.innerHTML='<canvas id="dcv"></canvas><div id="dload" class="hide"><i></i><span></span><button id="dretry" class="hide">Yeniden dene</button></div>'+
 '<div id="dmsg" class="hide"></div>'+
 '<div id="dturn" class="hide"><b></b><span></span><small></small></div>'+
 '<div id="dtop" class="ctrl"><button id="dexit" aria-label="Ana sayfaya dön">✕</button><button id="dwhere">📍 Nereye?</button><span id="dswitch"><button id="dback" aria-label="Önceki kadran">‹</button><b id="dname"></b><button id="dfwd" aria-label="Sonraki kadran">›</button></span></div>'+
 '<div id="dside" class="ctrl"><button id="dfollow" class="hide" aria-label="Konumuma dön"><svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="6.500"/><circle cx="12" cy="12" r="2.200" class="dot"/><path d="M12 1.500v4M12 18.500v4M1.500 12h4M18.500 12h4"/></svg></button><button id="dsound" class="hide" aria-label="Sesli yönlendirme ayarları">🔊</button><button id="dzero" aria-label="G göstergesini sıfırla">G=0</button><button id="dtrip" aria-label="Yolculuğu sıfırla">↺</button></div>'+
 '<button id="dcomp" class="hide"></button><div id="dnote"></div>'+
 '<div id="dinfo"></div><div id="dattr">OpenFreeMap © OpenMapTiles · © OpenStreetMap</div>'+
 '<div id="dplay" class="ctrl"><span id="dtitle"></span><button data-d="prev" aria-label="Önceki">⏮</button><button data-d="play" aria-label="Oynat veya duraklat">▶</button><button data-d="next" aria-label="Sonraki">⏭</button><button id="dgrid" aria-label="Kadran seç">▦</button></div>'+
 '<div id="dpick" class="hide"><div class="dhead"><h2>Kadranlar</h2><button id="dpclose" aria-label="Kapat">✕</button></div><div id="dtiles"></div></div>'+
 '<div id="dsearch" class="hide"><div class="dhead"><h2>Rota oluştur</h2><button id="dsclose" aria-label="Kapat">✕</button></div>'+
  '<input id="dfrom" placeholder="Başlangıç: Konumum" autocomplete="off"><input id="dto" placeholder="Varış: nereye?" autocomplete="off">'+
  '<p id="dshint"></p><div id="dres"></div><button id="dclear" class="hide">Rotayı kaldır</button><small>Arama: Photon · Rota: OSRM (FOSSGIS) · Veri © OpenStreetMap · Harita hatası bildirmek için: openstreetmap.org/fixthemap</small></div>'+
 '<div id="dvoice" class="hide"><div class="dhead"><h2>Sesli yönlendirme</h2><button id="dvclose" aria-label="Kapat">✕</button></div>'+
  '<button id="dvon"></button><div class="dvrow"><button id="dvless" aria-label="Sesi azalt">−</button><b id="dvvol"></b><button id="dvmore" aria-label="Sesi artır">+</button></div>'+
  '<button id="dvrepeat">Son talimatı tekrar dinle</button><button id="dvtest">Sesi dene</button><p id="dvmsg"></p></div>'+
 '<div id="dask" class="hide"><div><h2>Harita için konum</h2><p>Harita açıkken bulunduğunuz çevrenin haritası <b>OpenFreeMap</b> sunucusundan indirilir. Yer araması <b>Photon</b>, rota <b>OSRM</b> sunucusuna gönderilir (başlangıç ve varış konumu). İnternet adresiniz de bu hizmetlere görünür.</p><button id="dyes">Kabul et, haritayı aç</button><button id="dno">Vazgeç</button></div></div>';
document.body.appendChild(root);
var cv=$('dcv'),g=cv.getContext('2d'),W=0,H=0;

/* ---- real data, all of it measured by the Android side (VedatDrive.java) ---- */
var fix=null,fixTime=0,has=null,speed=null,gpsHead=null,compass=null,compassTime=0,prev=null;
var trip=load('trip',null);
function newTrip(){trip={dist:0,start:0,last:Date.now(),moving:0,max:0};save('trip',trip)}
if(!trip||Date.now()-trip.last>1800000)newTrip();
var acc={lon:0,lat:0,seen:0,off:[0,0]},grav=null;

function meters(a,b){var r=Math.PI/180,x=(b[0]-a[0])*r*Math.cos((a[1]+b[1])*r/2),y=(b[1]-a[1])*r;return Math.sqrt(x*x+y*y)*6371000}
function fresh(){return fix&&Date.now()-fixTime<15000}
/* rawKmh: what GPS measured, for the app's own decisions; kmh: what is shown, corrected like the car's gauge */
function rawKmh(){return fresh()&&speed!==null?speed:null}
function kmh(){var v=rawKmh();return v===null?null:calibrated(v)}
function heading(){if(fresh()&&gpsHead!==null&&speed>7)return gpsHead;if(compass!==null&&Date.now()-compassTime<3000)return compass;return fresh()?gpsHead:null}

window.vedatFix=function(o){
 var now=Date.now(),here=[o.lon,o.lat],v=o.spd===undefined?null:o.spd;
 var c={latitude:o.lat,longitude:o.lon,accuracy:o.acc,heading:o.crs===undefined?null:o.crs,
  altitude:o.alt===undefined?null:o.alt,net:!!o.net};
 /* a position from the mobile network is only shown: no speed or distance is worked out of it */
 speed=v===null?null:Math.max(0,Math.round(v*3.6));
 if(c.heading!==null&&speed>3)gpsHead=c.heading;
 if(!c.net){
  if(!prev||c.accuracy>40)prev={p:here,t:now};
  else{var d=meters(prev.p,here),dt=(now-prev.t)/1000;
   if(speed>2&&d>2&&dt<120){if(!trip.start)trip.start=prev.t;trip.dist+=d;trip.moving+=Math.min(dt,10);trip.last=now}
   prev={p:here,t:now}}
  if(speed>trip.max&&c.accuracy<30)trip.max=speed;
  save('trip',trip)}
 if(!c.net)since=now;
 fix=c;fixTime=now;
 if(mode){onPosition(here);info()}else if(navigating())guide(here)};
/* the first status is the answer to the command that starts the GPS */
window.vedatStatus=function(o){var first=!has;has=o;if(first&&window.answered)answered('drive?on=1')};
/* a new search: nothing measured before counts as the present position or speed */
var since=Date.now();
function searching(){since=Date.now();fixTime=0;speed=null;prev=null}
window.vedatSensor=function(o){
 if(o.h!==undefined){compass=o.h;compassTime=Date.now()}
 if(o.a&&o.g)motion(o.a,o.g)};

/* the phone is taken to be fixed in the car with its screen towards the driver; lying flat, its top points ahead.
   m: acceleration without gravity, g: gravity, both in the phone's own axes */
function motion(m,g){
 var l=Math.hypot(g[0],g[1],g[2]);if(l<5)return;
 var up=g.map(function(v){return v/l});
 function flat(v){var d=v[0]*up[0]+v[1]*up[1]+v[2]*up[2];return[v[0]-d*up[0],v[1]-d*up[1],v[2]-d*up[2]]}
 var f=flat([0,0,-1]);if(Math.hypot(f[0],f[1],f[2])<.45)f=flat([0,1,0]);
 var n=Math.hypot(f[0],f[1],f[2]);f=f.map(function(v){return v/n});
 var r=[f[1]*up[2]-f[2]*up[1],f[2]*up[0]-f[0]*up[2],f[0]*up[1]-f[1]*up[0]];
 function dot(x){return m[0]*x[0]+m[1]*x[1]+m[2]*x[2]}
 acc.lon+=(dot(f)/9.81-acc.lon)*.25;acc.lat+=(dot(r)/9.81-acc.lat)*.25;acc.seen=Date.now()}
function gforce(){if(Date.now()-acc.seen>2000)return null;
 var x=acc.lat-acc.off[0],y=acc.lon-acc.off[1];return{x:x,y:y,v:Math.hypot(x,y)}}
/* search and route requests go through the Android side */
var netId=0,netWait={};
function net(query){return new Promise(function(ok,fail){
 var id=++netId;netWait[id]={ok:ok,fail:fail,t:setTimeout(function(){delete netWait[id];fail()},25000)};
 send('net?id='+id+query)})}
window.vedatNet=function(id,body){var w=netWait[id];if(!w)return;delete netWait[id];clearTimeout(w.t);
 try{if(body===null)throw 0;var o=JSON.parse(body);o.netId=id;w.ok(o)}catch(e){w.fail()}};

/* ---- texts ---- */
var DIRS=['K','KD','D','GD','G','GB','B','KB'];
function dirName(){var h=heading();return h===null?(has&&!has.compass?'yok':'--'):DIRS[Math.round(h/45)%8]}
function km(m){return m<1000?Math.round(m)+' m':(m/1000).toFixed(1).replace('.',',')+' km'}
function duration(){if(!trip.start)return'0 dk';var m=Math.floor((Date.now()-trip.start)/60000);return m<60?m+' dk':Math.floor(m/60)+' sa '+m%60+' dk'}
function altitude(){return fresh()&&fix.altitude!==null&&fix.altitude!==undefined?Math.round(fix.altitude)+' m':'--'}
function num(v){return v===null?'--':v}
function message(){
 if(!has)return Date.now()-since<5000?'GPS aranıyor…':'Telefonun GPS ve sensör verisi alınamıyor';
 /* without internet the message must not hide what GPS says, so it is only the last one */
 if(has.loc==='perm')return'Konum izni yok · telefonda Ayarlar, Uygulamalar, Vedat, İzinler, Konum (tam konum)';
 if(has.loc==='coarse')return'Kesin konum kapalı · telefonda Ayarlar, Uygulamalar, Vedat, İzinler, Konum: “Kesin konum”u açın';
 if(has.loc==='none')return'GPS kullanılamıyor: bu cihazda GPS yok';
 if(has.loc==='off'&&!fresh())return'GPS verisi yok · telefonun konumunu açın';
 var sats=has.seen===undefined?'':' (uydu '+has.used+'/'+has.seen+')';
 if(!fix||!fixTime)return'GPS aranıyor…'+sats;
 if(!fresh())return'GPS sinyali kayboldu · GPS aranıyor…'+sats;
 if(fix.net)return'GPS aranıyor…'+sats+' · gösterilen konum yaklaşık, hız ölçülemiyor'+(Date.now()-since>30000?' · açık havada deneyin':'');
 if(mapWanted()&&!navigator.onLine)return window.vedatCover?'İnternet yok · indirilen harita gösteriliyor (arama ve rota çalışmaz)':'İnternet yok · bu bölge indirilmemiş (Ayarlar, Çevrimdışı Haritalarım)';
 return''}
var lastInfo='';
function info(){
 var m=message(),el=$('dmsg');el.textContent=m;el.classList.toggle('hide',!m);
 var cells=mode==='map'||view==='harita'?[['Hız',num(kmh())+' km/s'],['Yön',dirName()],['Yol',km(trip.dist)],['Süre',duration()]]:
  [['Yolculuk',km(trip.dist)],['Yön',dirName()],['Süre',duration()],['Rakım',altitude()]];
 var html=cells.map(function(c){return'<div><small>'+c[0]+'</small><b>'+c[1]+'</b></div>'}).join('');
 if(html!==lastInfo){lastInfo=html;$('dinfo').innerHTML=html}
 turnInfo()}

/* ---- the one map: a native MapLibre view behind this page (VedatMap.java) ---- */
var mapState='',follow=true,fitId=0,fitAsked=0,loadTimer=0;
/* The map view keeps its last picture while it is away. 'wake': the page stays closed until the map has drawn
   its first picture for the screen that is opened now. */
var wakeAt=0,wakeTimer=0,far=false;
function wake(){if(mapState!=='ready'&&mapState!=='wake')return;mapState='wake';wakeAt=Date.now();clearTimeout(wakeTimer);
 if(mapWanted())wakeTimer=setTimeout(function(){if(mapState==='wake'&&mapWanted()){mapState='ready';loading()}},700)}
function mapWanted(){return!!mode&&(mode==='map'||(!picking()&&!!MAPPED[view]))}
function mapShown(){return mapWanted()&&load('mapok',false)&&mapState==='ready'}
/* a map is being opened right now: for a moment its messages go alone */
var soonAt=0;
window.mapSoon=function(){return Date.now()-soonAt<1500&&mapAwakeFor()&&(mapState===''||mapState==='loading'||mapState==='wake')};
function mapAwakeFor(){return mapWanted()&&load('mapok',false)}
function mapAwake(){return mapAwakeFor()&&(mapState==='ready'||mapState==='wake')}
/* the parts of the screen where a touch is for the page, not for the map */
function buttons(){
 if(open_())return[0,0,W,H].join(',');
 var list=root.classList.contains('idle')?['#dturn','#dcomp']:['#dexit','#dwhere','#dcomp','#dfollow','#dsound','#dzero','#dtrip','#dplay','#dturn','#dload button'];
 return list.map(function(q){var e=document.querySelector(q),r=e&&e.getBoundingClientRect();
  return r&&r.width?[r.left,r.top,r.right,r.bottom].map(Math.round).join(','):''}).filter(Boolean).join(';')}
function mapSync(retry){
 /* away from the map a route still runs for the spoken guidance; the home screen looks after its own map */
 if(!mode)return;
 var on=mapWanted()&&load('mapok',false);
 if(on)send('map?s=1&pan='+(mode==='map'&&!open_()?1:0)+'&vw='+W+'&r='+buttons()+'&c='+accent.slice(1)+(route?'&route='+route.id:'')+(route&&fitAsked===route.id?'&fit='+fitId:'')+(retry?'&retry=1':''));
 else send('map?s=0');
 loading();if(on&&mapState==='wake')camera(true)}
/* what is seen until the map is there, or instead of it */
function loading(){
 var on=mapWanted()&&load('mapok',false)&&mapState!=='ready'&&mapState!=='wake',el=$('dload');
 el.classList.toggle('hide',!on);
 document.documentElement.classList.toggle('nativemap',mapShown());followButton();
 if(!on){clearTimeout(loadTimer);loadTimer=0;return}
 var failed=mapState==='error'||mapState==='unsupported';
 el.classList.toggle('failed',failed);
 el.querySelector('span').textContent=mapState==='unsupported'?'Bu ekran haritayı çizemiyor':
  failed?'Harita yüklenemedi · internet bağlantısını kontrol edin':'Harita yükleniyor…';
 $('dretry').classList.toggle('hide',mapState!=='error');
 if(!failed&&!loadTimer)loadTimer=setTimeout(function(){loadTimer=0;if(mapState!=='ready'){mapState='error';loading()}},20000)}
window.vedatMapState=function(s){
 if(window.answered)answered('map?s=1');
 if(s==='fresh'){if(mapState!=='wake')return;s='ready'}
 /* opened for the first time, or again from another screen of the app: begin at the car, not with a flight to it */
 else if(s==='ready'&&(mapState===''||mapState==='loading')&&fix&&mapAwakeFor()){mapState='ready';wake();camera(true);return}
 /* the map is there, but not yet with this screen's picture */
 else if(s==='ready'&&mapState==='wake'&&fix&&Date.now()-wakeAt<700)return;
 if(mapState===s)return;far=s==='ready'&&!fix;mapState=s;loading();if(s==='ready'&&mode){lastInfo='';info();camera()}};
window.vedatMapMoved=function(){follow=false;followButton()};
window.vedatMapLong=function(lon,lat){if(mode==='map')setEnd('to',{p:[lon,lat],name:'Haritada seçilen nokta'})};
$('dretry').onclick=function(){mapState='loading';mapSync(true)};
addEventListener('online',function(){if(mapState==='error'){mapState='loading';mapSync(true)}if(dest&&!route)findRoute(true)});
/* in the dials a finger swipes to the next dial, the map only follows the car */
function gestures(){if(mode!=='map')follow=true;followButton()}
/* the button back to the car: on every map, shining while the map has been moved away */
function followButton(){var b=$('dfollow');b.classList.toggle('hide',!mapWanted());b.classList.toggle('away',!follow);
 $('dcomp').classList.toggle('hide',!mapShown())}
/* one compass and one "north up or driving direction" for the map, the dials and the home screen */
var north=load('north',false),bearing=0;
window.vedatCompass='<svg viewBox="0 0 44 44" aria-hidden="true"><circle cx="22" cy="22" r="20.500" class="r"/><g class="n"><path d="M22 3.500v4M40.500 22h-4M22 40.500v-4M3.500 22h4" class="t"/><path d="M22 8l5.500 14h-11z" class="u"/><path d="M22 36l5.500-14h-11z" class="d"/></g><circle cx="22" cy="22" r="2.200" class="c"/></svg>';
function compassShow(){all('#dcomp,.lcomp').forEach(function(b){
  if(!b.firstChild)b.innerHTML=vedatCompass;
  var g=b.querySelector('.n'),t='rotate('+(-bearing)+' 22 22)';if(g.getAttribute('transform')!==t)g.setAttribute('transform',t);
  b.classList.toggle('north',north);b.setAttribute('aria-label',north?'Pusula: kuzey yukarıda. Sürüş yönüne çevir':'Pusula: sürüş yönü yukarıda. Kuzeye sabitle')})}
window.vedatCompassShow=compassShow;
window.vedatBearing=function(b){if(b===bearing)return;bearing=b;compassShow()};
window.vedatNorth=function(){return north};
var noteTimer=0;
window.vedatTurnMap=function(){north=!north;save('north',north);follow=true;followButton();compassShow();camera();
 var n=$('dnote');n.textContent=north?'Kuzey yukarıda':'Sürüş yönü yukarıda';n.classList.add('show');clearTimeout(noteTimer);noteTimer=setTimeout(function(){n.classList.remove('show')},1600)};
$('dcomp').onclick=vedatTurnMap;compassShow();
function padding(){
 var v=mode==='map'?'harita':view,land=W>H;
 if(v==='kokpit')return[0,H*(land?.2:.25),0,0];
 if(v==='mercek')return[0,0,0,document.body.classList.contains('car')?Math.max(0,H-2*lensBox(room()).y):0];
 return[0,H*(north?.12:.3),0,0]}
function camera(jump){
 if(!mapAwake()||!fix||(mapState==='wake'&&!jump))return;
 var h=heading(),v=rawKmh()||0;
 send('cam?lat='+fix.latitude+'&lon='+fix.longitude+(h===null?'':'&h='+Math.round(h))+'&acc='+Math.round(fix.accuracy||0)+(north?'&n=1':'')+'&z='+(v>90?15:v>50?15.8:16.6)+
  '&t='+(north?(view==='ufuk'&&mode==='dials'?45:30):view==='ufuk'&&mode==='dials'?60:55)+'&p='+padding().map(Math.round).join(',')+'&vw='+W+'&f='+(follow?1:0)+(bigArrow()?'&big=1':'')+(mapState==='wake'||far?'&j=1':''));if(follow)far=false}
/* the large arrow is only for the map screen on the car's display */
function bigArrow(){return document.body.classList.contains('car')&&(mode==='map'||view==='harita')}
function onPosition(here){guide(here);camera()}
/* a route that is being followed keeps the GPS and the voice going on the home screen too */
function navigating(){window.navigating=!!(route&&!start);return window.navigating}

/* ---- search and route ---- */
var rerouteSaid=0,rTimer=0,start=null,dest=null,route=null,routeAt=0,routeGen=0,offCount=0,routeNote='';
function place(f){var p=f.properties,sub=[p.street&&p.street+(p.housenumber?' '+p.housenumber:''),p.district,p.city,p.state,p.country].filter(function(x,i,a){return x&&a.indexOf(x)===i});
 return{p:f.geometry.coordinates,name:p.name||sub.shift()||'Adsız yer',sub:sub.join(', ')}}
var sTimer=0,sGen=0,field='to';
function search(q){
 var gen=++sGen;$('dshint').textContent='Aranıyor…';
 net('&k=search&q='+encodeURIComponent(q)+(fix?'&lat='+fix.latitude.toFixed(3)+'&lon='+fix.longitude.toFixed(3):'')).then(function(o){
  if(gen!==sGen)return;var list=(o.features||[]).map(place),box=$('dres');box.textContent='';
  $('dshint').textContent=list.length?'':'Sonuç bulunamadı';
  list.forEach(function(it){var b=document.createElement('button'),n=document.createElement('b'),s=document.createElement('small');
   n.textContent=it.name;s.textContent=it.sub;b.append(n,s);b.onclick=function(){setEnd(field,it)};box.appendChild(b)})
 }).catch(function(){if(gen===sGen)$('dshint').textContent='Arama yapılamadı · internet bağlantısını kontrol edin'})}
['dfrom','dto'].forEach(function(id){var el=$(id);
 el.oninput=function(){field=id==='dfrom'?'from':'to';clearTimeout(sTimer);var q=el.value.trim();if(field==='from'&&!q)start=null;
  if(q.length<3){$('dres').textContent='';$('dshint').textContent='';return}sTimer=setTimeout(function(){search(q)},800)}});
function setEnd(which,it){
 if(which==='from'){start=it;$('dfrom').value=it.name}else{dest=it;$('dto').value=it.name}
 $('dres').textContent='';sGen++;
 if(!dest){$('dshint').textContent='Şimdi varış noktasını yazın';return}
 $('dsearch').classList.add('hide');touch();route=null;mapSync();findRoute(true)}
function findRoute(fit){
 if(!dest)return;var from=start?start.p:fix?[fix.longitude,fix.latitude]:null;
 if(!from){routeNote='Rota için GPS konumu bekleniyor';turnInfo();return}
 if(Date.now()-routeAt<3000){clearTimeout(rTimer);rTimer=setTimeout(function(){findRoute(fit)},3000);return}
 routeAt=Date.now();var gen=++routeGen;routeNote='Rota hesaplanıyor…';turnInfo();
 net('&k=route&c='+from[0].toFixed(6)+','+from[1].toFixed(6)+';'+dest.p[0].toFixed(6)+','+dest.p[1].toFixed(6))
 .then(function(o){
  if(gen!==routeGen)return;
  if(o.code!=='Ok'||!o.routes.length){route=null;routeNote='Bu iki nokta arasında yol bulunamadı';mapSync();turnInfo();return}
  setRoute(o.routes[0],o.netId,fit?'Rota oluşturuldu.':'Yeni rota hazır.');
  if(fit&&(start||!(rawKmh()>5))){follow=false;followButton();fitAsked=route.id;fitId++;mapSync()}
 }).catch(function(){if(gen===routeGen){routeNote='Rota alınamadı · internet bağlantısını kontrol edin';turnInfo()}})}
function setRoute(r,id,intro){
 var line=r.geometry.coordinates,along=[0];
 for(var i=1;i<line.length;i++)along.push(along[i-1]+meters(line[i-1],line[i]));
 var steps=[],from=0;
 (r.legs[0].steps||[]).forEach(function(s){var best=from,bd=1e12;
  for(var i=from;i<line.length;i++){var d=meters(line[i],s.maneuver.location);if(d<bd){bd=d;best=i}if(bd<5&&d>60)break}
  from=best;steps.push({at:along[best],text:maneuver(s),say:vedatVoice.phrase(s),road:s.name||''})});
 route={id:id,line:line,along:along,total:along[along.length-1],time:r.duration,dist:r.distance,steps:steps,here:0,intro:intro};
 offCount=0;routeNote='';$('dclear').classList.remove('hide');navigating();soundButton();mapSync();if(fix&&!start)guide([fix.longitude,fix.latitude]);turnInfo()}
function maneuver(s){var t=s.maneuver.type,m=s.maneuver.modifier||'';
 var dir={left:'Sola dön',right:'Sağa dön','slight left':'Hafif sola','slight right':'Hafif sağa','sharp left':'Keskin sola','sharp right':'Keskin sağa',uturn:'U dönüşü yap',straight:'Düz devam et'}[m]||'Devam et';
 if(t==='arrive')return'Hedefe varış';if(t==='depart')return'Yola çık';
 if(t==='roundabout'||t==='rotary')return'Kavşağa gir'+(s.maneuver.exit?', '+s.maneuver.exit+'. çıkış':'');
 if(t==='off ramp')return'Çıkıştan ayrıl';if(t==='merge')return'Yola katıl';
 return dir}
/* where on the route is the car, and has it left it */
function guide(here){
 if(!route||start)return;
 var best=0,bd=1e12,k=Math.cos(here[1]*Math.PI/180),L=route.line;
 for(var i=0;i<L.length-1;i++){var ax=(L[i][0]-here[0])*k,ay=L[i][1]-here[1],bx=(L[i+1][0]-here[0])*k,by=L[i+1][1]-here[1],
   dx=bx-ax,dy=by-ay,t=dx||dy?Math.max(0,Math.min(1,-(ax*dx+ay*dy)/(dx*dx+dy*dy))):0,d=Math.hypot(ax+t*dx,ay+t*dy)*111195;
  if(d<bd){bd=d;best=route.along[i]+t*(route.along[i+1]-route.along[i])}}
 route.here=best;
 if(bd>60&&fix.accuracy<40)offCount++;else offCount=0;
 if(offCount>=3&&Date.now()-routeAt>10000){offCount=0;if(Date.now()-rerouteSaid>30000){rerouteSaid=Date.now();vedatVoice.say('Rota yeniden hesaplanıyor.')}findRoute(false)}
 if(route.total-best<30&&bd<60){vedatVoice.say('Hedefinize vardınız.');routeNote='Hedefe vardınız';clearRoute(true,true)}
 /* off the route the distances mean nothing */
 else if(bd<=60||route.intro)vedatVoice.guide(route,rawKmh())
 turnInfo()}
function turnInfo(){
 var box=$('dturn'),b=box.children[0],t=box.children[1],s=box.children[2];
 box.classList.toggle('hide',!route&&!routeNote);if(!route){b.textContent=routeNote;t.textContent=s.textContent='';return}
 var left=Math.max(0,route.total-route.here),sec=route.time*left/(route.total||1),eta=new Date(Date.now()+sec*1000),
  next=route.steps.find(function(x){return x.at>route.here+8});
 b.textContent=!start&&next?km(next.at-route.here)+' · '+next.text:'→ '+dest.name;
 t.textContent=!start&&next&&next.road?next.road:'';
 s.textContent=km(left)+' · '+Math.max(1,Math.round(sec/60))+' dk · varış '+('0'+eta.getHours()).slice(-2)+':'+('0'+eta.getMinutes()).slice(-2)+(routeNote?' · '+routeNote:'')}
function clearRoute(keepNote,arrived){if(!arrived)vedatVoice.hush();route=null;dest=null;start=null;routeGen++;if(!keepNote)routeNote='';
 $('dfrom').value=$('dto').value='';$('dclear').classList.add('hide');navigating();soundButton();mapSync();turnInfo();
 if(!mode)send('drive?on=0');
 if(keepNote)setTimeout(function(){routeNote='';turnInfo()},8000)}

/* ---- drawing ---- */
var shown=0,phase=0,last=0,frame=0,dots=[];
/* A new drawing surface is not trusted to be empty: on some phones it comes with what was drawn there before
   (the previous dial or map). Every surface is first painted over completely, by ourselves. */
function surface(c,w,h,still){c.width=w;c.height=h;var x=c.getContext('2d',still?{willReadFrequently:true}:undefined);x.setTransform(1,0,0,1,0,0);x.globalCompositeOperation='copy';x.fillStyle='#07080a';x.fillRect(0,0,w,h);x.globalCompositeOperation='source-over';return x}
/* cuts the round window for the map into a painted surface */
function hole(c,x,y,r){c.globalCompositeOperation='destination-out';c.fillStyle='#000';c.beginPath();c.arc(x,y,r,0,6.2832);c.fill();c.globalCompositeOperation='source-over'}
for(var i=0;i<90;i++)dots.push({a:Math.random()*6.283,r:Math.random(),s:.4+Math.random()});
function rgba(c,a){return'rgba('+parseInt(c.substr(1,2),16)+','+parseInt(c.substr(3,2),16)+','+parseInt(c.substr(5,2),16)+','+a+')'}
function text(c,s,x,y,size,color,weight){c.font=(weight||700)+' '+Math.round(size)+'px sans-serif';c.fillStyle=color||'#fff';c.textAlign='center';c.textBaseline='middle';c.fillText(s,x,y)}
function ring(c,x,y,r,w,color,a0,a1){c.beginPath();c.arc(x,y,r,a0===undefined?0:a0,a1===undefined?6.2832:a1);c.lineWidth=w;c.strokeStyle=color;c.stroke()}
var A0=Math.PI*.75,SPAN=Math.PI*1.5;
function speedo(c,x,y,r,v,glass){
 var f=Math.min(1,v/240);
 if(glass){var gr=c.createRadialGradient(x,y-r*.3,r*.1,x,y,r);gr.addColorStop(0,'rgba(48,52,60,.96)');gr.addColorStop(1,'rgba(10,11,14,.96)');c.beginPath();c.arc(x,y,r,0,6.2832);c.fillStyle=gr;c.fill();
  ring(c,x,y,r,r*.05,'#aeb6c4');ring(c,x,y,r*.95,r*.015,'#1b1e24')}
 ring(c,x,y,r*.86,r*.035,'rgba(255,255,255,.12)',A0,A0+SPAN);
 ring(c,x,y,r*.86,r*.035,accent,A0,A0+Math.max(.001,SPAN*f));
 for(var i=0;i<=48;i++){var a=A0+SPAN*i/48,big=i%4===0,r1=r*(big?.74:.77);c.beginPath();c.moveTo(x+Math.cos(a)*r1,y+Math.sin(a)*r1);c.lineTo(x+Math.cos(a)*r*.82,y+Math.sin(a)*r*.82);
  c.lineWidth=big?2:1;c.strokeStyle='rgba(255,255,255,'+(big?.9:.4)+')';c.stroke();
  if(i%8===0&&r>60)text(c,i*5,x+Math.cos(a)*r*.63,y+Math.sin(a)*r*.63,r*.1,'#dfe4ee',600)}
 var an=A0+SPAN*f;c.beginPath();c.moveTo(x+Math.cos(an)*r*.45,y+Math.sin(an)*r*.45);c.lineTo(x+Math.cos(an)*r*.82,y+Math.sin(an)*r*.82);c.lineWidth=r*.035;c.lineCap='round';c.strokeStyle='#ff4a3d';c.stroke();c.lineCap='butt';
 text(c,kmh()===null?'--':Math.round(v),x,y-r*.03,r*.36);text(c,'km/s',x,y+r*.23,r*.11,'#9aa3b5',600)}
function gmeter(c,x,y,r){
 var f=gforce();
 var gr=c.createRadialGradient(x,y-r*.3,r*.1,x,y,r);gr.addColorStop(0,'rgba(48,52,60,.96)');gr.addColorStop(1,'rgba(10,11,14,.96)');c.beginPath();c.arc(x,y,r,0,6.2832);c.fillStyle=gr;c.fill();
 ring(c,x,y,r,r*.05,'#aeb6c4');
 [.52,.35,.18].forEach(function(k){ring(c,x,y,r*k,1,'rgba(255,255,255,.22)')});
 c.fillStyle='rgba(255,255,255,.22)';c.fillRect(x-r*.52,y,r*1.04,1);c.fillRect(x,y-r*.52,1,r*1.04);
 var s=Math.max(9,r*.13);
 text(c,'Gaz',x,y-r*.72,s,'#dfe4ee',600);text(c,'Fren',x,y+r*.62,s,'#dfe4ee',600);text(c,'Sol',x-r*.72,y,s,'#dfe4ee',600);text(c,'Sağ',x+r*.72,y,s,'#dfe4ee',600);
 if(!f){text(c,has&&!has.acc?'Sensör yok':'Veri yok',x,y+r*.82,s,'#9aa3b5');return}
 /* half a g reaches the outer circle */
 var dx=f.x/.5*r*.52,dy=-f.y/.5*r*.52,d=Math.hypot(dx,dy);if(d>r*.52){dx*=r*.52/d;dy*=r*.52/d}
 c.beginPath();c.arc(x+dx,y+dy,r*.08,0,6.2832);c.fillStyle='#ff4a3d';c.fill();
 text(c,f.v.toFixed(2).replace('.',',')+' G',x,y+r*.82,s*1.15)}
function centre(c,x,y,r,v){
 var f=Math.min(1,v/240);c.beginPath();c.arc(x,y,r,0,6.2832);c.fillStyle='rgba(5,7,12,.82)';c.fill();
 ring(c,x,y,r,r*.04,rgba(accent,.3));ring(c,x,y,r,r*.05,accent,-1.5708,-1.5708+Math.max(.001,f*6.2832));
 text(c,kmh()===null?'--':Math.round(v),x,y-r*.24,r*.56);text(c,'km/s',x,y+r*.14,r*.15,accent);
 text(c,km(trip.dist),x,y+r*.38,r*.17);text(c,duration(),x,y+r*.62,r*.13,'#9aa3b5',600)}
/* the room between the top buttons and the figures at the bottom */
function room(){var land=W>H,t=land?48:64,b=land?104:150;/* a route's instructions take the top left corner */
 if(route||routeNote)t+=land?44:82;
 return{x:W/2,y:t+(H-t-b)/2,r:Math.max(50,Math.min(W*.4,(H-t-b)/2)),t:t,b:b,land:land}}
function draw(c,v,W,H,m,speedNow){
 var x=m.x,y=m.y,r=m.r;
 if(v==='ruzgar'){for(var i=0;i<13;i++){var off=(i-6)/6;c.beginPath();for(var px=0;px<=W;px+=W/60){var d=(px-x)/(r*1.1),bulge=Math.exp(-d*d),
      py=y+off*r*.75+off*bulge*r*.55+Math.sin(px/W*9+phase*2+i)*r*.03;px?c.lineTo(px,py):c.moveTo(px,py)}c.lineWidth=1.5;c.strokeStyle=rgba(accent,.25+.6*(1-Math.abs(off)));c.stroke()}
   text(c,kmh()===null?'--':Math.round(speedNow),x,y,r*.55);text(c,'km/s',x,y+r*.4,r*.13,'#9aa3b5')}
 else if(v==='aurora'){for(var j=0;j<4;j++){c.beginPath();c.moveTo(0,H);for(var q=0;q<=W;q+=W/30)c.lineTo(q,y+r*.35*j/2+Math.sin(q/W*5+phase*(1+j*.3)+j*2)*r*.3);c.lineTo(W,H);c.fillStyle=rgba(j%2?'#2fe0a0':accent,.09);c.fill()}centre(c,x,y,r*.7,speedNow)}
 else if(v==='yorunge'){dots.forEach(function(d,i){var a=d.a+phase*d.s*.5,rr=r*(.8+d.r*.7);c.beginPath();c.arc(x+Math.cos(a)*rr*1.25,y+Math.sin(a)*rr*.55,1+d.s,0,6.2832);c.fillStyle=rgba(i%3?accent:'#ffd9a0',.25+d.r*.6);c.fill()});centre(c,x,y,r*.66,speedNow)}
 else if(v==='kure'){for(var k=1;k<=5;k++){c.beginPath();for(var a=0;a<=6.3;a+=.1){var rr=r*(.68+k*.12)+Math.sin(a*3+phase*2+k)*r*.04;a?c.lineTo(x+Math.cos(a)*rr,y+Math.sin(a)*rr):c.moveTo(x+rr,y)}c.lineWidth=2;c.strokeStyle=rgba(k%2?accent:'#b06cff',.65-k*.1);c.stroke()}centre(c,x,y,r*.66,speedNow)}
 else if(v==='tunel'){dots.forEach(function(d){var t=(d.r+phase*.25*d.s)%1,a=d.a,r0=r*.7+t*t*Math.max(W,H)*.6,len=6+t*t*40;c.beginPath();c.moveTo(x+Math.cos(a)*r0,y+Math.sin(a)*r0);c.lineTo(x+Math.cos(a)*(r0+len),y+Math.sin(a)*(r0+len));c.lineWidth=1+t*2;c.strokeStyle=rgba(d.s>1?accent:'#ff5f6d',.2+t*.7);c.stroke()});centre(c,x,y,r*.68,speedNow)}
 else if(v==='kadran')speedo(c,x,y,r,speedNow,true);
 else if(v==='motor'){var land=m.land,sr=land?Math.min(r,W*.19):Math.min(r*.62,W*.3),sx=land?W*.31:x,sy=land?y:m.t+sr+6,f=gforce();
   speedo(c,sx,sy,sr,speedNow,true);
   var cells=[['Ortalama',trip.moving>5?calibrated(Math.round(trip.dist/trip.moving*3.6))+' km/s':'--'],['En yüksek',trip.max?calibrated(trip.max)+' km/s':'--'],['G kuvveti',f?f.v.toFixed(2).replace('.',',')+' G':has&&!has.acc?'yok':'--'],['Rakım',altitude()]];
   var gx=land?W*.52:16,gw=land?W*.46:W-32,gy=land?m.t+4:sy+sr+10,ch=Math.max(34,Math.min(64,((H-m.b-gy)-30)/2-8));
   cells.forEach(function(cl,i){var cx=gx+(i%2)*(gw/2)+gw/4,cy=gy+Math.floor(i/2)*(ch+8)+ch/2;c.fillStyle=rgba(accent,.12);c.fillRect(cx-gw/4+4,cy-ch/2,gw/2-8,ch);
     text(c,cl[0],cx,cy-ch*.22,Math.min(13,ch*.26),'#9aa3b5',600);text(c,cl[1],cx,cy+ch*.18,Math.min(22,ch*.38))});
   var ny=gy+2*(ch+8)+8;text(c,'Motor sıcaklığı, devir ve turbo için araçtan veri (OBD-II) gerekir;',gx+gw/2,ny,Math.min(12,gw/32),'#9aa3b5',600);text(c,'bu sürümde yoktur.',gx+gw/2,ny+15,Math.min(12,gw/32),'#9aa3b5',600)}
 else if(v==='mercek')bezel(c,W,H,m,speedNow);
 else if(v==='kokpit')cockpit(c,W,H,speedNow);
 else if(v==='ufuk'){var hy=m.t+(m.land?52:90),lg=c.createLinearGradient(0,hy-60,0,hy+60);lg.addColorStop(0,'rgba(0,0,0,0)');lg.addColorStop(.5,rgba('#ff9a55',.45));lg.addColorStop(1,'rgba(0,0,0,0)');c.fillStyle=lg;c.fillRect(0,hy-60,W,120);
   text(c,kmh()===null?'--':Math.round(speedNow),x,m.t+(m.land?26:40),m.land?56:80,'#fff',300);text(c,'km/s',x,hy+(m.land?6:4),13,'#cdd3df',600);
   var ar=Math.min(W*.46,H*.5),ay=H-m.b+ar*.55;ring(c,x,ay,ar,10,'rgba(255,255,255,.14)',Math.PI*1.2,Math.PI*1.8);ring(c,x,ay,ar,10,accent,Math.PI*1.2,Math.PI*1.2+Math.max(.001,Math.PI*.6*Math.min(1,speedNow/240)));
   [0,60,120,180,240].forEach(function(n){var a=Math.PI*(1.2+.6*n/240);text(c,n,x+Math.cos(a)*(ar+18),ay+Math.sin(a)*(ar+18),11,'#cdd3df',600)})}}
/* Cockpit: the map is the picture; speed and acceleration are one small plate in the lower right corner */
function plate(W,H){
 var car=document.body.classList.contains('car'),land=W>H,w=car?156:176,h=car?54:62;
 var up=root.classList.contains('idle')?(land?20:72):(land?60:128);
 return{x:W-w-8,y:H-up-h,w:w,h:h}}
function bar(c,x,y,w,v,label,size){
 /* from the middle: half a g fills one side */
 var f=Math.max(-1,Math.min(1,v/.5));
 c.fillStyle='rgba(255,255,255,.18)';c.fillRect(x,y-2,w,4);c.fillStyle=accent;c.fillRect(x+w/2,y-2,f*w/2,4);
 c.fillStyle='#fff';c.fillRect(x+w/2-.5,y-4,1,8);text(c,label,x+w/2,y-10,size,'#c3cad8',600)}
function cockpit(c,W,H,v){
 var p=plate(W,H),f=gforce(),left=p.w*.4,bx=p.x+left+4,bw=p.w-left-14,s=Math.round(p.h*.17);
 c.fillStyle='rgba(8,9,12,.78)';c.beginPath();if(c.roundRect)c.roundRect(p.x,p.y,p.w,p.h,14);else c.rect(p.x,p.y,p.w,p.h);c.fill();
 text(c,kmh()===null?'--':Math.round(v),p.x+left/2+4,p.y+p.h*.4,p.h*.5);text(c,'km/s',p.x+left/2+4,p.y+p.h*.8,s,accent,600);
 if(!f){text(c,has&&!has.acc?'İvme sensörü yok':'İvme verisi yok',bx+bw/2,p.y+p.h/2,s,'#9aa3b5',600);return}
 bar(c,bx,p.y+p.h*.36,bw,f.y,'Gaz / Fren  '+Math.abs(f.y).toFixed(2).replace('.',',')+' G',s);
 bar(c,bx,p.y+p.h*.8,bw,f.x,'Sol / Sağ  '+Math.abs(f.x).toFixed(2).replace('.',',')+' G',s)}
function lens(m){return Math.max(60,Math.min(W/2-28,(H-m.t-m.b)/2-22))}
/* Mercek's circle: up to a quarter larger than lens(), as far as the screen has room around it;
   with a route's instructions on screen it keeps its old size */
function lensBox(m){
 var base=lens(m),r=base,y=m.y;
 if(route||routeNote)return{r:r,y:y};
 if(!m.land)return{r:Math.max(base,Math.min(base*1.25,W/2-13)),y:y};
 var top=4,bottom=H-m.b+2;
 r=Math.max(base,Math.min(base*1.25,(bottom-top)/2-14,W/2-218));
 return{r:r,y:Math.max(top+r+14,Math.min(y,bottom-r-14))}}
/* Mercek's frame. Everything that stands still (metal, light rings, scale, ornaments) is drawn once
   into a picture of its own and only copied after that; each frame adds the speed and the light. */
var still=null,stillKey='';
function frameArt(W,H,m,L){
 var d=Math.min(2,window.devicePixelRatio||1),key=[W,H,L.r,L.y,accent,m.land,d].join();
 if(key===stillKey)return still;
 stillKey=key;still=still||document.createElement('canvas');
 var c=surface(still,Math.round(W*d),Math.round(H*d)),x=m.x,y=L.y,R=L.r,i,a,k,gr;
 c.setTransform(d,0,0,d,0,0);hole(c,x,y,R);
 /* depth: a soft blue light behind the instrument */
 gr=c.createRadialGradient(x,y,R,x,y,R*1.42);gr.addColorStop(0,rgba(accent,.34));gr.addColorStop(.35,rgba(accent,.12));gr.addColorStop(1,rgba(accent,0));
 c.beginPath();c.arc(x,y,R*1.42,0,6.2832);c.arc(x,y,R,0,6.2832,true);c.fillStyle=gr;c.fill();
 /* brushed metal: light from above, a second reflex below */
 gr=c.createLinearGradient(x-R*.5,y-R,x+R*.5,y+R);
 [[0,'#fbfdff'],[.16,'#8f9bb0'],[.34,'#e9eef7'],[.5,'#535d70'],[.66,'#c4cddc'],[.84,'#6a7589'],[1,'#f2f6fc']].forEach(function(s){gr.addColorStop(s[0],s[1])});
 ring(c,x,y,R+2.5,5,gr);ring(c,x,y,R-.3,.9,'rgba(0,0,0,.75)');ring(c,x,y,R+5.2,.8,'rgba(255,255,255,.75)');
 /* scale 0-240: the lines are engraved in the metal, outside the map; only the figures stand on the
    map, without a ground of their own */
 for(i=0;i<=48;i++){a=A0+SPAN*i/48;var big=i%4===0,o=R+5,n=big?9:4;
  c.beginPath();c.moveTo(x+Math.cos(a)*o,y+Math.sin(a)*o);c.lineTo(x+Math.cos(a)*(o-n),y+Math.sin(a)*(o-n));
  if(big){c.lineWidth=4;c.strokeStyle='rgba(3,6,14,.9)';c.stroke();c.lineWidth=2;c.strokeStyle='#fff';c.stroke()}else{c.lineWidth=1.1;c.strokeStyle='#0b1222';c.stroke()}
  if(i%8===0){var fs=Math.max(11,Math.min(14,R*.075)),nx=x+Math.cos(a)*(R-fs*1.55),ny=y+Math.sin(a)*(R-fs*1.3);
   c.font='800 '+Math.round(fs)+'px sans-serif';c.textAlign='center';c.textBaseline='middle';c.lineJoin='round';c.lineWidth=3.5;c.strokeStyle='rgba(3,6,14,.9)';c.strokeText(i*5,nx,ny);c.fillStyle='#fff';c.fillText(i*5,nx,ny)}}
 /* neon ring */
 ring(c,x,y,R+9,9,rgba(accent,.16));ring(c,x,y,R+9,5,rgba(accent,.38));ring(c,x,y,R+9,2.4,accent);ring(c,x,y,R+9,.9,'#e8f4ff');
 /* ornaments, the same on both sides, only where the screen has room for them */
 var side=(m.land?W/2-206:W/2-3)-R,up=(m.land?y-2:y-m.t+26)-R,down=(m.land?H-m.b+4-y:H-m.b+14-y)-R;
 [[0,side],[Math.PI,side],[-Math.PI/2,up],[Math.PI/2,down]].forEach(function(q){
  var mid=q[0],room=q[1],w=m.land?.62:.72;if(room<20)return;
  var r1=R+17;
  c.lineCap='round';
  ring(c,x,y,r1,1.2,rgba(accent,.85),mid-w,mid+w);
  ring(c,x,y,r1,3,'#cfe4ff',mid-w,mid-w+.07);ring(c,x,y,r1,3,'#cfe4ff',mid+w-.07,mid+w);
  c.lineCap='butt';
  if(room>=30){
   for(k=-9;k<=9;k++){a=mid+k*w*.066;ring(c,x,y,R+24,k%3?3:6,rgba(accent,k%3?.45:.95),a-.011,a+.011)}
  }
  if(room>=44){
   ring(c,x,y,R+34,5,rgba(accent,.14),mid-w*.55,mid+w*.55);ring(c,x,y,R+34,1.6,rgba(accent,.9),mid-w*.55,mid+w*.55);
   [-1,1].forEach(function(s){a=mid+s*w*.62;var px=x+Math.cos(a)*(R+34),py=y+Math.sin(a)*(R+34);c.beginPath();c.arc(px,py,2.6,0,6.2832);c.fillStyle='#e8f4ff';c.fill();ring(c,px,py,5.5,1,rgba(accent,.8))})}
  if(room>=62){ring(c,x,y,R+46,1,rgba('#c4cddc',.55),mid-w*.36,mid+w*.36);ring(c,x,y,R+52,2.2,rgba(accent,.6),mid-w*.16,mid+w*.16)}});
 /* small markers on the metal at the four quarters */
 for(i=0;i<4;i++){a=Math.PI/4+i*Math.PI/2;ring(c,x,y,R+2.5,5,'#0b1222',a-.035,a+.035);ring(c,x,y,R+2.5,2.4,accent,a-.02,a+.02)}
 /* the plate of the speed */
 var pw=R*.6,ph=R*.4,px=x-pw/2,py=y+R*.45;
 gr=c.createLinearGradient(0,py,0,py+ph);gr.addColorStop(0,'rgba(20,32,66,.95)');gr.addColorStop(.5,'rgba(4,8,20,.95)');gr.addColorStop(1,'rgba(4,8,20,.97)');
 c.beginPath();if(c.roundRect)c.roundRect(px,py,pw,ph,ph*.3);else c.rect(px,py,pw,ph);c.fillStyle=gr;c.fill();
 c.lineWidth=4;c.strokeStyle=rgba(accent,.22);c.stroke();c.lineWidth=1.2;c.strokeStyle=rgba(accent,.95);c.stroke();
 return still}
function bezel(c,W,H,m,v){
 var L=lensBox(m),x=m.x,y=L.y,R=L.r,f=Math.min(1,v/240),an=A0+SPAN*f,t=performance.now()/1000,i,k;
 c.drawImage(frameArt(W,H,m,L),0,0,W,H);
 /* speed: a shining line on the metal, as the figures and the map stay free of it, and a red pointer */
 if(f>.002){ring(c,x,y,R+2.5,5,accent,A0,an);ring(c,x,y,R+2.5,1.6,'#e8f4ff',A0,an)}
 c.lineCap='round';[[7.5,'rgba(3,6,14,.85)'],[4.5,'#ff4a3d'],[1.4,'#ffd9d4']].forEach(function(s){
  c.beginPath();c.moveTo(x+Math.cos(an)*(R-15),y+Math.sin(an)*(R-15));c.lineTo(x+Math.cos(an)*(R+9),y+Math.sin(an)*(R+9));c.lineWidth=s[0];c.strokeStyle=s[1];c.stroke()});
 /* two reflexes facing each other travel round the neon ring, one turn in about a minute */
 for(i=0;i<2;i++)for(k=0;k<5;k++){var a=t*.1+i*Math.PI,w=.34-k*.06;ring(c,x,y,R+9,1.4+k*.5,rgba('#ffffff',.16),a-w,a+w)}
 c.lineCap='butt';
 text(c,kmh()===null?'--':Math.round(v),x,y+R*.61,R*.27,'#fff',800);text(c,'km/s',x,y+R*.775,Math.max(10,R*.085),'#a9cbff',700)}
function layout(){
 var w=root.clientWidth,h=root.clientHeight;if(!w||!h)return;
 var d=Math.min(2,window.devicePixelRatio||1);W=w;H=h;
 if(cv.width!==Math.round(w*d)||cv.height!==Math.round(h*d)){cv.width=Math.round(w*d);cv.height=Math.round(h*d)}
 g.setTransform(d,0,0,d,0,0);
 camera()}
function loop(t){
 if(!mode||document.hidden){frame=0;return}
 frame=requestAnimationFrame(loop);
 var car=document.body.classList.contains('car'),step=car?50:33;
 if(t-last<step)return;var dt=Math.min(.1,(t-last)/1000);last=t;
 var v=kmh();shown+=((v||0)-shown)*.2;
 /* the decoration moves as fast as the car, it stands still with it */
 if(!car)phase+=dt*Math.min(3,(v||0)/40);
 picture()}
/* one picture of the open dial on an empty surface */
function picture(){
 if(!W||!H)return;
 g.save();g.setTransform(1,0,0,1,0,0);g.globalCompositeOperation='source-over';g.clearRect(0,0,cv.width,cv.height);g.restore();
 if(mode==='dials'&&view!=='harita'&&!picking())draw(g,view,W,H,room(),shown)}
function run(){if(!frame&&mode)frame=requestAnimationFrame(loop)}

/* ---- screens and controls ---- */
var idleTimer=0;
var chosen=true;
function picking(){return!$('dpick').classList.contains('hide')}
function open_(){return !$('dpick').classList.contains('hide')||!$('dsearch').classList.contains('hide')||!$('dask').classList.contains('hide')||!$('dvoice').classList.contains('hide')}
/* ten seconds without a touch: only the map or the dial is left */
function touch(){if(!mode)return;root.classList.remove('idle');clearTimeout(idleTimer);
 idleTimer=setTimeout(function(){if(mode&&!open_())root.classList.add('idle');else touch()},10000)}
['pointerdown','pointermove','touchstart','touchmove','keydown','input'].forEach(function(e){addEventListener(e,touch,{passive:true,capture:true})});
function show(){
 root.classList.toggle('mapmode',mode==='map');root.dataset.view=mode==='map'?'harita':view;
 $('dname').textContent=mode==='map'?'':VIEWS.find(function(v){return v[0]===view})[1];
 $('dwhere').classList.toggle('hide',mode!=='map');$('dgrid').classList.toggle('hide',mode!=='dials');$('dswitch').classList.toggle('hide',mode!=='dials');
 $('dzero').classList.toggle('hide',!(mode==='dials'&&(view==='kokpit'||view==='motor')));soundButton();
 $('dattr').classList.toggle('hide',!(mode==='map'||MAPPED[view]));
 if(!picking()&&(mode==='map'||MAPPED[view])&&!load('mapok',false))$('dask').classList.remove('hide');else $('dask').classList.add('hide');
 soonAt=Date.now();gestures();wake();layout();picture();mapSync();lastInfo='';info();touch()}
function setView(v){view=v;save('dial',v);show()}
window.driveRoute=function(h){
 var m=h==='#map'?'map':h==='#dials'?'dials':null;
 if(m===mode){return}
 var was=mode;mode=m;window.driving=!!m;
 root.classList.toggle('hide',!m);document.body.classList.toggle('driving',!!m);
 $('dpick').classList.add('hide');$('dsearch').classList.add('hide');$('dvoice').classList.add('hide');
 if(m){if(!was){has=null;searching();mapState='';send('drive?on=1')}follow=true;followButton();
  /* the dials start with their menu; a dial is opened from it */
  chosen=m!=='dials';if(!chosen)picker();show();run()}
 else{clearTimeout(idleTimer);send('map?s=0');if(!navigating())send('drive?on=0');$('dask').classList.add('hide');mapState='';loading()}
 touched()};
/* sideways swipe: the next dial */
var sx=0,sy=0,swipe=false;
root.addEventListener('pointerdown',function(e){swipe=mode==='dials'&&!open_()&&!e.target.closest('button,input');sx=e.clientX;sy=e.clientY},true);
root.addEventListener('pointerup',function(e){if(!swipe)return;swipe=false;var dx=e.clientX-sx,dy=e.clientY-sy;
 if(Math.abs(dx)<45||Math.abs(dx)<1.4*Math.abs(dy))return;
 step(dx<0?1:-1)},true);
function step(n){var i=VIEWS.findIndex(function(v){return v[0]===view});setView(VIEWS[(i+n+VIEWS.length)%VIEWS.length][0])}
$('dback').onclick=function(){step(-1)};$('dfwd').onclick=function(){step(1)};
addEventListener('keydown',function(e){if(mode!=='dials'||open_()||(e.key!=='ArrowLeft'&&e.key!=='ArrowRight'))return;step(e.key==='ArrowRight'?1:-1)});
function picker(){
 var box=$('dtiles');box.textContent='';
 VIEWS.forEach(function(v){var b=document.createElement('button'),c=document.createElement('canvas'),n=document.createElement('span'),x=surface(c,300,170,true);
  n.textContent=v[1];b.append(c,n);b.className=v[0]===view?'on':'';
  if(MAPPED[v[0]]){x.lineCap='round';[[20,140,280,90,'#383c44',6],[120,20,190,160,'#383c44',6],[60,150,240,40,accent,7]].forEach(function(l){x.beginPath();x.moveTo(l[0],l[1]);x.lineTo(l[2],l[3]);x.strokeStyle=l[4];x.lineWidth=l[5];x.stroke()});
   var dot=function(px,py){x.beginPath();x.arc(px,py,9,0,6.2832);x.fillStyle='#fff';x.fill();ring(x,px,py,9,4,accent)};
   if(v[0]==='mercek'){ring(x,150,85,64,7,'#aeb6c4');ring(x,150,85,72,8,rgba(accent,.3));ring(x,150,85,72,3,accent);ring(x,150,85,58,4,accent,A0,A0+SPAN*.45);[0,Math.PI].forEach(function(a){ring(x,150,85,80,2,rgba(accent,.9),a-.6,a+.6)});dot(150,85)}
   else if(v[0]==='kokpit'){dot(150,90);x.fillStyle='rgba(8,9,12,.85)';x.fillRect(186,120,102,40);text(x,num(kmh()),210,140,24);x.fillStyle=accent;x.fillRect(234,132,42,4);x.fillRect(234,148,26,4)}
   else if(v[0]==='ufuk'){var hz=x.createLinearGradient(0,20,0,80);hz.addColorStop(0,'rgba(0,0,0,0)');hz.addColorStop(.5,rgba('#ff9a55',.55));hz.addColorStop(1,'rgba(0,0,0,0)');x.fillStyle=hz;x.fillRect(0,20,300,60);
    text(x,num(kmh()),150,34,44,'#fff',300);ring(x,150,235,120,8,accent,Math.PI*1.25,Math.PI*1.75)}
   else dot(240,40)}
  else{var W0=W,H0=H;W=300;H=170;draw(x,v[0],300,170,{x:150,y:v[0]==='motor'?85:85,r:70,t:4,b:4,land:true},shown);W=W0;H=H0}
  b.onclick=function(){$('dpick').classList.add('hide');chosen=true;setView(v[0])};box.appendChild(b)});
 $('dpick').classList.remove('hide')}
$('dexit').onclick=function(){location.hash=''};
$('dgrid').onclick=function(){picker();show()};
/* closing the menu goes back to the open dial, or home when none was opened yet */
$('dpclose').onclick=function(){if(chosen){$('dpick').classList.add('hide');show()}else location.hash=''};
$('dwhere').onclick=function(){
 /* no typing on the car screen while driving */
 var moving=document.body.classList.contains('car')&&rawKmh()>8;
 $('dfrom').disabled=$('dto').disabled=moving;$('dres').textContent='';
 $('dshint').textContent=moving?'Güvenlik için araç dururken arayın':'En az 3 harf yazın. Haritaya uzun basarak da varış seçebilirsiniz.';
 $('dsearch').classList.remove('hide')};
$('dsclose').onclick=function(){$('dsearch').classList.add('hide')};
function soundButton(){$('dsound').classList.toggle('hide',!(mode==='map'||route))}
$('dsound').onclick=function(){vedatVoice.panel();$('dvoice').classList.remove('hide');mapSync()};
$('dvclose').onclick=function(){$('dvoice').classList.add('hide');mapSync();touch()};
$('dvon').onclick=vedatVoice.toggle;
$('dvless').onclick=function(){vedatVoice.volume(-20)};$('dvmore').onclick=function(){vedatVoice.volume(20)};
$('dvrepeat').onclick=function(){vedatVoice.repeat(route)};
$('dvtest').onclick=vedatVoice.test;
/* a touch on the instruction says it again */
$('dturn').onclick=function(){if(route)vedatVoice.repeat(route)};
$('dclear').onclick=function(){clearRoute();$('dsearch').classList.add('hide')};
$('dfollow').onclick=function(){follow=true;followButton();camera()};
$('dzero').onclick=function(){acc.off=[acc.lat,acc.lon]};
$('dtrip').onclick=function(){newTrip();prev=null;info()};
$('dyes').onclick=function(){save('mapok',true);$('dask').classList.add('hide');mapState='';mapSync();touch()};
$('dno').onclick=function(){$('dask').classList.add('hide');if(mode==='map')location.hash='';else setView('kadran')};
/* for the arranged home screen (lay.js): the measured values, and the dials drawn into its own canvases */
window.vedatData=function(){return{kmh:kmh(),raw:rawKmh(),h:heading(),acc:fresh()?fix.accuracy:0,lat:fresh()?fix.latitude:undefined,lon:fresh()?fix.longitude:undefined,msg:has?message():''}};
window.vedatPaint=function(c,kind,w,h){var v=kmh()||0,r=Math.max(20,Math.min(w,h)/2-4),k=kind==='dial'?(MAPPED[view]?'kadran':view):kind;
 if(k==='g')gmeter(c,w/2,h/2,r);
 else if(k==='kadran')speedo(c,w/2,h/2,r,v,true);
 else draw(c,k,w,h,{x:w/2,y:k==='motor'?Math.min(h/2,r+4):h/2,r:k==='ruzgar'?Math.min(h*.6,w/3):r*.75,t:4,b:4,land:w>h},v)};
/* the buttons of the home screen's player do the work */
all('#dplay [data-d]').forEach(function(b){b.onclick=function(){var t=document.querySelector('#dock [data-cmd="'+b.dataset.d+'"]');if(t)t.click()}});
setInterval(function(){if(!mode){if(navigating()&&!document.hidden)send('drive?on=1');return}
 if(document.hidden)return;
 $('dtitle').textContent=$('mtitle').textContent;
 document.querySelector('#dplay [data-d="play"]').textContent=$('dock').classList.contains('on')?'⏸':'▶';
 info();send('drive?on=1');mapSync();send('bars?h=1&k=1')},1000);
/* a new size is the answer to the command that hides the bars, and gives a map that is being opened its final place */
addEventListener('resize',function(){if(!mode)return;layout();if(mapState==='wake')camera(true);if(window.answered)answered('bars?h=1')});
addEventListener('visibilitychange',function(){if(!document.hidden&&mode){layout();run()}});
};
