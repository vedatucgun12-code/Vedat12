# The new page files in the installed 278 app beside the built in ones: the way to the first map picture, the change of dials, the return from the
# background, the start of the page, and whether everything still works. Nothing is built.
exec(open('surum278/cdp.py').read())
KEY = 'lay.phone'
import threading, glob, statistics
GPS = [1]
threading.Thread(target=lambda: [(GPS[0] and subprocess.run(['adb', 'emu', 'geo', 'fix', '42.1870', '37.3270', '400', '9', '0'], capture_output=True), time.sleep(1)) for _ in range(99999)], daemon=True).start()
import zipfile
def old_files():
    z = next(z for z in (zipfile.ZipFile(x) for x in glob.glob('apk278/*.apk')) if 'assets/vedat/home.html' in z.namelist()); os.makedirs('/tmp/eski278', exist_ok=True)
    for n in z.namelist():
        if n.startswith('assets/vedat/') and not n.endswith('/'): open('/tmp/eski278/' + os.path.basename(n), 'wb').write(z.read(n))
    return '/tmp/eski278/'
NEWA = A
def open_(secs, new=False):
    global p, A
    for k in range(4):
        start(secs + k * 6)
        try: p = Page(); break
        except BaseException as e: print('SONUC tekrar', k, str(e)[:120], flush=True)
    p.js("localStorage.setItem('mapok','true')")
    if new: print('SONUC sayfa', sh('dumpsys', 'package', P).split('versionCode=')[1][:3], 'yeni kod', p.js("typeof window.answered==='function'"), flush=True) if not globals().get('told') else None; globals()['told'] = 1
    p.js(LOG); p.wait(3); return p
LOG = """(function(){window.__z=[];window.__say=function(x){__z.push([Math.round(performance.now()),x])};
var o=vedatMapState;vedatMapState=function(x){__say('<'+x);o(x)};
var src=pump.toString().replace(/location.href='vedat:..'\\+(outbox.shift\\(\\)|sent);/,function(m,c){return "var c_="+c+";__say('>'+c_.replace(/&r=[^&]*/,'').replace(/lat=.*?&lon=[^&]*/,'').slice(0,170));location.href='vedat://'+c_;"});
window.pump=(0,eval)('('+src+')');
new MutationObserver(function(){__say(document.documentElement.classList.contains('nativemap')?'ACIK':'KAPALI')}).observe(document.documentElement,{attributes:true,attributeFilter:['class']})})();1"""
def film(act, secs):
    q = subprocess.Popen(['adb', 'shell', 'screenrecord', '--time-limit', str(secs), '--bit-rate', '12000000', '/sdcard/f.mp4']); time.sleep(1.5)
    act(); q.wait(); adb('pull', '/sdcard/f.mp4', '/tmp/f.mp4'); subprocess.run('rm -rf /tmp/fr; mkdir -p /tmp/fr; ffmpeg -y -loglevel error -i /tmp/f.mp4 -vf fps=30,scale=180:-1 /tmp/fr/%04d.png', shell=True)
    return [Image.open(x).convert('L') for x in sorted(glob.glob('/tmp/fr/*.png'))]
def black(F, box=(.15, .3, .85, .5)):
    """the longest time in a row with nothing in this part of the screen"""
    best = n = 0
    for g in F:
        w, h = g.size; c = g.crop((int(w * box[0]), int(h * box[1]), int(w * box[2]), int(h * box[3]))); v = sum(c.histogram()[45:]) * 100 / (c.size[0] * c.size[1]); n = n + 1 if v < .4 else 0; best = max(best, n)
    return best * 33
R = {}
from PIL import ImageChops
def settle(F, box):
    """from the first change on the screen until the map's part of it stays as it will be"""
    cut = lambda g: g.crop((int(g.size[0] * box[0]), int(g.size[1] * box[1]), int(g.size[0] * box[2]), int(g.size[1] * box[3])))
    far = lambda a, b: ImageChops.difference(a, b).point(lambda z: 255 if z > 40 else 0).histogram()[255] * 100 / (a.size[0] * a.size[1]) > 2
    C = [cut(g) for g in F]; a = next((i for i, g in enumerate(C) if far(g, C[0])), 0); z = max([i for i, g in enumerate(C) if far(g, C[-1])] or [a]); return max(0, (z + 1 - a) * 33)
def note(tag, what, r, F, box=(.15, .3, .85, .5)):
    t0 = [x[0] for x in r if x[1] == 'DOKUNUS'][0]; a = [(t - t0, b) for t, b in r if t >= t0]; f = lambda k: next((t for t, b in a if b.startswith(k)), None); g = [t for t, b in a if b == 'ACIK']
    v = (black(F, box), g[0] if g else None, f('>cam'), f('<fresh'), settle(F, box)); R.setdefault((what, tag), []).append(v)
    print('SONUC OLCUM', tag, what, 'siyah=%s acilma=%s konum=%s taze=%s oturma=%s' % v, flush=True); return a
def log(): return json.loads(p.js('JSON.stringify(__z.splice(0))'))
def press(name): p.js("[...document.querySelectorAll('#dtiles button')].find(b=>b.textContent.trim()===%s).click();__say('DOKUNUS')" % json.dumps(name))
def menu(): p.js("dpick.classList.contains('hide')&&dgrid.click()")
def go(h, s): p.js("__say('DOKUNUS');location.hash='%s'" % h); p.wait(s)
LENS = (.3, .45, .7, .55)
(sys.argv[1] == 'hiz') or open_(25).ws.close(); sh('wm', 'size', '360x800'); sh('wm', 'density', '140'); time.sleep(6)
MODE2 = sys.argv[1]
if MODE2 == 'hiz':
    for tag in sys.argv[2].split(','):
        for turn in range(5):
            if turn == 0:
                if R: subprocess.run(['adb', 'uninstall', P], capture_output=True)
                v = {'eski': '280', 'yeni': '281'}[tag]; told = 0; print('SONUC kurulum', v, subprocess.run('adb install --no-streaming -g apk%s/*.apk' % v, shell=True, capture_output=True, text=True).stdout.strip()[-20:], flush=True)
                time.sleep(15); open_(25).ws.close()
            open_(14, tag); log()
            a = note(tag, 'ilk harita', *(lambda F: (log(), F))(film(lambda: go('#map', 6), 9)))
            if turn == 0: print('SONUC sira', tag, [x for x in a][:16])
            p.js("location.hash=''"); p.wait(3); log()
            for _ in range(2): note(tag, 'tekrar harita', *(lambda F: (log(), F))(film(lambda: go('#map', 4), 7))); p.js("location.hash=''"); p.wait(3); log()
            a = note(tag, 'tekrar harita', *(lambda F: (log(), F))(film(lambda: go('#map', 5), 8)))
            if turn == 0: print('SONUC sira', tag, [x for x in a][:14])
            if turn == 1: show(screen(), f'harita-{tag}', 300)
            def back():
                sh('input', 'keyevent', '3'); time.sleep(3); sh('am', 'start', '-a', 'android.intent.action.MAIN', '-c', 'android.intent.category.LAUNCHER', '-n', P + '/me.aap.fermata.ui.activity.MainActivity')
            for _ in range(3): F = film(back, 9); R.setdefault(('arka plandan', tag), []).append((black(F), 0, 0, 0, settle(F, (.15, .3, .85, .5)))); print('SONUC OLCUM', tag, 'arka plandan haritaya siyah=%d' % black(F), flush=True)
            p.wait(1); log()
            p.js("location.hash='#dials'"); p.wait(4)
            for v in ('Harita', 'Ufuk', 'Kokpit', 'Ufuk'):
                menu(); p.wait(2 + turn * .35); log(); note(tag, 'kadran', *(lambda F: (log(), F))(film(lambda: (press(v), p.wait(2.5)), 5)), LENS if v == 'Mercek' else (.15, .3, .85, .5))
            for k in range(4 if turn == 0 else 0):
                log(); p.js("dpick.classList.add('hide');__say('DOKUNUS');dfwd.click()"); p.wait(2.5)
            print('SONUC js hatasi', tag, p.log[:3]); p.ws.close()
    for (what, tag), v in sorted(R.items()): print('SONUC OZET', what, tag, len(v), 'kez | siyah ms', statistics.median(x[0] for x in v), (min(x[0] for x in v), max(x[0] for x in v)), '| yerine oturma', statistics.median(x[4] for x in v), (min(x[4] for x in v), max(x[4] for x in v)), '| konum komutu', statistics.median(x[2] or 9999 for x in v), '| pencere acildi', statistics.median(x[1] or 9999 for x in v), flush=True)
if MODE2 == 'aci':
    # which jumps take the angle with them? the usual positions are kept away
    open_(14, 'yeni'); p.js("location.hash='#dials'"); p.wait(3); press('Ufuk'); p.wait(5)
    p.js("window.__o=send;send=function(c){if(/^cam/.test(c))return;__o(c)};1"); im = []
    C = "__o('cam?lat=37.3270&lon=42.1870&h=0&acc=5&z=%s&t=%s&p=0,%d,0,0&vw='+innerWidth+'&f=1%s');1"
    for z, t, pad, j in ((16.6, 55, 260, ''), (16.6, 60, 260, '&j=1'), (16.6, 60, 260, '&j=1'), (16.6, 30, 260, '&j=1'), (16.6, 59, 260, '&j=1'), (16.5, 60, 260, '&j=1'), (16.6, 30, 100, '&j=1'), (16.6, 60, 260, ''), (16.6, 30, 260, '&j=1')):
        p.js(C % (z, t, pad, j)); p.wait(3); im.append(screen())
    b = Image.new('RGB', (9 * 180, 400)); [b.paste(x.resize((180, 400)), (i * 180, 0)) for i, x in enumerate(im)]; show(b, 'aci', 810); p.ws.close()
if MODE2 == 'cevrimdisi':
    # a downloaded map without internet, in the real app with the new page
    open_(16, 'yeni'); p.js("location.hash='#offline'"); p.wait(5)
    hit = "(function(t){var b=[...document.querySelectorAll('#offm button')].find(x=>x.textContent.trim()===t);if(b)b.click();return !!b})(%s)"
    for t in ('Şırnak', 'Cizre', 'İndir', 'İndirmeyi onayla'): print('SONUC cevrimdisi', t, p.js(hit % json.dumps(t))); p.wait(2)
    for k in range(60):
        p.wait(8); t = re.sub(r'\s+', ' ', p.js("offlist.innerText") or '')
        if 'Güncelle' in t: break
    print('SONUC cevrimdisi liste', t[:160], flush=True); show(screen(), 'c-liste', 300)
    p.js("localStorage.setItem('scr',JSON.stringify({phone:{tile:150},car:{}}));localStorage.setItem('favs','[{\"name\":\"Deneme\",\"url\":\"https://x/y\"}]')"); p.wait(2); K = "Object.keys(localStorage).filter(k=>!/acilis|trip|ikon/.test(k)).sort().map(k=>k+'='+localStorage[k].slice(0,80)).join(' ; ')"
    was = p.js(K); p.ws.close(); i0 = re.findall(r'(?:firstInstallTime|versionCode)=\S+ ?\S*', sh('dumpsys', 'package', P)); time.sleep(4); sh('am', 'force-stop', P)
    print('SONUC guncelleme 280 -> 281', subprocess.run('adb install --no-streaming -r apk281/*.apk', shell=True, capture_output=True, text=True).stdout.strip()[-60:], '|', i0, '->', re.findall(r'(?:firstInstallTime|versionCode)=\S+ ?\S*', sh('dumpsys', 'package', P)), flush=True)
    told = 0; open_(20, 'yeni'); now = p.js(K); print('SONUC guncelleme ayarlar', 'AYNI' if was == now else 'FARKLI', '|', now[:300]); p.js("location.hash='#offline'"); p.wait(6); print('SONUC guncelleme indirilen harita', re.sub(r'\s+', ' ', p.js("offlist.innerText") or '')[:120], flush=True); p.ws.close()
    sh('svc', 'wifi', 'disable'); sh('svc', 'data', 'disable'); time.sleep(6); print('SONUC cevrimdisi internet', sh('ping', '-c', '1', '-W', '3', '8.8.8.8').strip()[-90:].replace('\n', ' '))
    open_(16, 'yeni'); log(); F = film(lambda: go('#map', 9), 12); note('yeni', 'internetsiz ilk harita', log(), F); print('SONUC cevrimdisi harita', p.js("document.documentElement.className+' | '+window.vedatCover")); show(screen(), 'c-harita', 300)
    p.js("dcomp.click()"); p.wait(3); print('SONUC cevrimdisi pusula', p.js("dcomp.getAttribute('aria-label')")); p.js("dcomp.click()"); p.wait(1)
    sh('svc', 'wifi', 'enable'); sh('svc', 'data', 'enable'); p.wait(25); print('SONUC cevrimdisi internet geri', p.js("document.documentElement.className+' | '+window.vedatCover")); show(screen(), 'c-geri', 300); print('SONUC cevrimdisi js hatasi', p.log[:3], flush=True); p.ws.close()
if MODE2 == 'sayfa':
    sh('wm', 'size', 'reset'); sh('wm', 'density', 'reset'); time.sleep(5); start(30); p = Page(); p.wait(15)
    H = open(A + 'home.html').read(); m = re.findall(r'<script>(.*?)</script>', H, re.S)[-1]
    SW = "new MutationObserver(function(l){l.forEach(function(x){x.addedNodes.forEach(function(n){if(n.tagName==='SCRIPT'&&n.textContent.indexOf('function pump()')>0&&!window.__new){window.__new=1;n.textContent=%s}})})}).observe(document,{childList:true,subtree:true})" % json.dumps(m)
    SAME = SW.replace('n.textContent=' + json.dumps(m), 'n.textContent=n.textContent+" "')
    T = "(function(){var e=performance.getEntriesByType('paint')[0],t=performance.timing;return JSON.stringify([window.__new||0,e?Math.round(e.startTime):null,t.domInteractive-t.navigationStart])})()"
    r = {0: [], 1: []}
    import random
    random.seed(7)
    for k in range(32):
        for i in random.sample((0, 1), 2):
            sid = p('Page.addScriptToEvaluateOnNewDocument', source=SW if i else SAME)['identifier']
            p.reload(4.2); v = json.loads(p.js(T)); p('Page.removeScriptToEvaluateOnNewDocument', identifier=sid)
            if k > 1 and (v[1] or 0) > 200: r[i].append(v)
    q = lambda x: sorted(x)[len(x) // 4]
    for i, n in ((0, 'eski'), (1, 'yeni')): print('SONUC SAYFA', n, len(r[i]), 'kez | kod bitti', statistics.median(x[2] for x in r[i]), '| ilk cizim ortanca', statistics.median(x[1] for x in r[i]), 'ortalama', round(statistics.mean(x[1] for x in r[i])), 'hata payi', round(statistics.stdev(x[1] for x in r[i]) / len(r[i]) ** .5), 'ceyrek', q([x[1] for x in r[i]]), 'yeni kod', sum(x[0] for x in r[i]), p.log[:2], flush=True)
if MODE2 == 'islev':
    open_(16, 'yeni'); sh('logcat', '-c')
    go('#map', 9); show(screen(), 'i-harita', 300); print('SONUC islev harita', p.js("document.documentElement.className"), p.js("dinfo?dinfo.textContent.slice(0,90):''"))
    for k in range(3): p.js("dcomp.click()"); p.wait(2.5); print('SONUC islev pusula', p.js("dcomp.getAttribute('aria-label')"), flush=True)
    if p.js("dcomp.classList.contains('north')"): p.js("dcomp.click()")
    p.js("log_=1;vedatMapLong(42.2050,37.3340)"); p.wait(3); print('SONUC islev varis', p.js("dsearch.className+' | '+dres.textContent.slice(0,80)"))
    show(screen(), 'i-varis', 300); p.js("dsearch.classList.add('hide')"); p.wait(12); print('SONUC islev rota', p.js("dturn.className+' | '+dturn.textContent")); show(screen(), 'i-rota', 300)
    log(); p.js("dturn.click()"); p.wait(3); z = log(); print('SONUC islev ses istegi', [x[1][:110] for x in z if x[1].startswith('>say')]); print('SONUC islev ses motoru', re.findall(r'Synthesis request[^\n]{0,70}', sh('logcat', '-d'))[:2], flush=True)
    for h in ('#music', '#videos', '#tv', '#radio', '#youtube', '#settings', '#offline', '#layout', '#weather', '#color', '#screen', '#homestyle', ''):
        p.js("location.hash='%s'" % h); p.wait(3); print('SONUC islev sayfa', h or 'ana sayfa', re.sub(r'\s+', ' ', p.js("document.body.innerText") or '')[:130], flush=True)
    show(screen(), 'i-ana', 300); p.js("location.hash='#dials'"); p.wait(3); im = []
    for v in ['Rüzgâr', 'Motor', 'Aurora', 'Yörünge', 'Küre', 'Tünel', 'Mercek', 'Kokpit', 'Ufuk', 'Kadran', 'Harita']:
        menu(); p.wait(1.5); p.js("[...document.querySelectorAll('#dtiles button')].find(b=>b.textContent.trim()===%s).click()" % json.dumps(v)); p.wait(4); x = screen(); im.append(x.resize((180, 400))); print('SONUC islev kadran', v, p.js("dname.textContent"), flush=True)
    b = Image.new('RGB', (11 * 180, 400)); [b.paste(x, (i * 180, 0)) for i, x in enumerate(im)]; show(b, 'i-kadranlar', 900)
    p.js("location.hash='';$('dclear').click()"); p.wait(3)
    # music: list, play, the bar, stop
    p.js("location.hash='#music'"); p.wait(6); print('SONUC islev muzik listesi', re.sub(r'\s+', ' ', p.js("$('items').innerText") or '')[:80])
    p.js("(document.querySelector('#items button')||document.body).click()"); p.wait(6); print('SONUC islev caliyor', p.js("[mtitle.textContent,$('dock').classList.contains('on'),document.querySelector('.dpos').textContent].join(' | ')"))
    p.js("location.hash=''"); p.wait(3); show(screen(), 'i-muzik', 300); p.js("$('mplay').click()"); p.wait(5); print('SONUC islev durdu', p.js("[mtitle.textContent,$('dock').classList.contains('on')].join(' | ')"), flush=True)
    # the arranged home screen with a map in it, as it opens and a second later
    p.js("localStorage.setItem(KEY_,JSON.stringify({cols:24,rows:40,items:{map:[0,0,24,18],cards:[0,20,24,6],mini:[0,28,24,6]}}))".replace('KEY_', json.dumps(KEY))); p.wait(2)
    for k in range(2):
        p.js("location.hash='#settings'"); p.wait(3); log(); p.js("location.hash=''"); p.wait(1.3); a = screen(); p.wait(4); b_ = screen(); print('SONUC islev duzen', p.js("document.body.className+' | '+document.documentElement.className"), [x[1][:120] for x in log() if x[1][:4] in ('>cam', '>map')][:5], flush=True)
        b = Image.new('RGB', (360, 400)); b.paste(a.resize((180, 400)), (0, 0)); b.paste(b_.resize((180, 400)), (180, 0)); show(b, f'i-duzen{k}', 500)
    p.js("localStorage.removeItem(%s)" % json.dumps(KEY)); p.wait(3)
    sh('wm', 'size', '800x360'); p.wait(6); print('SONUC islev yatay', p.js("innerWidth+'x'+innerHeight+' sutun '+cards.style.gridTemplateColumns")); show(screen(), 'i-yatay', 300); sh('wm', 'size', '360x800'); p.wait(5); print('SONUC islev dikey', p.js("innerWidth+'x'+innerHeight+' sutun '+cards.style.gridTemplateColumns"))
    print('SONUC islev js hatasi', len(p.log), p.log[:4], 'bekleyen', p.js('outbox.length'), flush=True)
GPS[0] = 0; sh('wm', 'size', 'reset'); sh('wm', 'density', 'reset')
