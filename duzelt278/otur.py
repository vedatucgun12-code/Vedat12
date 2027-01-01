# After a change from the map to Mercek: where is the arrow after 1, 2, 4, 7, 11 and 16 seconds? The built in page and the new one.
exec(open('duzelt278/cdp.py').read())
import threading
HZ = [1]
threading.Thread(target=lambda: [(HZ[0] and subprocess.run(['adb', 'emu', 'geo', 'fix', '42.1870', '37.3270', '400', '9', '0'], capture_output=True), time.sleep(1)) for _ in range(9999)], daemon=True).start()
def arrow(im):
    w, h = im.size; px = im.load(); pts = [(x, y) for y in range(300, int(h * .8), 4) for x in range(int(w * .3), int(w * .7), 4) if px[x, y][2] > 225 and 95 < px[x, y][0] < 150 and 165 < px[x, y][1] < 205]
    return round(sum(p[1] for p in pts) / len(pts)) if len(pts) > 6 else None
def pick(name):
    p.js("dpick.classList.contains('hide')&&dgrid.click()"); p.wait(1.2); p.js("[...document.querySelectorAll('#dtiles button')].find(b=>b.textContent.trim()===%s).click()" % json.dumps(name))
for tag in ('eski', 'yeni'):
    for _ in range(3):
        start(22)
        try: p = Page(); break
        except BaseException as e: print('SONUC tekrar', e)
    p.js("localStorage.setItem('mapok','true')")
    if tag == 'yeni': print('SONUC', p.install())
    p.js("(function(){window.__n=0;var o=send;send=function(c){if(/^cam/.test(c))__n++;o(c)}})();location.hash='#dials'"); p.wait(3)
    for turn in range(3):
        HZ[0] = turn < 2
        for a, b in (('Harita', 'Mercek'), ('Mercek', 'Kokpit')):
            pick(a); p.wait(9); ya = arrow(screen()); sh('dumpsys', 'gfxinfo', P, 'reset'); pick(b); t = time.time(); r = []; p.js('__n=0')
            for s in (1, 2, 4, 7, 11, 16):
                p.wait(max(.05, s - (time.time() - t))); im = screen(); r.append((s, arrow(im)))
            f = re.findall(r'Total frames rendered: (\d+)', sh('dumpsys', 'gfxinfo', P))
            print('SONUC otur', tag, 'konum 1/sn' if HZ[0] else 'konum gelmiyor', a, ya, '->', b, r, 'cam', p.js('__n'), 'kare', f[:1], p.js("outbox.length+' bekleyen'"), flush=True)
            if turn == 0: show(im, f'{tag}-otur-{b}', 240)
