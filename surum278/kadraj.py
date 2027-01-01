# How long does the map take to stand at the place of the new dial, with a position every second and with none, and how many pictures a second
# does this emulator draw? The app is not changed.
exec(open('surum278/cdp.py').read())
import threading, re
from PIL import ImageChops
GPS = [1]
def feed():
    while GPS[0] >= 0:
        if GPS[0]: subprocess.run(['adb', 'emu', 'geo', 'fix', '42.1870', '37.3270', '400', '9', '0'], capture_output=True)
        time.sleep(1)
threading.Thread(target=feed, daemon=True).start()
V = sys.argv[1]
def frames(): return int(re.search(r'Total frames rendered: (\d+)', sh('dumpsys', 'gfxinfo', P)).group(1))
def pick(name):
    p.js("dpick.classList.contains('hide')&&dgrid.click()"); p.wait(1.2); p.js("[...document.querySelectorAll('#dtiles button')].find(b=>b.textContent.trim()===%s).click()" % json.dumps(name))
def part(im): w, h = im.size; return im.convert('L').crop((0, int(h * .3), w, int(h * .72)))
for size, dens in ((None, None), ('360x800', '140')):
    if size: sh('wm', 'size', size); sh('wm', 'density', dens); time.sleep(6)
    start(22); p = Page(); p.js("localStorage.setItem('mapok','true');location.hash='#dials'"); p.wait(8)
    strip = []
    for gps in (1, 0):
        for before, name in (('Mercek', 'Ufuk'), ('Kokpit', 'Ufuk'), ('Mercek', 'Kokpit'), ('Harita', 'Kokpit')):
            GPS[0] = 1; pick(before); p.wait(7); f0 = frames(); t0 = time.time(); p.wait(4); fps = (frames() - f0) / (time.time() - t0)
            GPS[0] = gps; p.wait(1.2); pick(name); t0 = time.time(); S = []
            while time.time() - t0 < 12: S.append((time.time() - t0, screen())); time.sleep(.3)
            last = part(S[-1][1]); out = []
            for t, im in S:
                d = ImageChops.difference(part(im), last).point(lambda z: 255 if z > 40 else 0).histogram()[255] * 100 / (last.size[0] * last.size[1]); out.append('%.1f:%.1f' % (t, d))
            print('SONUC kadraj', V, size or 'tam', 'GPS' if gps else 'GPSsiz', before, '->', name, 'kare/sn=%.1f' % fps, '| sn:fark%', ' '.join(out), flush=True)
            for k in (1, len(S) // 2, -1): g = S[k][1].convert('RGB'); g.thumbnail((150, 400)); strip.append(g)
    w, h = strip[0].size; im = Image.new('RGB', (12 * w, 2 * h))
    for i, g in enumerate(strip): im.paste(g, (i % 12 * w, i // 12 * h))
    b = io.BytesIO(); im.save(b, 'JPEG', quality=70); t = base64.b64encode(b.getvalue()).decode(); n = (size or 'tam').split('x')[0]
    for i in range(0, len(t), 2000): print(f'IMG kadraj-{V}-{n} {i // 2000} {t[i:i + 2000]}', flush=True)
    p.ws.close()
GPS[0] = -1; sh('wm', 'size', 'reset'); sh('wm', 'density', 'reset')
