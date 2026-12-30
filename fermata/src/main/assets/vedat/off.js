/* Vedat: "Çevrimdışı Haritalarım". Choosing and managing the areas; VedatOffline.java downloads them.
   One tap downloads one area: OpenFreeMap allows downloads the user starts, each up to 3000 tiles and 50 MB. */
/* loaded before the page's script (a bridge call there stops the parser), started by it */
window.offInit=function(){
var PART=2000;
var root=null,data={regions:[],free:0,online:true,busy:false},il=null,picked={},confirming=null,query='',asked=0;
function $(i){return document.getElementById(i)}
function el(tag,cls,text){var e=document.createElement(tag);if(cls)e.className=cls;if(text!==undefined)e.textContent=text;return e}
function button(text,fn,cls){var b=el('button',cls,text);b.onclick=fn;return b}
function mb(n){return n>=1e9?(n/1e9).toFixed(1).replace('.',',')+' GB':Math.max(0,n/1e6).toFixed(n<1e7?1:0).replace('.',',')+' MB'}
function say(t){if($('offmsg'))$('offmsg').textContent=t}
/* how many map tiles cover a box, at all the zoom levels that are saved */
function tiles(b){
 var n=0;for(var z=5;z<=14;z++){var k=Math.pow(2,z),x=function(lon){return Math.floor((lon+180)/360*k)},y=function(lat){var r=lat*Math.PI/180;return Math.floor((1-Math.log(Math.tan(r)+1/Math.cos(r))/Math.PI)/2*k)};
  n+=(x(b[2])-x(b[0])+1)*(y(b[1])-y(b[3])+1)}
 return n}
/* a district too big for one download is cut in halves along its longer side */
function cut(b,limit){
 if(tiles(b)<=limit)return[b];
 var wide=(b[2]-b[0])*Math.cos(b[1]*Math.PI/180)>b[3]-b[1],m=wide?(b[0]+b[2])/2:(b[1]+b[3])/2;
 return cut(wide?[b[0],b[1],m,b[3]]:[b[0],b[1],b[2],m],limit).concat(cut(wide?[m,b[1],b[2],b[3]]:[b[0],m,b[2],b[3]],limit))}
function parts(code,name,d){
 /* made smaller each time a download ran into the 50 MB limit */
 var level=load('off.split',{})[code+'/'+d[0]]||0,list=cut(d.slice(1),Math.max(150,PART>>level));
 return list.map(function(b,i){var many=list.length>1;
  return{id:code+'/'+d[0]+(many?'/'+(i+1)+'-'+list.length:''),name:name+' · '+d[0]+(many?' ('+(i+1)+'/'+list.length+')':''),b:b,tiles:tiles(b)}})}
function cmd(what,x){send('off?do='+what+(x?'&id='+encodeURIComponent(x.id)+(x.b?'&name='+encodeURIComponent(x.name)+'&b='+x.b.map(function(v){return v.toFixed(4)}).join(','):''):''))}
/* the area of a saved copy, found again from its id to update it */
function partOf(id){
 var p=id.split('/'),a=(window.VEDAT_TR||[]).find(function(i){return i[0]===p[0]}),d=a&&a[2].find(function(x){return x[0]===p[1]});
 return d?parts(a[0],a[1],d).find(function(x){return x.id===id})||null:null}
function saved(id){return data.regions.find(function(r){return r.id===id})}
function regionBox(r){
 var box=el('div','offbox');box.appendChild(el('b','',r.name));
 box.appendChild(el('small','',r.done?'İndirildi · '+mb(r.bytes)+' · '+new Date(r.at).toLocaleDateString('tr-TR'):(r.running?'İndiriliyor':'Yarım kaldı')+' · %'+r.percent+' · '+mb(r.bytes)));
 if(!r.done){var bar=el('div','offbar'),i=el('i');i.style.width=r.percent+'%';bar.appendChild(i);box.appendChild(bar)}
 var acts=el('div','acts');
 if(!r.done)acts.appendChild(r.running?button('Duraklat',function(){cmd('pause')}):button('Devam et',function(){say('');cmd('resume',{id:r.id})},'go'));
 if(r.done){var p=partOf(r.id);if(p)acts.appendChild(button('Güncelle',function(){say('Güncelleniyor: yeni kopya tamamlanınca eskisi silinir');cmd('update',p)}))}
 var sure=false,del=button('Sil',function(){if(!sure){sure=true;del.textContent='Silmek için tekrar dokunun';return}cmd('delete',{id:r.id})});
 acts.appendChild(del);box.appendChild(acts);return box}
function partBox(p){
 var box=el('div','offbox'),r=saved(p.id);box.appendChild(el('b','',p.name));
 box.appendChild(el('small','','Yaklaşık '+mb(p.tiles*12e3)+' – '+mb(Math.min(50e6,p.tiles*45e3))+' (kaba tahmin) · '+p.tiles+' döşeme'));
 var acts=el('div','acts');
 if(r)acts.appendChild(el('small','',r.done?'Zaten indirildi ✓':'Yukarıdaki listede'));
 else if(confirming===p.id){
  if(p.tiles*12e3>data.free)box.appendChild(el('small','','Depolama alanı yetmeyebilir'));
  acts.appendChild(button('İndirmeyi onayla',function(){confirming=null;say('İndirme hazırlanıyor… Uygulamayı açık tutun.');cmd('start',p);draw()},'go'));
  acts.appendChild(button('Vazgeç',function(){confirming=null;draw()}))}
 else{var b=button('İndir',function(){confirming=p.id;draw()});b.disabled=data.busy||!data.online;acts.appendChild(b)}
 box.appendChild(acts);return box}
function draw(){
 if(!root||root.dataset.car)return;
 var top=root.scrollTop,list=$('offlist');list.textContent='';
 var total=data.regions.reduce(function(s,r){return s+(r.bytes||0)},0);
 $('offspace').textContent='Haritalar: '+mb(total)+' (ortak parçalar tekrar sayılabilir) · Boş alan: '+mb(data.free)+(data.online?'':' · İnternet yok');
 data.regions.slice().sort(function(a,b){return a.name.localeCompare(b.name,'tr')}).forEach(function(r){list.appendChild(regionBox(r))});
 if(!data.regions.length)list.appendChild(el('p','','Henüz indirilmiş harita yok.'));
 var pick=$('offpick');pick.textContent='';
 if(!window.VEDAT_TR){pick.appendChild(el('p','','İl listesi yükleniyor…'));return}
 var grid=el('div','offgrid');
 if(!il){
  var fold=function(s){return s.toLocaleLowerCase('tr')};
  VEDAT_TR.filter(function(a){return!query||fold(a[1]).indexOf(fold(query))>=0}).sort(function(a,b){return a[1].localeCompare(b[1],'tr')}).forEach(function(a){grid.appendChild(button(a[1],function(){il=a;draw()}))});
  $('offq').classList.remove('hide');$('offhead').textContent='İL SEÇİN'}
 else{
  $('offq').classList.add('hide');$('offhead').textContent=il[1].toLocaleUpperCase('tr')+' · İLÇE SEÇİN';
  pick.appendChild(button('‹ İller',function(){il=null;confirming=null;draw()}));pick.appendChild(el('p','','Bir veya birkaç ilçeye dokunun. Her biri için ayrı ayrı indirme onayı verilir.'));
  il[2].slice().sort(function(a,b){return a[0].localeCompare(b[0],'tr')}).forEach(function(d){var k=il[0]+'/'+d[0];
   grid.appendChild(button(d[0],function(){if(picked[k])delete picked[k];else picked[k]=[il[0],il[1],d];draw()},picked[k]?'on':''))})}
 pick.appendChild(grid);
 var keys=Object.keys(picked),chosen=$('offchosen');chosen.textContent='';
 if(keys.length)chosen.appendChild(el('h4','','SEÇİLEN BÖLGELER'));
 keys.forEach(function(k){parts.apply(null,picked[k]).forEach(function(p){chosen.appendChild(partBox(p))})});
 if(keys.length)chosen.appendChild(button('Seçimi temizle',function(){picked={};confirming=null;draw()}));
 root.scrollTop=top}
window.vedatOffline=function(o){data=o;draw()};
window.vedatOfflineProgress=function(r){var i=data.regions.findIndex(function(x){return x.id===r.id});if(i<0)data.regions.push(r);else data.regions[i]=r;data.busy=true;say('');draw()};
window.vedatOfflineError=function(t){say(t);cmd('list')};
window.vedatOfflineLimit=function(id){
 var k=id.split('/').slice(0,2).join('/'),s=load('off.split',{});s[k]=(s[k]||0)+1;save('off.split',s);
 say('Bu parça 50 MB sınırını aşıyordu; indirme durduruldu ve bölge daha küçük parçalara ayrıldı. Parçaları tek tek indirin.');draw()};
function open(){
 root=el('div');root.id='offm';document.documentElement.appendChild(root);
 if(document.body.classList.contains('car')){root.dataset.car=1;
  root.innerHTML='<h2>Çevrimdışı Haritalarım</h2><p>Haritalar telefondan indirilir ve araç ekranında da kullanılır. Araç park hâlindeyken telefondan: Ayarlar, Çevrimdışı Haritalarım.</p>';
  root.appendChild(button('Ana sayfaya dön',function(){location.hash=''}));return}
 root.innerHTML='<h2>Çevrimdışı Haritalarım</h2><p id="offspace"></p><div id="offmsg"></div><h4>İNDİRİLENLER</h4><div id="offlist"></div><div id="offchosen"></div><h4 id="offhead">İL SEÇİN</h4><input id="offq" placeholder="İl ara" autocomplete="off"><div id="offpick"></div>'+
  '<p>Harita: OpenFreeMap © OpenMapTiles · veriler ve il/ilçe sınırları © OpenStreetMap katkıcıları (ODbL). Bölgeler sınırı saran dikdörtgen olarak indirilir. Adres araması ve rota internetsiz çalışmaz. İndirme mobil veri kullanabilir.</p>';
 root.appendChild(button('Geri',function(){history.back()}));
 $('offq').oninput=function(){query=this.value.trim();draw()};
 if(!window.VEDAT_TR){var s=document.createElement('script');s.src='tr-ilce.js';s.onload=draw;document.head.appendChild(s)}
 draw();cmd('list')}
function page(){
 var on=location.hash==='#offline';
 if(on&&!root)open();else if(!on&&root){root.remove();root=null;confirming=null}}
addEventListener('hashchange',page);
/* a download goes on when the page is left; on coming back the list shows where it is */
setInterval(function(){if(root&&!root.dataset.car&&!document.hidden&&Date.now()-asked>3000){asked=Date.now();if(data.busy)cmd('list')}},1000);
setTimeout(page,0);
};
