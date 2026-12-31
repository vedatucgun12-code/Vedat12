/* Vedat: spoken Turkish guidance. The words come from the steps of the OSRM route the app already
   uses (drive.js); the phone's own text to speech reads them (VedatVoice.java). */
(function(){
var MARKS=[100,500,1000];
var ORD=['','birinci','ikinci','üçüncü','dördüncü','beşinci','altıncı','yedinci','sekizinci','dokuzuncu','onuncu'];
var DIR={left:'sola dönün',right:'sağa dönün','slight left':'hafif sola dönün','slight right':'hafif sağa dönün',
 'sharp left':'keskin sola dönün','sharp right':'keskin sağa dönün',uturn:'U dönüşü yapın',straight:'düz devam edin'};
function side(m){return/left/.test(m)?'sol':/right/.test(m)?'sağ':''}
/* what is said for one step; null: nothing has to be done there */
function phrase(s){var t=s.maneuver.type,m=s.maneuver.modifier||'',k=side(m);
 if(t==='depart'||t==='notification'||t==='exit roundabout'||t==='exit rotary')return null;
 if(t==='arrive')return'hedefinize ulaşacaksınız'+(k?', hedefiniz '+k+'da':'');
 if(t==='roundabout'||t==='rotary'){var n=s.maneuver.exit;return n?'kavşaktan '+(ORD[n]||n+' numaralı')+' çıkışı kullanın':'kavşağa girin'}
 if(t==='fork')return'yol ayrımında '+(k?k+'dan':'düz')+' devam edin';
 if(t==='off ramp')return(k?k+'daki ':'')+'çıkıştan ayrılın';
 if(t==='on ramp')return(k?k+'daki ':'')+'bağlantı yoluna girin';
 if(t==='merge')return(k?k+'dan ':'')+'yola katılın';
 if((t==='new name'||t==='continue')&&(!m||m==='straight'||(t==='new name'&&/slight/.test(m))))return null;
 var d=DIR[m]||'devam edin';
 if(t==='end of road')return'yolun sonunda '+d;
 if(t==='turn'&&m==='straight')return'kavşaktan düz devam edin';
 return d}
function cap(s){return s.charAt(0).toLocaleUpperCase('tr')+s.slice(1)}
function distance(d,mark){if(mark&&Math.abs(d-mark)<=mark*.15)d=mark;else d=d>=100?Math.round(d/50)*50:Math.max(10,Math.round(d/10)*10);
 return d>=1000?(Math.round(d/100)/10).toString().replace('.',',')+' kilometre':d+' metre'}
function nextStep(r){for(var i=0;i<r.steps.length;i++){var s=r.steps[i];if(s.say&&s.at>r.here+8)return i}return-1}
function sentence(r,i,mark){var s=r.steps[i],d=s.at-r.here,
  t=d<40&&!/^hedef/.test(s.say)?'Şimdi '+s.say:distance(d,mark)+' sonra '+s.say;
 /* two turns close together are told together */
 var n=r.steps.slice(i+1).find(function(x){return x.say});
 if(mark===100&&n&&n.at-s.at<150)t+=', ardından '+n.say;
 return cap(t)}
/* The announcement that is due now, or ''. Each of 1000, 500 and 100 m is said once per step; a mark
   that was already passed when the step came up is not said again. */
function due(r,speed){
 var i=nextStep(r);if(i<0)return'';
 var d=r.steps[i].at-r.here,lead=(speed||0)/3.6*1.5,
  mark=MARKS.find(function(m){return d<=m+lead});
 r.said=r.said||{};
 if(!mark||r.said[i]<=mark)return'';
 r.said[i]=mark;return sentence(r,i,mark)}

var on=true,vol=100,loaded=false,last='',lastAt=0,state='';
/* load() belongs to the page's own script, which runs after this file */
function settings(){if(!loaded){loaded=true;on=load('voiceon',true);vol=load('voicevol',100)}}
function speak(t){settings();if(!on||!t)return;
 if(t===last&&Date.now()-lastAt<10000)return;
 last=t;lastAt=Date.now();send('say?v='+vol+'&t='+encodeURIComponent(t))}
window.vedatVoiceState=function(s){state=s;panel()};
function panel(){settings();if(!$('dvoice'))return;
 $('dvon').textContent='Sesli yönlendirme: '+(on?'Açık':'Kapalı');$('dvon').classList.toggle('on',on);
 $('dvvol').textContent='Ses %'+vol;
 $('dvmsg').textContent=state==='none'?'Telefonda Türkçe ses yüklü değil. Telefon Ayarları, “Metin okuma” bölümünden Türkçe ses verisini yükleyin.':
  state==='error'?'Telefonun metin okuma sistemi başlatılamadı.':''}
window.vedatVoice={phrase:phrase,due:due,
 /* r: the route with .here; intro: words for a new route */
 guide:function(r,speed){var t=due(r,speed),intro=r.intro;r.intro='';
  if(intro){var i=nextStep(r);speak(intro+(t?' '+t:i<0?'':' '+sentence(r,i)))}else speak(t)},
 say:speak,
 /* the current instruction again, worked out from where the car is now */
 repeat:function(r){var i=r?nextStep(r):-1,t=i<0?last:sentence(r,i);last='';speak(t)},
 hush:function(){send('hush')},
 panel:panel,
 toggle:function(){settings();on=!on;save('voiceon',on);if(!on)send('hush');panel()},
 volume:function(n){settings();vol=Math.max(20,Math.min(100,vol+n));save('voicevol',vol);panel()},
 test:function(){last='';speak('Vedat sesli yönlendirme. 500 metre sonra sağa dönün.')}};
})();
