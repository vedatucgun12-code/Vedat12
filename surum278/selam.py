# The welcome of the 280 app: how long it is seen, on what, how often, and what it costs
exec(open('surum278/cdp.py').read())
import glob, statistics
MAIN = ('am', 'start', '-a', 'android.intent.action.MAIN', '-c', 'android.intent.category.LAUNCHER', '-n', P + '/me.aap.fermata.ui.activity.MainActivity')
SEE = """new MutationObserver(function(){var h=document.getElementById('hello');if(!h||window.__h)return;var z=window.__h={t0:performance.now(),s:[]};sessionStorage.say=(+sessionStorage.say||0)+1;
(function f(){var e=document.getElementById('hello');if(!e){z.end=performance.now()-z.t0;return}z.s.push([Math.round(performance.now()-z.t0),+(+getComputedStyle(e).opacity).toFixed(2)]);requestAnimationFrame(f)})()}).observe(document,{childList:true,subtree:true})"""
def conn(secs=12):
    global p
    for k in range(4):
        sh('am', 'force-stop', P); time.sleep(2); sh(*MAIN); time.sleep(secs + 6 * k)
        try: p = Page(); return
        except BaseException as e: print('SONUC tekrar', str(e)[:80])
conn(25); p('Page.addScriptToEvaluateOnNewDocument', source=SEE); R = []
for k in range(8):
    p.js('sessionStorage.clear()'); p.reload(5); z = json.loads(p.js('JSON.stringify(window.__h||null)')); s = z['s']
    full = [t for t, o in s if o >= .97]; half = [t for t, o in s if o >= .5]; R.append((full[-1], half[-1], z['end'])); print('SONUC selam sure', k, 'tam parlak bitis', full[-1], 'yari', half[-1], 'kalkti', round(z['end']), 'ms | kare', len(s), flush=True)
print('SONUC SELAM ortanca: tam', statistics.median(r[0] for r in R), 'kalkma', round(statistics.median(r[2] for r in R)), 'en uzun', round(max(r[2] for r in R)))
print('SONUC selam yazi', p.js("sessionStorage.say"), p.js('performance.getEntriesByType("paint")[0].startTime'), 'ilk cizim; yazi basladi', p.js('Math.round(__h.t0)'))
# what is behind it: stopped in the middle
def still(name):
    p.js('sessionStorage.clear()'); p('Page.reload', ignoreCache=True); t = time.time()
    while time.time() - t < 8:
        if p.js("(function(){var h=document.getElementById('hello');if(!h)return 0;var a=h.getAnimations()[0];a.pause();a.currentTime=700;return 1})()"): break
    time.sleep(.6); show(screen(), name, 300); print('SONUC selam', name, p.js("hello.textContent+' | '+getComputedStyle(hello).backgroundColor+' | dokunulan: '+document.elementFromPoint(innerWidth*.25,innerHeight*.25).tagName"), flush=True)
still('s-telefon')
# a touch while it is there
p.js("(function(){var r=[...document.querySelectorAll('.card')].find(c=>c.dataset.id==='navmap').getBoundingClientRect();window.__xy=[r.left+r.width/2,r.top+r.height/2]})()")
x, y = json.loads(p.js('JSON.stringify(__xy)')); p('Input.dispatchTouchEvent', type='touchStart', touchPoints=[{'x': x, 'y': y}]); p('Input.dispatchTouchEvent', type='touchEnd', touchPoints=[]); p.wait(1.5); print('SONUC selam yazi varken dokunus ->', p.js('location.hash'), 'yazi hala var', p.js("!!document.getElementById('hello')"), flush=True)
p.js("document.getElementById('hello')&&document.getElementById('hello').remove();location.hash=''")
# once: other screens, the web and back, the home key
p.js('sessionStorage.clear();sessionStorage.say=0'); p.reload(5); n = lambda: p.js('sessionStorage.say')
print('SONUC kez acilis', n())
for h in ('#music', '#map', '#dials', '#settings', ''): p.js("location.hash='%s'" % h); p.wait(2)
print('SONUC kez ekranlar arasi', n()); sh('input', 'keyevent', '3'); time.sleep(3); sh(*MAIN); p.wait(5); print('SONUC kez ana ekran tusu ve donus', n())
u = p.js('location.href.split("#")[0]'); p.js("location.href='https://example.com/'"); p.wait(6); p('Page.navigate', url=u); p.wait(6); print('SONUC kez web sayfasindan donus', n(), p.js('location.href'), flush=True)
# the car's shape
sh('wm', 'size', '480x960'); sh('wm', 'density', '160'); sh('cmd', 'window', 'user-rotation', 'lock', '1'); sh('wm', 'user-rotation', 'lock', '1'); time.sleep(8); still('s-yatay'); print('SONUC yatay', p.js("innerWidth+'x'+innerHeight"))
p.js("document.body.classList.add('car')"); p.wait(1); show(screen(), 's-araba', 300); p.js("document.getElementById('hello')&&document.getElementById('hello').remove()"); p.js("location.hash='#map'"); p.wait(9); show(screen(), 's-araba-harita', 300)
print('SONUC selam js hatasi', p.log[:3]); p.ws.close()
sh('cmd', 'window', 'user-rotation', 'lock', '0'); sh('wm', 'user-rotation', 'lock', '0'); sh('wm', 'size', 'reset'); sh('wm', 'density', 'reset'); time.sleep(5)
# as a person sees it: real cold starts, filmed
for k in range(3):
    sh('am', 'force-stop', P); time.sleep(3); q = subprocess.Popen(['adb', 'shell', 'screenrecord', '--time-limit', '9', '--size', '540x1200', '--bit-rate', '12000000', '/sdcard/f.mp4']); time.sleep(1.5); sh(*MAIN); q.wait(); adb('pull', '/sdcard/f.mp4', '/tmp/f.mp4')
    subprocess.run('rm -rf /tmp/fr; mkdir -p /tmp/fr; ffmpeg -y -loglevel error -i /tmp/f.mp4 -vf fps=30,scale=270:-1 /tmp/fr/%04d.png', shell=True); F = [Image.open(x).convert('RGB') for x in sorted(glob.glob('/tmp/fr/*.png'))]
    def words(g):
        w, h = g.size; c = g.convert('L').crop((int(w * .18), int(h * .44), int(w * .82), int(h * .56))); return sum(c.histogram()[225:])
    base = words(F[-1]); hit = [i for i, g in enumerate(F) if words(g) > base + 250]; lum = lambda g: round(sum(i * n for i, n in enumerate(g.convert('L').crop((20, 130, 250, 420)).histogram())) / (230 * 290), 1)
    print('SONUC film selam', k, 'yazi gorunen kare', len(hit), '=', len(hit) * 33, 'ms', 'aralik', (hit[0] * 33, hit[-1] * 33) if hit else None, '| parlaklik yazidayken', lum(F[hit[len(hit) // 2]]) if hit else None, 'sonra', lum(F[-1]), flush=True)
    if k == 1 and hit:
        idx = [max(0, hit[0] - 3)] + [hit[0] + (hit[-1] - hit[0] + 8) * j // 6 for j in range(7)]; b = Image.new('RGB', (8 * 200, 444)); [b.paste(F[min(i, len(F) - 1)].resize((200, 444)), (j * 200, 0)) for j, i in enumerate(idx)]; show(b, 's-film', 800)
