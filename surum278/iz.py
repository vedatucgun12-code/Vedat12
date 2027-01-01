# Residues of the previous dial: every change of dial is photographed and compared with the other pictures of the same dial.
import random, statistics
exec(open('surum278/cdp.py').read())
from PIL import ImageChops
TAG = sys.argv[1]; NEW = False; N = int(sys.argv[2]) if len(sys.argv) > 2 else 24
VIEWS = 'Rüzgâr Motor Aurora Yörünge Küre Tünel Mercek Kokpit Ufuk Kadran Harita'.split()
def rot(r): sh('cmd', 'window', 'user-rotation', 'lock', str(r)); sh('wm', 'user-rotation', 'lock', str(r)); time.sleep(6)
import threading
GO = [1]
def feed():
    # as on a phone that stands still: a position every second
    while GO[0]: subprocess.run(['adb', 'emu', 'geo', 'fix', '42.1870', '37.3270', '400', '9', '0'], capture_output=True); time.sleep(1)
threading.Thread(target=feed, daemon=True).start()
rot(0); start(20); p = Page(); p.js("localStorage.setItem('mapok','true');localStorage.setItem('dial','\"mercek\"')"); p.wait(25)
# the second start of the app, as on the phone
start(20); p = Page(NEW)
if NEW: print('SONUC', TAG, 'yeni sayfa', p.install(), flush=True)
print('SONUC', TAG, 'harita izni', p.js("localStorage.getItem('mapok')"), 'ikon', p.js("document.querySelectorAll('.baked').length"), flush=True)
p.js("localStorage.setItem('mapok','true');location.hash='#dials'"); p.wait(6); s = screen(); show(s, TAG + '-0liste')
def pick(name):
    p.js("dpick.classList.contains('hide')&&dgrid.click()"); p.wait(1.2)
    p.js("[...document.querySelectorAll('#dtiles button')].find(b=>b.textContent.trim()===%s).click()" % json.dumps(name))
p.js("(function(){var d=Object.getOwnPropertyDescriptor(window,'send');window.__c=[];window.__p=0;var o=send;send=function(c){if(/^(cam|map)/.test(c))__c.push(c);o(c)};var f=vedatFix;vedatFix=function(x){__p++;f(x)}})()")
random.seed(7); rows = []; prev = None
def dark(im, L):
    """bright points where Mercek's page must be plain: outside the light of the ring, without figures and buttons"""
    w, h = im.size; k = w / L['W']; n = 0; px = im.load()
    for y in range(int(L['top'] * k), int(L['bottom'] * k), 3):
        for x in range(4, w - 4, 3):
            if ((x / k - L['x']) ** 2 + (y / k - L['y']) ** 2) ** .5 > L['r'] * 1.5 and max(px[x, y]) > 45: n += 1
    return n
for r, name in ((0, 'dikey'), (1, 'yatay')):
    rot(r); p.wait(2); shots = {}
    order = ['Tünel', 'Mercek', 'Yörünge', 'Mercek', 'Harita', 'Mercek', 'Kokpit', 'Mercek', 'Ufuk', 'Mercek', 'Küre', 'Kokpit', 'Aurora', 'Ufuk', 'Motor', 'Harita', 'Rüzgâr', 'Kadran', 'Tünel', 'Kadran', 'Harita', 'Küre', 'Ufuk', 'Motor', 'Mercek', 'Rüzgâr', 'Aurora', 'Kokpit', 'Yörünge', 'Harita', 'Tünel', 'Mercek'][:N]
    last = 'liste'
    for i, v in enumerate(order):
        pick(v); p.wait(4.5)
        p.js("document.querySelectorAll('#drive .ctrl,#dcomp,#dmsg,#dinfo,#dattr,#dturn,#dload,#dnote').forEach(e=>e.style.visibility='hidden')"); p.wait(.6)
        im = screen(); p.js("document.querySelectorAll('#drive .ctrl,#dcomp,#dmsg,#dinfo,#dattr,#dturn,#dload,#dnote').forEach(e=>e.style.visibility='')")
        if i < 12: print('SONUC', TAG, name, v, 'gelen konum', p.js('__p'), p.js("(function(){var x=__c.map(function(c){return c.slice(0,3)=='cam'?'cam('+(/&p=([^&]*)/.exec(c)||[])[1]+(/&j=1/.test(c)?' j':'')+')':c.slice(0,7)});__c.length=0;__p=0;return x.join(' ')})()")[:150], flush=True)
        shots.setdefault(v, []).append((last, im)); extra = ''
        if v == 'Mercek':
            W, H = p.js('innerWidth'), p.js('innerHeight'); bar = 30
            R = min(W, H) * .5; d = dark(im, {'W': W, 'x': W / 2, 'y': H * .47, 'r': R * .93, 'top': bar + 50, 'bottom': H - 60}) if H > W else dark(im, {'W': W, 'x': W / 2, 'y': H / 2, 'r': R, 'top': 10, 'bottom': H - 60})
            extra = d; rows.append((name, last, v, d)); print('SONUC', TAG, name, i + 1, last, '->', v, 'iz noktasi', d, flush=True)
            if d > (600 if r else 25):
                show(im, f'SICRAMA-{TAG}-{name}-{i + 1}', 500); print('SONUC SICRAMA', p.js("document.documentElement.className+' | '+document.body.className+' | '+innerWidth+'x'+innerHeight+' | '+__c.slice(-4).join(' ')")); p.wait(3); show(screen(), f'SICRAMA-{TAG}-{name}-{i + 1}-sonra', 500)
            if i in (1, 5, 11): show(im, f'{TAG}-{name}-{i + 1}-{last}-Mercek'.replace('ü', 'u').replace('ö', 'o'))
        last = v
    for v, l in shots.items():
        if v == 'Mercek' or len(l) < 2: continue
        for a, b in zip(l, l[1:]):
            diff = ImageChops.difference(a[1], b[1]).convert('L').point(lambda q: 255 if q > 40 else 0); n = diff.histogram()[255]; w, h = diff.size
            print('SONUC', TAG, name, v, f'({a[0]} / {b[0]} sonrasi)', 'farkli nokta %%%.3f' % (100 * n / w / h), flush=True)
    p.js("dpick.classList.contains('hide')&&dgrid.click()"); p.wait(2); show(screen(), f'{TAG}-{name}-9liste')
rot(0)
import glob
q = subprocess.Popen(['adb', 'shell', 'screenrecord', '--time-limit', '16', '--size', '540x1200', '--bit-rate', '12000000', '/sdcard/f.mp4']); time.sleep(1.5)
t0 = time.time(); marks = []
for v in ('Harita', 'Mercek', 'Aurora', 'Kokpit', 'Ufuk', 'Mercek'): pick(v); marks.append((v, time.time() - t0)); p.wait(1.1)
q.wait(); adb('pull', '/sdcard/f.mp4', '/tmp/f.mp4'); subprocess.run('mkdir -p /tmp/fr; ffmpeg -y -loglevel error -i /tmp/f.mp4 -vf fps=15,scale=162:-1 /tmp/fr/%04d.png', shell=True)
fr = sorted(glob.glob('/tmp/fr/*.png')); print('SONUC film', len(fr), marks)
for part in range(0, min(len(fr), 210), 70):
    F = [Image.open(x) for x in fr[part:part + 70]]; o = Image.new('RGB', (14 * 162, 5 * 360))
    for i, f in enumerate(F): o.paste(f, (i % 14 * 162, i // 14 * 360))
    b = io.BytesIO(); o.save(b, 'JPEG', quality=60); t = base64.b64encode(b.getvalue()).decode()
    for i in range(0, len(t), 2000): print(f'IMG {TAG}-film{part} {i // 2000} {t[i:i + 2000]}', flush=True)
print('SONUC', TAG, 'Mercek gecisi', len(rows), 'izli', sum(1 for r in rows if r[3] > 25), 'JS hatasi', p.log[:3]); rot(0)
