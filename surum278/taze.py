# After a change of dial: when does the map say that its first fresh picture is there, and is the old picture ever seen? At full size and at a
# quarter of the points, where this emulator draws about as often as a real phone.
exec(open('surum278/cdp.py').read())
import threading, glob, statistics
GO = [1]
def feed():
    while GO[0]: subprocess.run(['adb', 'emu', 'geo', 'fix', '42.1870', '37.3270', '400', '9', '0'], capture_output=True); time.sleep(1)
threading.Thread(target=feed, daemon=True).start()
def pick(name):
    p.js("dpick.classList.contains('hide')&&dgrid.click()"); p.wait(1.2); p.js("window.__s=[];window.__t=performance.now();[...document.querySelectorAll('#dtiles button')].find(b=>b.textContent.trim()===%s).click()" % json.dumps(name))
for size, dens in ((None, None), ('540x1200', '210'), ('360x800', '140')):
    if size: sh('wm', 'size', size); sh('wm', 'density', dens); time.sleep(6)
    start(22); p = Page(); p.js("localStorage.setItem('mapok','true');(function(){var o=vedatMapState;vedatMapState=function(x){__s.push([x,Math.round(performance.now()-__t)]);o(x)};window.__s=[];window.__t=0;new MutationObserver(function(){if(document.documentElement.classList.contains('nativemap'))__s.push(['ACIK',Math.round(performance.now()-__t)])}).observe(document.documentElement,{attributes:true,attributeFilter:['class']})})();location.hash='#dials'"); p.wait(6)
    f = []; o = []
    for i, v in enumerate(['Harita', 'Mercek', 'Kokpit', 'Ufuk', 'Mercek', 'Harita', 'Kokpit', 'Mercek', 'Ufuk', 'Harita', 'Tünel', 'Mercek', 'Aurora', 'Ufuk', 'Kokpit']):
        pick(v); p.wait(5); r = json.loads(p.js('JSON.stringify(__s)')); a = [x[1] for x in r if x[0] == 'fresh'][:1]; b = [x[1] for x in r if x[0] == 'ACIK'][:1]
        if v not in ('Tünel', 'Aurora') and i: f += a; o += b
        if i in (1, 2, 3): print('SONUC taze', size, v, r[:7], flush=True)
        if size is None and v == 'Ufuk': show(screen(), f'ufuk-{i}', 300)
    print('SONUC TAZE', size or '1080x2400', 'ilk taze kare geldi', len(f), '/ 12 | ortanca', statistics.median(f) if f else None, 'ms', f, '| pencere acildi', o, flush=True)
    q = subprocess.Popen(['adb', 'shell', 'screenrecord', '--time-limit', '14', '--size', (size or '540x1200'), '--bit-rate', '12000000', '/sdcard/f.mp4']); time.sleep(1.5)
    for v in ('Harita', 'Mercek', 'Kokpit', 'Ufuk'): pick(v); p.wait(1.5)
    q.wait(); adb('pull', '/sdcard/f.mp4', '/tmp/f.mp4'); subprocess.run('rm -rf /tmp/fr; mkdir -p /tmp/fr; ffmpeg -y -loglevel error -i /tmp/f.mp4 -vf fps=20,scale=162:-1 /tmp/fr/%04d.png', shell=True)
    fr = sorted(glob.glob('/tmp/fr/*.png')); F = [Image.open(x).convert('RGB') for x in fr]; keep = [F[0]] if F else []
    from PIL import ImageChops
    for g in F[1:]:
        d = ImageChops.difference(g, keep[-1]).convert('L').point(lambda z: 255 if z > 30 else 0).histogram()[255]
        if d > 250: keep.append(g)
    im = Image.new('RGB', (14 * 162, 3 * 360))
    for i, g in enumerate(keep[:42]): im.paste(g, (i % 14 * 162, i // 14 * 360))
    b = io.BytesIO(); im.save(b, 'JPEG', quality=65); t = base64.b64encode(b.getvalue()).decode(); n = (size or 'tam').split('x')[0]; print('SONUC film', n, len(F), 'kare, degisen', len(keep))
    for i in range(0, len(t), 2000): print(f'IMG taze-{n} {i // 2000} {t[i:i + 2000]}', flush=True)
    p.ws.close()
GO[0] = 0; sh('wm', 'size', 'reset'); sh('wm', 'density', 'reset')
