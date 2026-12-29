/* Vedat: full screen map and dials. One map engine for both, real GPS and motion sensor data only:
   what a sensor doesn't deliver is shown as "--". Uses the helpers of home.html. */
/* loaded before the page's script (a bridge call there stops the parser), started by it */
window.driveInit=function(){
var VIEWS=[['ruzgar','Rüzgâr'],['motor','Motor'],['aurora','Aurora'],['yorunge','Yörünge'],['kure','Küre'],
 ['tunel','Tünel'],['mercek','Mercek'],['kokpit','Kokpit'],['ufuk','Ufuk'],['kadran','Kadran'],['harita','Harita']];
var MAPPED={mercek:1,kokpit:1,ufuk:1,harita:1};
var STYLE='https://tiles.openfreemap.org/styles/dark';
var mode=null,view=load('dial','kokpit');
if(!VIEWS.some(function(v){return v[0]===view}))view='kokpit';

var root=document.createElement('div');root.id='drive';root.className='hide';
root.innerHTML='<div id="dmapbox"><div id="dmap"></div></div><canvas id="dcv"></canvas>'+
 '<div id="dmsg" class="hide"></div>'+
 '<div id="dturn" class="hide"><b></b><span></span><small></small></div>'+
 '<div id="dtop" class="ctrl"><button id="dexit" aria-label="Ana sayfaya dön">✕</button><button id="dwhere">📍 Nereye?</button><span id="dswitch"><button id="dback" aria-label="Önceki kadran">‹</button><b id="dname"></b><button id="dfwd" aria-label="Sonraki kadran">›</button></span></div>'+
 '<div id="dside" class="ctrl"><button id="dfollow" class="hide" aria-label="Konumuma dön">◎</button><button id="dzero" aria-label="G göstergesini sıfırla">G=0</button><button id="dtrip" aria-label="Yolculuğu sıfırla">↺</button></div>'+
 '<div id="dinfo"></div><div id="dattr">OpenFreeMap © OpenMapTiles · © OpenStreetMap</div>'+
 '<div id="dplay" class="ctrl"><span id="dtitle"></span><button data-d="prev" aria-label="Önceki">⏮</button><button data-d="play" aria-label="Oynat veya duraklat">▶</button><button data-d="next" aria-label="Sonraki">⏭</button><button id="dgrid" aria-label="Kadran seç">▦</button></div>'+
 '<div id="dpick" class="hide"><div class="dhead"><h2>Kadranlar</h2><button id="dpclose" aria-label="Kapat">✕</button></div><div id="dtiles"></div></div>'+
 '<div id="dsearch" class="hide"><div class="dhead"><h2>Rota oluştur</h2><button id="dsclose" aria-label="Kapat">✕</button></div>'+
  '<input id="dfrom" placeholder="Başlangıç: Konumum" autocomplete="off"><input id="dto" placeholder="Varış: nereye?" autocomplete="off">'+
  '<p id="dshint"></p><div id="dres"></div><button id="dclear" class="hide">Rotayı kaldır</button><small>Arama: Photon · Rota: OSRM (FOSSGIS) · Veri © OpenStreetMap · Harita hatası bildirmek için: openstreetmap.org/fixthemap</small></div>'+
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
function kmh(){return fresh()&&speed!==null?speed:null}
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
 fix=c;fixTime=now;
 if(mode){onPosition(here);info()}};
window.vedatStatus=function(o){has=o};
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
 try{if(body===null)throw 0;w.ok(JSON.parse(body))}catch(e){w.fail()}};

/* ---- texts ---- */
var DIRS=['K','KD','D','GD','G','GB','B','KB'];
function dirName(){var h=heading();return h===null?(has&&!has.compass?'yok':'--'):DIRS[Math.round(h/45)%8]}
function km(m){return m<1000?Math.round(m)+' m':(m/1000).toFixed(1).replace('.',',')+' km'}
function duration(){if(!trip.start)return'0 dk';var m=Math.floor((Date.now()-trip.start)/60000);return m<60?m+' dk':Math.floor(m/60)+' sa '+m%60+' dk'}
function altitude(){return fresh()&&fix.altitude!==null&&fix.altitude!==undefined?Math.round(fix.altitude)+' m':'--'}
function num(v){return v===null?'--':v}
function message(){
 if(mode==='map'||MAPPED[view]){if(mapError)return mapError}
 if(!has)return'Telefonun GPS ve sensör verisi alınamıyor';
 if(has.loc==='perm')return'Konum izni yok · telefonda Ayarlar, Uygulamalar, Vedat, İzinler, Konum (tam konum)';
 if(has.loc==='none')return'GPS kullanılamıyor: bu cihazda GPS yok';
 if(has.loc==='off'&&!fresh())return'GPS verisi yok · telefonun konumunu açın';
 if(!fix)return'GPS konumu bekleniyor…';
 if(!fresh())return'GPS sinyali kayboldu';
 if(fix.net)return'GPS sinyali yok · yaklaşık konum gösteriliyor, hız ölçülemiyor';
 return''}
var lastInfo='';
function info(){
 var m=message(),el=$('dmsg');el.textContent=m;el.classList.toggle('hide',!m);
 var cells=mode==='map'||view==='harita'?[['Hız',num(kmh())+' km/s'],['Yön',dirName()],['Yol',km(trip.dist)],['Süre',duration()]]:
  [['Yolculuk',km(trip.dist)],['Yön',dirName()],['Süre',duration()],['Rakım',altitude()]];
 var html=cells.map(function(c){return'<div><small>'+c[0]+'</small><b>'+c[1]+'</b></div>'}).join('');
 if(html!==lastInfo){lastInfo=html;$('dinfo').innerHTML=html}
 turnInfo()}

/* ---- the one map ---- */
var map=null,marker=null,mapError='',follow=true,loading=false,styled=false,askedLib=false;
function lib(done){
 if(window.maplibregl)return done();
 if(askedLib)return;askedLib=true;
 var css=document.createElement('link');css.rel='stylesheet';css.href='maplibre/maplibre-gl.css';document.head.appendChild(css);
 var s=document.createElement('script');s.src='maplibre/maplibre-gl.js';
 s.onload=done;s.onerror=function(){askedLib=false;mapError='Harita kütüphanesi bu sürümde yok';s.remove();info()};
 document.head.appendChild(s)}
/* darker than the ready made style: near black ground, grey roads, readable names */
function darken(){
 map.getStyle().layers.forEach(function(l){
  var id=l.id,src=l['source-layer']||'';
  function set(k,v){try{map.setPaintProperty(id,k,v)}catch(e){}}
  if(l.type==='background')set('background-color','#0b0c0e');
  else if(l.type==='fill')set('fill-color',src==='water'?'#0f1722':src==='building'?'#17191d':'#0e0f11');
  else if(l.type==='line'&&src==='transportation')set('line-color',/casing|outline/.test(id)?'#07080a':/motorway|major|trunk|primary/.test(id)?'#5d646f':'#383c44');
  else if(l.type==='symbol'&&/^(place|transportation_name|water_name)$/.test(src)){
   set('text-color',src==='place'?'#f2f4f8':'#c9ced8');set('text-halo-color','#050607');set('text-halo-width',1.4);
   if(!/shield|ref/.test(id))try{map.setLayoutProperty(id,'text-field',['coalesce',['get','name:tr'],['get','name']])}catch(e){}}})}
function startMap(){
 if(map||loading||!load('mapok',false))return;
 loading=true;mapError='';
 lib(function(){
  loading=false;if(map||!mode)return;
  try{map=new maplibregl.Map({container:'dmap',style:STYLE,center:fix?[fix.longitude,fix.latitude]:[35.2,39],zoom:fix?16.5:5,pitch:fix?55:0,attributionControl:false,fadeDuration:0})}
  catch(e){mapError='Bu cihaz haritayı çizemiyor (WebGL yok)';info();return}
  var arrow=document.createElement('div');arrow.className='darrow';arrow.innerHTML='<svg viewBox="0 0 40 40"><path d="M20 4L32 34L20 28L8 34Z"/></svg>';
  marker=new maplibregl.Marker({element:arrow,rotationAlignment:'map',pitchAlignment:'map'});
  if(fix)marker.setLngLat([fix.longitude,fix.latitude]).addTo(map);
  /* the map stays hidden until it has its dark colours */
  map.on('style.load',function(){darken();styled=true;mapError='';$('dmap').classList.add('ready');drawRoute();camera();info()});
  map.on('error',function(){if(!styled){mapError='Harita indirilemedi · internet bağlantısını kontrol edin';info()}});
  map.on('dragstart',function(e){if(e.originalEvent){follow=false;$('dfollow').classList.remove('hide')}});
  map.on('contextmenu',function(e){if(mode!=='map')return;setEnd('to',{p:[e.lngLat.lng,e.lngLat.lat],name:'Haritada seçilen nokta'})});
  gestures();layout()})}
addEventListener('online',function(){if(map&&!styled)map.setStyle(STYLE);if(dest&&!route)findRoute(true)});
/* in the dials a finger swipes to the next dial, the map only follows the car */
function gestures(){if(!map)return;var on=mode==='map';
 ['dragPan','scrollZoom','touchZoomRotate','doubleClickZoom','touchPitch','dragRotate'].forEach(function(k){if(map[k])map[k][on?'enable':'disable']()});
 if(!on){follow=true;$('dfollow').classList.add('hide')}}
function padding(){
 var v=mode==='map'?'harita':view,land=W>H;
 if(v==='kokpit')return land?{top:H*.2,right:W*.36,left:0,bottom:0}:{top:H*.08,bottom:H*.34,left:0,right:0};
 if(v==='mercek')return{top:0,bottom:0,left:0,right:0};
 return{top:H*.3,bottom:0,left:0,right:0}}
function camera(){
 if(!map||!follow||!fix)return;
 var h=heading(),v=kmh()||0;
 map.easeTo({center:[fix.longitude,fix.latitude],bearing:h===null?map.getBearing():h,pitch:view==='ufuk'&&mode==='dials'?60:55,
  zoom:v>90?15:v>50?15.8:16.6,padding:padding(),duration:900,essential:true})}
function onPosition(here){
 if(marker){marker.setLngLat(here);if(map&&!marker._map)marker.addTo(map);var h=heading();if(h!==null)marker.setRotation(h)}
 guide(here);camera()}

/* ---- search and route ---- */
var rTimer=0,start=null,dest=null,route=null,routeAt=0,routeGen=0,offCount=0,routeNote='';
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
 $('dsearch').classList.add('hide');touch();route=null;drawRoute();findRoute(true)}
function findRoute(fit){
 if(!dest)return;var from=start?start.p:fix?[fix.longitude,fix.latitude]:null;
 if(!from){routeNote='Rota için GPS konumu bekleniyor';turnInfo();return}
 if(Date.now()-routeAt<3000){clearTimeout(rTimer);rTimer=setTimeout(function(){findRoute(fit)},3000);return}
 routeAt=Date.now();var gen=++routeGen;routeNote='Rota hesaplanıyor…';turnInfo();
 net('&k=route&c='+from[0].toFixed(6)+','+from[1].toFixed(6)+';'+dest.p[0].toFixed(6)+','+dest.p[1].toFixed(6))
 .then(function(o){
  if(gen!==routeGen)return;
  if(o.code!=='Ok'||!o.routes.length){route=null;routeNote='Bu iki nokta arasında yol bulunamadı';drawRoute();turnInfo();return}
  setRoute(o.routes[0]);
  if(fit&&map&&styled&&(start||!(kmh()>5))){follow=false;$('dfollow').classList.remove('hide');
   var b=route.line.reduce(function(b,p){return[[Math.min(b[0][0],p[0]),Math.min(b[0][1],p[1])],[Math.max(b[1][0],p[0]),Math.max(b[1][1],p[1])]]},[route.line[0],route.line[0]]);
   map.fitBounds(b,{padding:70,pitch:0,bearing:0,duration:800})}
 }).catch(function(){if(gen===routeGen){routeNote='Rota alınamadı · internet bağlantısını kontrol edin';turnInfo()}})}
function setRoute(r){
 var line=r.geometry.coordinates,along=[0];
 for(var i=1;i<line.length;i++)along.push(along[i-1]+meters(line[i-1],line[i]));
 var steps=[],from=0;
 (r.legs[0].steps||[]).forEach(function(s){var best=from,bd=1e12;
  for(var i=from;i<line.length;i++){var d=meters(line[i],s.maneuver.location);if(d<bd){bd=d;best=i}if(bd<5&&d>60)break}
  from=best;steps.push({at:along[best],text:maneuver(s),road:s.name||''})});
 route={line:line,along:along,total:along[along.length-1],time:r.duration,dist:r.distance,steps:steps,here:0};
 offCount=0;routeNote='';$('dclear').classList.remove('hide');drawRoute();if(fix&&!start)guide([fix.longitude,fix.latitude]);turnInfo()}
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
 if(offCount>=3&&Date.now()-routeAt>10000){offCount=0;findRoute(false)}
 if(route.total-best<30&&bd<60){routeNote='Hedefe vardınız';clearRoute(true)}
 turnInfo()}
function turnInfo(){
 var box=$('dturn'),b=box.children[0],t=box.children[1],s=box.children[2];
 box.classList.toggle('hide',!route&&!routeNote);if(!route){b.textContent=routeNote;t.textContent=s.textContent='';return}
 var left=Math.max(0,route.total-route.here),sec=route.time*left/(route.total||1),eta=new Date(Date.now()+sec*1000),
  next=route.steps.find(function(x){return x.at>route.here+8});
 b.textContent=!start&&next?km(next.at-route.here)+' · '+next.text:'→ '+dest.name;
 t.textContent=!start&&next&&next.road?next.road:'';
 s.textContent=km(left)+' · '+Math.max(1,Math.round(sec/60))+' dk · varış '+('0'+eta.getHours()).slice(-2)+':'+('0'+eta.getMinutes()).slice(-2)+(routeNote?' · '+routeNote:'')}
function drawRoute(){
 if(!map||!styled)return;
 var data={type:'Feature',properties:{},geometry:{type:'LineString',coordinates:route?route.line:[]}};
 if(map.getSource('route')){map.getSource('route').setData(data);map.setPaintProperty('route','line-color',accent);return}
 map.addSource('route',{type:'geojson',data:data});
 map.addLayer({id:'route-case',type:'line',source:'route',layout:{'line-cap':'round','line-join':'round'},paint:{'line-color':'#000','line-width':11}});
 map.addLayer({id:'route',type:'line',source:'route',layout:{'line-cap':'round','line-join':'round'},paint:{'line-color':accent,'line-width':7}})}
function clearRoute(keepNote){route=null;dest=null;start=null;routeGen++;if(!keepNote)routeNote='';
 $('dfrom').value=$('dto').value='';$('dclear').classList.add('hide');drawRoute();turnInfo();
 if(keepNote)setTimeout(function(){routeNote='';turnInfo()},8000)}

/* ---- drawing ---- */
var shown=0,phase=0,last=0,frame=0,dots=[];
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
   var cells=[['Ortalama',trip.moving>5?Math.round(trip.dist/trip.moving*3.6)+' km/s':'--'],['En yüksek',trip.max?trip.max+' km/s':'--'],['G kuvveti',f?f.v.toFixed(2).replace('.',',')+' G':has&&!has.acc?'yok':'--'],['Rakım',altitude()]];
   var gx=land?W*.52:16,gw=land?W*.46:W-32,gy=land?m.t+4:sy+sr+10,ch=Math.max(34,Math.min(64,((H-m.b-gy)-30)/2-8));
   cells.forEach(function(cl,i){var cx=gx+(i%2)*(gw/2)+gw/4,cy=gy+Math.floor(i/2)*(ch+8)+ch/2;c.fillStyle=rgba(accent,.12);c.fillRect(cx-gw/4+4,cy-ch/2,gw/2-8,ch);
     text(c,cl[0],cx,cy-ch*.22,Math.min(13,ch*.26),'#9aa3b5',600);text(c,cl[1],cx,cy+ch*.18,Math.min(22,ch*.38))});
   var ny=gy+2*(ch+8)+8;text(c,'Motor sıcaklığı, devir ve turbo için araçtan veri (OBD-II) gerekir;',gx+gw/2,ny,Math.min(12,gw/32),'#9aa3b5',600);text(c,'bu sürümde yoktur.',gx+gw/2,ny+15,Math.min(12,gw/32),'#9aa3b5',600)}
 else if(v==='mercek'){var R=lens(m);ring(c,x,y,R+4,8,'#aeb6c4');ring(c,x,y,R+16,6,'rgba(255,255,255,.12)',A0,A0+SPAN);ring(c,x,y,R+16,6,accent,A0,A0+Math.max(.001,SPAN*Math.min(1,speedNow/240)));
   c.fillStyle='rgba(5,7,12,.8)';c.fillRect(x-R*.3,y+R*.45,R*.6,R*.4);text(c,kmh()===null?'--':Math.round(speedNow),x,y+R*.6,R*.24);text(c,'km/s',x,y+R*.77,R*.08,'#9aa3b5')}
 else if(v==='kokpit'){if(m.land){var br=Math.min((H-m.t-m.b)/2,W*.2),bx=W-br-64,by=m.t+br;speedo(c,bx,by,br,speedNow,true);gmeter(c,bx-br-br*.55-6,by+br*.42,br*.56)}
   else{var gr2=Math.min(W/4-8,(H-m.t-m.b)*.2),cy2=H-m.b-gr2-8;speedo(c,W/4,cy2,gr2,speedNow,true);gmeter(c,W*3/4,cy2,gr2)}}
 else if(v==='ufuk'){var hy=m.t+(m.land?52:90),lg=c.createLinearGradient(0,hy-60,0,hy+60);lg.addColorStop(0,'rgba(0,0,0,0)');lg.addColorStop(.5,rgba('#ff9a55',.45));lg.addColorStop(1,'rgba(0,0,0,0)');c.fillStyle=lg;c.fillRect(0,hy-60,W,120);
   text(c,kmh()===null?'--':Math.round(speedNow),x,m.t+(m.land?26:40),m.land?56:80,'#fff',300);text(c,'km/s',x,hy+(m.land?6:4),13,'#cdd3df',600);
   var ar=Math.min(W*.46,H*.5),ay=H-m.b+ar*.55;ring(c,x,ay,ar,10,'rgba(255,255,255,.14)',Math.PI*1.2,Math.PI*1.8);ring(c,x,ay,ar,10,accent,Math.PI*1.2,Math.PI*1.2+Math.max(.001,Math.PI*.6*Math.min(1,speedNow/240)));
   [0,60,120,180,240].forEach(function(n){var a=Math.PI*(1.2+.6*n/240);text(c,n,x+Math.cos(a)*(ar+18),ay+Math.sin(a)*(ar+18),11,'#cdd3df',600)})}}
function lens(m){return Math.max(60,Math.min(W/2-28,(H-m.t-m.b)/2-22))}
function layout(){
 var w=root.clientWidth,h=root.clientHeight;if(!w||!h)return;
 var d=Math.min(2,window.devicePixelRatio||1);W=w;H=h;
 if(cv.width!==Math.round(w*d)||cv.height!==Math.round(h*d)){cv.width=Math.round(w*d);cv.height=Math.round(h*d)}
 g.setTransform(d,0,0,d,0,0);
 var box=$('dmapbox'),st=box.style,m=room();
 if(mode==='dials'&&view==='mercek'){var R=lens(m);st.left=(m.x-R)+'px';st.top=(m.y-R)+'px';st.width=st.height=2*R+'px';st.borderRadius='50%'}
 else{st.left=st.top='0';st.width=w+'px';st.height=h+'px';st.borderRadius='0'}
 box.style.visibility=mode==='map'||MAPPED[view]?'visible':'hidden';
 if(map){map.resize();camera()}}
function loop(t){
 if(!mode||document.hidden){frame=0;return}
 frame=requestAnimationFrame(loop);
 var car=document.body.classList.contains('car'),step=car?50:33;
 if(t-last<step)return;var dt=Math.min(.1,(t-last)/1000);last=t;
 var v=kmh();shown+=((v||0)-shown)*.2;
 /* the decoration moves as fast as the car, it stands still with it */
 if(!car)phase+=dt*Math.min(3,(v||0)/40);
 g.clearRect(0,0,W,H);
 if(mode==='dials'&&view!=='harita')draw(g,view,W,H,room(),shown)}
function run(){if(!frame&&mode)frame=requestAnimationFrame(loop)}

/* ---- screens and controls ---- */
var idleTimer=0;
function open_(){return !$('dpick').classList.contains('hide')||!$('dsearch').classList.contains('hide')||!$('dask').classList.contains('hide')}
/* ten seconds without a touch: only the map or the dial is left */
function touch(){if(!mode)return;root.classList.remove('idle');clearTimeout(idleTimer);
 idleTimer=setTimeout(function(){if(mode&&!open_())root.classList.add('idle');else touch()},10000)}
['pointerdown','pointermove','touchstart','touchmove','keydown','input'].forEach(function(e){addEventListener(e,touch,{passive:true,capture:true})});
function show(){
 root.classList.toggle('mapmode',mode==='map');root.dataset.view=mode==='map'?'harita':view;
 $('dname').textContent=mode==='map'?'':VIEWS.find(function(v){return v[0]===view})[1];
 $('dwhere').classList.toggle('hide',mode!=='map');$('dgrid').classList.toggle('hide',mode!=='dials');$('dswitch').classList.toggle('hide',mode!=='dials');
 $('dzero').classList.toggle('hide',!(mode==='dials'&&(view==='kokpit'||view==='motor')));
 $('dattr').classList.toggle('hide',!(mode==='map'||MAPPED[view]));
 if((mode==='map'||MAPPED[view])&&!load('mapok',false))$('dask').classList.remove('hide');else $('dask').classList.add('hide');
 gestures();layout();startMap();lastInfo='';info();touch()}
function setView(v){view=v;save('dial',v);show()}
window.driveRoute=function(h){
 var m=h==='#map'?'map':h==='#dials'?'dials':null;
 if(m===mode){return}
 var was=mode;mode=m;window.driving=!!m;
 root.classList.toggle('hide',!m);document.body.classList.toggle('driving',!!m);
 $('dpick').classList.add('hide');$('dsearch').classList.add('hide');
 if(m){if(!was){has=null;send('drive?on=1')}follow=true;$('dfollow').classList.add('hide');show();run()}
 else{clearTimeout(idleTimer);send('drive?on=0');$('dask').classList.add('hide')}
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
 VIEWS.forEach(function(v){var b=document.createElement('button'),c=document.createElement('canvas'),n=document.createElement('span'),x=c.getContext('2d');
  c.width=300;c.height=170;n.textContent=v[1];b.append(c,n);b.className=v[0]===view?'on':'';
  if(MAPPED[v[0]]){x.lineCap='round';[[20,140,280,90,'#383c44',6],[120,20,190,160,'#383c44',6],[60,150,240,40,accent,7]].forEach(function(l){x.beginPath();x.moveTo(l[0],l[1]);x.lineTo(l[2],l[3]);x.strokeStyle=l[4];x.lineWidth=l[5];x.stroke()});
   if(v[0]==='mercek')ring(x,150,85,70,8,'#aeb6c4');if(v[0]==='kokpit'){speedo(x,235,100,58,shown,true);gmeter(x,65,110,45)}if(v[0]==='ufuk')text(x,num(kmh()),150,35,44,'#fff',300)}
  else{var W0=W,H0=H;W=300;H=170;draw(x,v[0],300,170,{x:150,y:v[0]==='motor'?85:85,r:70,t:4,b:4,land:true},shown);W=W0;H=H0}
  b.onclick=function(){$('dpick').classList.add('hide');setView(v[0])};box.appendChild(b)});
 $('dpick').classList.remove('hide')}
$('dexit').onclick=function(){location.hash=''};
$('dgrid').onclick=picker;$('dpclose').onclick=function(){$('dpick').classList.add('hide')};
$('dwhere').onclick=function(){
 /* no typing on the car screen while driving */
 var moving=document.body.classList.contains('car')&&kmh()>8;
 $('dfrom').disabled=$('dto').disabled=moving;$('dres').textContent='';
 $('dshint').textContent=moving?'Güvenlik için araç dururken arayın':'En az 3 harf yazın. Haritaya uzun basarak da varış seçebilirsiniz.';
 $('dsearch').classList.remove('hide')};
$('dsclose').onclick=function(){$('dsearch').classList.add('hide')};
$('dclear').onclick=function(){clearRoute();$('dsearch').classList.add('hide')};
$('dfollow').onclick=function(){follow=true;this.classList.add('hide');camera()};
$('dzero').onclick=function(){acc.off=[acc.lat,acc.lon]};
$('dtrip').onclick=function(){newTrip();prev=null;info()};
$('dyes').onclick=function(){save('mapok',true);$('dask').classList.add('hide');startMap();touch()};
$('dno').onclick=function(){$('dask').classList.add('hide');if(mode==='map')location.hash='';else setView('kadran')};
/* the buttons of the home screen's player do the work */
all('#dplay [data-d]').forEach(function(b){b.onclick=function(){var t=document.querySelector('#dock [data-cmd="'+b.dataset.d+'"]');if(t)t.click()}});
setInterval(function(){if(!mode||document.hidden)return;
 $('dtitle').textContent=$('mtitle').textContent;
 document.querySelector('#dplay [data-d="play"]').textContent=$('dock').classList.contains('on')?'⏸':'▶';
 info();send('bars?h=1');send('drive?on=1')},1000);
addEventListener('resize',function(){if(mode)layout()});
addEventListener('visibilitychange',function(){if(!document.hidden&&mode){layout();run()}});
};
