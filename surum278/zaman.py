# Where does the time go in the built app? Cold start (system trace), the first opening of the map, and the change of dials, message by message.
exec(open('surum278/cdp.py').read())
import threading, glob, statistics
MODE2 = sys.argv[1]; W = '360x800'
threading.Thread(target=lambda: [(subprocess.run(['adb', 'emu', 'geo', 'fix', '42.1870', '37.3270', '400', '9', '0'], capture_output=True), time.sleep(1)) for _ in range(99999)], daemon=True).start()
def open_(secs):
    for k in range(4):
        start(secs + k * 6)
        try: return Page()
        except BaseException as e: print('SONUC tekrar', k, str(e)[:120], 'pid', sh('pidof', P).strip(), sh('dumpsys', 'activity', 'activities').count('MainActivity'), flush=True)
open_(25).ws.close()
if MODE2 != 'tam': sh('wm', 'size', W); sh('wm', 'density', '140'); time.sleep(6)
LOG = """(function(){window.__z=[];var t=function(){return Math.round(performance.now())};window.__say=function(x){__z.push([t(),x])};
var o=vedatMapState;vedatMapState=function(x){__say('<'+x);o(x)};
pump=function(){if(!outbox.length){sending=false;return}sending=true;var c=outbox.shift();__say('>'+c.slice(0,c.indexOf('&r=')>0?c.indexOf('&r='):170).replace(/lat=.*?&lon=[^&]*/,''));location.href='vedat://'+c;setTimeout(pump,120)};
new MutationObserver(function(){__say(document.documentElement.classList.contains('nativemap')?'ACIK':'KAPALI')}).observe(document.documentElement,{attributes:true,attributeFilter:['class']})})();1"""
def film(act, secs, name):
    """films; the page flashes one white picture at the touch, so that the time of the film is known"""
    q = subprocess.Popen(['adb', 'shell', 'screenrecord', '--time-limit', str(secs), '--bit-rate', '12000000', '/sdcard/f.mp4']); time.sleep(1.5)
    act(); q.wait(); adb('pull', '/sdcard/f.mp4', '/tmp/f.mp4'); subprocess.run('rm -rf /tmp/fr; mkdir -p /tmp/fr; ffmpeg -y -loglevel error -i /tmp/f.mp4 -vf fps=30,scale=180:-1 /tmp/fr/%04d.png', shell=True)
    F = [Image.open(x).convert('L') for x in sorted(glob.glob('/tmp/fr/*.png'))]; w, h = F[0].size
    return F, w, h
def dark(F, w, h, box=(.15, .45, .85, .72)):
    r = []
    for g in F:
        c = g.crop((int(w * box[0]), int(h * box[1]), int(w * box[2]), int(h * box[3]))); hi = c.histogram(); r.append(sum(hi[45:]) * 100 / (c.size[0] * c.size[1]))
    return r
def runs(r, lim=.4):
    out = []; 
    for i, v in enumerate(r):
        k = 'siyah' if v < lim else 'dolu'
        if not out or out[-1][0] != k: out.append([k, i * 33, 0])
        out[-1][2] += 33
    return [x for x in out if x[2] > 60]
def pick(name): p.js("[...document.querySelectorAll('#dtiles button')].find(b=>b.textContent.trim()===%s).click();__say('DOKUNUS')" % json.dumps(name))
for turn in range(3):
    p = open_(14); p.js("localStorage.setItem('mapok','true')"); p.js(LOG); p.wait(3)
    def go(): p.js("__say('DOKUNUS');location.hash='#map'"); p.wait(6)
    F, w, h = film(go, 10, ''); r = json.loads(p.js('JSON.stringify(__z.splice(0))')); t0 = [x[0] for x in r if x[1] == 'DOKUNUS'][0]
    print('SONUC ILK HARITA', turn, [(a - t0, b[:90]) for a, b in r if a >= t0][:16], '| film', runs(dark(F, w, h)), flush=True)
    # leave, and come again
    p.js("location.hash=''"); p.wait(3); p.js('__z.splice(0)')
    F, w, h = film(go, 10, ''); r = json.loads(p.js('JSON.stringify(__z.splice(0))')); t0 = [x[0] for x in r if x[1] == 'DOKUNUS'][0]
    print('SONUC IKINCI HARITA', turn, [(a - t0, b[:90]) for a, b in r if a >= t0][:12], '| film', runs(dark(F, w, h)), flush=True)
    p.js("location.hash='#dials'"); p.wait(4)
    for v in ('Harita', 'Ufuk', 'Kokpit', 'Mercek', 'Ufuk') if turn < 2 else ('Ufuk',):
        p.js("dpick.classList.contains('hide')&&dgrid.click()"); p.wait(2); p.js('__z.splice(0)')
        F, w, h = film(lambda: (pick(v), p.wait(3)), 6, ''); r = json.loads(p.js('JSON.stringify(__z.splice(0))')); t0 = [x[0] for x in r if x[1] == 'DOKUNUS'][0]
        print('SONUC KADRAN', turn, v, [(a - t0, b[:110]) for a, b in r][:12], '| film', runs(dark(F, w, h, (.3, .45, .7, .55) if v == 'Mercek' else (.15, .3, .85, .5))), flush=True)
    # to the next dial with the arrow button, without the menu
    for _ in range(3 if turn < 2 else 0):
        p.js('__z.splice(0)'); p.js("dpick.classList.add('hide');__say('DOKUNUS');dfwd.click()"); p.wait(3); r = json.loads(p.js('JSON.stringify(__z.splice(0))')); t0 = [x[0] for x in r if x[1] == 'DOKUNUS'][0]
        print('SONUC OK TUSU', turn, p.js("document.getElementById('dname').textContent"), [(a - t0, b[:110]) for a, b in r][:10], flush=True)
    # the angle: the same camera as a jump, by itself
    if turn == 0:
        for t in (60, 55):
            p.js("setView('ufuk');1"); p.wait(4); im0 = screen(); p.js("send('cam?lat='+fix.latitude+'&lon='+fix.longitude+'&h=0&z=16.6&t=%d&p=0,240,0,0&vw='+W+'&f=1&j=1');1" % t); p.wait(.35); show(screen(), f'aci-{t}', 200)
    p.ws.close()
T = "(function(){var n=performance.timing,z=n.navigationStart,o={};['responseEnd','domLoading','domInteractive','domContentLoadedEventEnd','domComplete','loadEventEnd'].forEach(function(k){o[k]=n[k]-z});performance.getEntriesByType('paint').forEach(function(e){o[e.name]=Math.round(e.startTime)});performance.getEntriesByType('resource').forEach(function(e){o[e.name.split('/').pop().slice(0,24)]=Math.round(e.startTime)+'-'+Math.round(e.responseEnd)});return JSON.stringify(o)})()"
for k in range(3):
    p = open_(14); print('SONUC SAYFA', p.js(T), flush=True); p.ws.close()
sh('am', 'force-stop', P); time.sleep(3)
q = subprocess.Popen('adb shell perfetto -o /data/misc/perfetto-traces/a.pftrace -t 14s -b 128mb sched freq view webview gfx am wm dalvik res -a ' + P, shell=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL); time.sleep(2)
sh('am', 'start', '-a', 'android.intent.action.MAIN', '-c', 'android.intent.category.LAUNCHER', '-n', P + '/me.aap.fermata.ui.activity.MainActivity'); q.wait(timeout=90); adb('pull', '/data/misc/perfetto-traces/a.pftrace', '/tmp/a.pftrace')
sh('wm', 'size', 'reset'); sh('wm', 'density', 'reset')
