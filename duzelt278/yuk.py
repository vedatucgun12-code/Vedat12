# processor and memory on the same dials in the same app: the built in page, then the new one
exec(open('duzelt278/cdp.py').read())
import threading
threading.Thread(target=lambda: [(subprocess.run(['adb', 'emu', 'geo', 'fix', '42.1870', '37.3270', '400', '9', '16'], capture_output=True), time.sleep(1)) for _ in range(9999)], daemon=True).start()
def cpu(pid): return sum(map(int, sh('cat', f'/proc/{pid}/stat').split(') ')[1].split()[11:13]))
def load(tag, v):
    pid = sh('pidof', P).split()[0]; a = cpu(pid); t = time.time(); p.wait(25); b = cpu(pid); m = re.findall(r'TOTAL PSS:\s+(\d+)', sh('dumpsys', 'meminfo', P)); g = p('HeapProfiler.collectGarbage'); h = p('Runtime.getHeapUsage')
    print('SONUC yuk', tag, v, 'islemci %%%d' % ((b - a) / (time.time() - t) ), 'bellek %d MB' % (int(m[0]) // 1024 if m else 0), 'sayfa bellegi %d KB' % (h.get('usedSize', 0) // 1024), flush=True)
for turn in range(2):
    for tag in ('eski', 'yeni'):
        for _ in range(4):
            start(22)
            try: p = Page(); break
            except BaseException as e: print('SONUC tekrar', e)
        p.js("localStorage.setItem('mapok','true')")
        if tag == 'yeni': print('SONUC', p.install())
        p.wait(10); load(tag, 'ana sayfa'); p.js("location.hash='#dials'"); p.wait(4)
        for v in ('Mercek', 'Kokpit', 'Aurora'):
            p.js("dpick.classList.contains('hide')&&dgrid.click()"); p.wait(1.5); p.js("[...document.querySelectorAll('#dtiles button')].find(b=>b.textContent.trim()===%s).click()" % json.dumps(v)); p.wait(10); load(tag, v)
        p.ws.close()
