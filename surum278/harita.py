# Map checks in the installed app on the emulator: main map, compass, back to my location, the map dials, the home screen's map.
import sys, threading, os
src = open('apk-inceleme/ui.py').read().split('\nversion()\nlaunch()')[0]
exec(src)
tag = sys.argv[1]; new = tag in ('v277', 'v278', 'v279', 'v280', 'v281')
def shot(name, w=480):
    im = Image.open(io.BytesIO(adb('exec-out', 'screencap', '-p'))).convert('RGB')
    im.save(f'/tmp/{name}.png'); s = im.resize((w if im.height > im.width else w * 2, im.height * (w if im.height > im.width else w * 2) // im.width)); b = io.BytesIO(); s.save(b, 'JPEG', quality=72)
    t = base64.b64encode(b.getvalue()).decode()
    for i in range(0, len(t), 2000): print(f'IMG {name} {i // 2000} {t[i:i + 2000]}', flush=True)
    return im
go = {'run': True, 'v': '16', 'i': 0, 'move': True}
def feed():
    while go['run']:
        if go['move']: go['i'] += 1
        i = go['i']
        # Siirt, towards the north east
        subprocess.run(['adb', 'emu', 'geo', 'fix', f'{41.945 + i * .00008:.6f}', f'{37.932 + i * .00006:.6f}', '900', '9', go['v'] if go['move'] else '0'], capture_output=True); time.sleep(1)
threading.Thread(target=feed, daemon=True).start()
def loc():
    o = adb('shell', 'dumpsys', 'location').decode('utf-8', 'replace'); return re.findall(r'last location=Location\[gps[^\]]*\]', o)[:1]
def press(p, secs=20):
    end = time.time() + secs
    while time.time() < end:
        n = find(p)
        if n: adb('shell', 'input', 'tap', str(n[1]), str(n[2])); return True
        time.sleep(1.5)
    print('SONUC', tag, 'BULUNAMADI', p, flush=True); return False
def wake(): adb('shell', 'input', 'tap', '540', '1250'); time.sleep(1)
def waitmap(secs=45):
    end = time.time() + secs
    while time.time() < end:
        t = ' '.join(x[0] for x in nodes())
        if 'yükleniyor' not in t: return True
        time.sleep(2)
def comp():
    n = find(r'^Pusula'); return n[0] if n else None
def load_(name):
    pid = adb('shell', 'pidof', PKG).decode().split(); 
    if not pid: return print('SONUC', tag, name, 'UYGULAMA KAPALI')
    f = lambda: sum(map(int, adb('shell', 'cat', f'/proc/{pid[0]}/stat').decode().split(') ')[1].split()[11:13]))
    a = f(); adb('shell', 'dumpsys', 'gfxinfo', PKG, 'reset'); t = time.time(); time.sleep(20); b = f(); dt = time.time() - t
    g = adb('shell', 'dumpsys', 'gfxinfo', PKG).decode('utf-8', 'replace')
    m = re.findall(r'TOTAL PSS:\s+(\d+)', adb('shell', 'dumpsys', 'meminfo', PKG).decode('utf-8', 'replace'))
    print('SONUC', tag, name, f'islemci=%{(b - a) / dt:.0f}', 'bellek=%dMB' % (int(m[0]) // 1024 if m else 0), 'kare=' + ''.join(re.findall(r'Total frames rendered: (\d+)', g)[:1]), flush=True)
def dial(name):
    n = find(r'Kadran seç')
    if not n: wake(); n = find(r'Kadran seç')
    press(r'Kadran seç'); time.sleep(2); press('^' + name); time.sleep(3); waitmap(); time.sleep(12)
adb('logcat', '-c'); adb('shell', 'settings', 'put', 'secure', 'immersive_mode_confirmations', 'confirmed')
adb('shell', 'settings', 'put', 'system', 'accelerometer_rotation', '0'); adb('shell', 'settings', 'put', 'system', 'user_rotation', '0')
launch()
press(r'^Harita'); time.sleep(3); tap(r'^Kabul et', 0); time.sleep(3); waitmap(); time.sleep(20)
print('SONUC', tag, 'konum', loc()); shot(f'{tag}-1-harita'); print('SONUC', tag, 'pusula dugmesi:', comp(), flush=True)
load_('harita acikken')
if new:
    wake(); a = comp(); press(r'^Pusula'); time.sleep(1); shot(f'{tag}-2a-not'); time.sleep(4); b = comp(); shot(f'{tag}-2-kuzey'); wake(); press(r'^Pusula'); time.sleep(5); c = comp(); shot(f'{tag}-3-surus')
    print('SONUC', tag, 'pusula dongusu:', a, '|', b, '|', c, flush=True)
go['move'] = False; time.sleep(3); wake()
adb('shell', 'input', 'swipe', '300', '1500', '800', '900', '500'); time.sleep(3); shot(f'{tag}-4-kaydirildi')
wake(); press(r'Konumuma dön'); time.sleep(4); shot(f'{tag}-5-konumuma-don'); go['move'] = True
# the dials
launch(); press(r'^Kadranlar'); time.sleep(4); tap(r'^Kabul et', 0); time.sleep(4)
for d in ('Mercek', 'Kokpit', 'Ufuk', 'Harita'):
    n = find(r'^Kadranlar$')
    if n: press('^' + d); time.sleep(3); tap(r'^Kabul et', 0); waitmap(); time.sleep(14)
    else: dial(d)
    shot(f'{tag}-6-{d}'); print('SONUC', tag, d, 'pusula:', comp(), flush=True)
    if d == 'Mercek':
        load_('Mercek acikken')
        if new: wake(); a = comp(); press(r'^Pusula'); time.sleep(5); b = comp(); shot(f'{tag}-6-Mercek-kuzey'); wake(); press(r'^Pusula'); time.sleep(3); print('SONUC', tag, 'Mercek pusula:', a, '|', b, '|', comp(), flush=True)
adb('shell', 'settings', 'put', 'system', 'user_rotation', '1'); time.sleep(10)
for d in ('Mercek', 'Kokpit', 'Ufuk'): dial(d); shot(f'{tag}-7-yatay-{d}')
adb('shell', 'settings', 'put', 'system', 'user_rotation', '0'); time.sleep(5)
# the user's own home screen with a map: made in 275, must still be there after the update
if tag == 'v275' or os.environ.get('MODE') != 'guncelleme':
    go['move'] = False; launch(); tap(r'^Ayarlar'); tap(r'^Arabadaki ana sayfa'); time.sleep(3)
    press(r'^Telefon ekranı'); time.sleep(2); press(r'^Kadran$'); time.sleep(1); press(r'^Kaldır$'); time.sleep(1); press(r'^Harita$'); time.sleep(1); shot(f'{tag}-8-duzen')
    for _ in range(4): adb('shell', 'input', 'swipe', '540', '2000', '540', '1200', '300'); time.sleep(.5)
    press(r'^Bitti$'); time.sleep(20); shot(f'{tag}-9-ana-sayfa-haritasi'); print('SONUC', tag, 'ana sayfa pusula:', comp(), flush=True)
log = adb('logcat', '-d').decode('utf-8', 'replace')
bad = [l[:230] for l in log.splitlines() if re.search(r'Unknown map property|apply the map|Failed to create the map|FATAL EXCEPTION|ANR in me\.aap|Uncaught|chromium.*ERROR:CONSOLE', l)]
print('SONUC', tag, 'hata satiri:', len(bad)); print('\n'.join('SONUC HATA ' + b for b in bad[:12])); go['run'] = False
