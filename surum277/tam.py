# The map checks again, on an emulator whose graphics draw everything. argv: v275|v277 and the part
import sys, os
exec(open('surum277/harita.py').read().split("adb('logcat', '-c')")[0])
def nodes():
    import xml.etree.ElementTree as E
    for _ in range(3):
        adb('shell', 'rm', '-f', '/sdcard/ui.xml'); adb('shell', 'uiautomator', 'dump', '/sdcard/ui.xml')
        try: root = E.fromstring(adb('shell', 'cat', '/sdcard/ui.xml')); break
        except E.ParseError: time.sleep(1)
    else: return []
    out = []
    for n in root.iter('node'):
        text = n.get('text') or n.get('content-desc'); b = list(map(int, re.findall(r'-?\d+', n.get('bounds', ''))))
        if text and len(b) == 4 and b[2] > b[0] and b[3] > b[1]: out.append((text, (b[0] + b[2]) // 2, (b[1] + b[3]) // 2))
    return out
part = sys.argv[2]; size = re.findall(r'(\d+)x(\d+)', adb('shell', 'wm', 'size').decode())[-1]
def t(x, y): adb('shell', 'input', 'tap', str(x), str(y)); time.sleep(2)
def ok(p, secs=12, lo=0, hi=99999):
    end = time.time() + secs
    while time.time() < end:
        n = [a for a in nodes() if re.search(p, a[0]) and lo < a[2] < hi]
        if n: t(n[0][1], n[0][2]); return True
        time.sleep(1)
    return False
def consent(): return ok(r'^Kabul et', 5)
def seek(p):
    for _ in range(9):
        n = [a for a in nodes() if re.search(p, a[0]) and 260 < a[2] < 1480]
        if n: t(n[0][1], n[0][2]); return True
        adb('shell', 'input', 'swipe', '540', '1300', '540', '800', '400'); time.sleep(1.5)
    print('SONUC', tag, 'BULUNAMADI', p, flush=True); return False
def mag(deg):
    # the phone lies flat: the field of the earth seen from a phone that points to deg
    import math; a = math.radians(deg)
    adb('emu', 'sensor', 'set', 'acceleration', '0:0:9.81'); adb('emu', 'sensor', 'set', 'magnetic-field', f'{-22 * math.sin(a):.2f}:{22 * math.cos(a):.2f}:-40')
def info_(): return ' ; '.join(x[0] for x in nodes())
def yon():
    s = [x[0] for x in nodes()]; return s[s.index('Yön') + 1] if 'Yön' in s else None
def openmap(): launch(); ok(r'^Harita', 30); consent(); waitmap(); time.sleep(14)
def rot(r): adb('shell', 'cmd', 'window', 'user-rotation', 'lock', str(r)); adb('shell', 'wm', 'user-rotation', 'lock', str(r)); time.sleep(8)
def layout_map():
    go['move'] = False; time.sleep(16); launch(); seek(r'^Ayarlar'); time.sleep(2); seek(r'^.{0,3}Arabadaki ana sayfa'); time.sleep(3)
    ok(r'^Telefon ekranı'); ok(r'^Kadran$', hi=1500); 
    for _ in range(3):
        if ok(r'^Kaldır$', 3): break
        adb('shell', 'input', 'swipe', '100', '2000', '100', '1500', '300')
    for _ in range(3): adb('shell', 'input', 'swipe', '100', '900', '100', '1500', '300')
    time.sleep(4)
    n = [a for a in nodes() if a[0] == 'Harita']; print('SONUC Harita dugmeleri', n); n = [a for a in n if a[1] > 760 and a[2] < 1000]; t(n[0][1], n[0][2]); time.sleep(2); shot(f'{tag}-L1-duzen')
    for _ in range(4): adb('shell', 'input', 'swipe', '100', '2000', '100', '1200', '300')
    ok(r'^Bitti$'); go['move'] = True; time.sleep(25); shot(f'{tag}-L2-ana-sayfa-haritasi')
adb('shell', 'settings', 'put', 'secure', 'immersive_mode_confirmations', 'confirmed'); adb('logcat', '-c'); rot(0)
if part == 'hazirla':
    openmap(); shot(f'{tag}-1-harita'); load_('harita'); launch(); ok(r'^Kadranlar', 20); consent(); ok(r'^Mercek'); consent(); waitmap(); time.sleep(12); shot(f'{tag}-2-Mercek'); load_('Mercek')
if part == 'tam':
    openmap(); shot(f'{tag}-1-harita'); load_('harita')
    go['move'] = False; time.sleep(3)
    for d in (90, 200): mag(d); time.sleep(7); shot(f'{tag}-3-yon{d}'); print('SONUC telefon', d, 'dereceye donuk, uygulama yonu:', yon(), flush=True)
    wake(); ok(r'^Pusula'); time.sleep(5); shot(f'{tag}-4-kuzey-sabit'); print('SONUC kuzey sabitken:', comp(), yon()); launch(); ok(r'^Harita', 20); waitmap(); time.sleep(10); print('SONUC yeniden acinca secim:', comp(), flush=True)
    wake(); ok(r'^Pusula'); time.sleep(5); shot(f'{tag}-5-surus-yonu'); print('SONUC geri:', comp(), flush=True); mag(0); time.sleep(4)
    adb('shell', 'input', 'swipe', '300', '1400', '800', '800', '500'); time.sleep(4); wake(); shot(f'{tag}-6a-kaydirildi'); ok(r'Konumuma dön'); time.sleep(4); shot(f'{tag}-6b-konumuma-don')
    # a route by a long press, with the spoken guidance
    adb('logcat', '-c'); wake(); adb('shell', 'input', 'swipe', '620', '700', '620', '700', '1500'); time.sleep(14); wake(); shot(f'{tag}-7-rota'); print('SONUC rota:', re.findall(r'[^;]*(?:varış|Rota|→)[^;]*', info_())[:3])
    go['move'] = True; time.sleep(12); log = adb('logcat', '-d').decode('utf-8', 'replace'); print('SONUC sesli yonlendirme istegi:', len(re.findall(r'Synthesis request', log)), re.findall(r'Synthesis request.*', log)[:1], flush=True)
    launch(); ok(r'^Kadranlar', 20); consent(); ok(r'^Mercek'); consent(); waitmap(); time.sleep(12); shot(f'{tag}-8-Mercek'); load_('Mercek')
    for d in ('Kokpit', 'Ufuk'): wake(); ok(r'Sonraki kadran'); waitmap(); time.sleep(12); shot(f'{tag}-8-{d}')
    wake(); ok(r'Önceki kadran'); time.sleep(2); wake(); ok(r'Önceki kadran'); time.sleep(3); rot(1); time.sleep(5); shot(f'{tag}-9-yatay-Mercek', 420)
    for d in ('Kokpit', 'Ufuk'): adb('shell', 'input', 'tap', '1200', '500'); time.sleep(1); ok(r'Sonraki kadran'); waitmap(); time.sleep(12); shot(f'{tag}-9-yatay-{d}', 420)
    launch(); rot(1); ok(r'^Harita', 20); waitmap(); time.sleep(12); shot(f'{tag}-9-yatay-Harita', 420); rot(0)
if part == 'iz':
    # the same steps for both versions: the list of dials opened again and again, then Tünel to Mercek
    launch(); ok(r'^Kadranlar', 30); consent(); time.sleep(3); shot(f'{tag}-i0', 360); ok(r'^Tünel$'); time.sleep(4); consent(); goto('Tünel')
    for i in (1, 2, 3):
        ok(r'^Kadran seç', 3) or (t(540, 1250), ok(r'^Kadran seç')); time.sleep(3); shot(f'{tag}-i{i}', 360); ok(r'^Tünel$'); time.sleep(5)
    goto('Mercek'); shot(f'{tag}-i4-Mercek', 360); ok(r'^Kadran seç', 3) or (t(540, 1250), ok(r'^Kadran seç')); time.sleep(3); shot(f'{tag}-i5', 360)
if part == 'izin': openmap()
if part == 'duzen':
    layout_map(); a = comp(); ok(r'^Pusula'); time.sleep(5); b = comp(); shot(f'{tag}-L3-kuzey'); ok(r'^Pusula'); time.sleep(4); print('SONUC ana sayfa haritasi pusulasi:', a, '|', b, '|', comp(), flush=True)
def name_():
    s = [x[0] for x in nodes()]; return s[s.index('Önceki kadran') + 1] if 'Önceki kadran' in s else None
def goto(d):
    for _ in range(14):
        if name_() == d: break
        w, h = (540, 1250) if adb('shell', 'dumpsys', 'window', 'displays').decode().find('cur=1080x') > 0 else (1200, 540)
        adb('shell', 'input', 'tap', str(w), str(h)); time.sleep(1); ok(r'^Sonraki kadran', 4)
    print('SONUC', tag, 'kadran', name_(), 'pusula:', comp(), flush=True); waitmap(); time.sleep(12)
if part == 'kadran':
    launch(); ok(r'^Kadranlar', 30); consent(); time.sleep(3); shot(f'{tag}-K0-secim'); ok(r'^Tünel$'); time.sleep(4); consent(); time.sleep(4); print('SONUC', tag, 'ilk', name_()); goto('Tünel'); shot(f'{tag}-K1-Tunel')
    ok(r'^Sonraki kadran', 3) or (t(540, 1250), ok(r'^Sonraki kadran')); consent(); goto('Mercek'); shot(f'{tag}-K2-Mercek')
    goto('Kokpit'); shot(f'{tag}-K3-Kokpit'); goto('Ufuk'); shot(f'{tag}-K4-Ufuk'); goto('Harita'); shot(f'{tag}-K5-Harita')
    rot(1)
    for d in ('Mercek', 'Kokpit', 'Ufuk'): goto(d); shot(f'{tag}-K6-yatay-{d}', 420)
    rot(0)
if part == 'bolum':
    for name in ('YouTube', 'TV', 'Radyo', 'Web', 'Müzik', 'Video'):
        launch(); r = ok('^' + name, 20, 2080); time.sleep(22); shot(f'{tag}-b-{name}', 300); print('SONUC', tag, 'bolum', name, 'acildi' if r else 'dugme yok', '| calisiyor' if adb('shell', 'pidof', PKG).strip() else '| KAPANDI', '|', info_()[:260], flush=True)
if part == 'yuk':
    openmap(); [load_('harita') for _ in range(2)]; launch(); ok(r'^Kadranlar', 20); consent(); ok(r'^Mercek'); consent(); waitmap(); time.sleep(12); [load_('Mercek') for _ in range(2)]
log = adb('logcat', '-d').decode('utf-8', 'replace'); bad = [l[:230] for l in log.splitlines() if re.search(r'Unknown map property|apply the map|Failed to create the map|FATAL EXCEPTION|ANR in me\.aap|Uncaught', l) and 'UiAutomation' not in l]
print('SONUC', tag, part, 'hata satiri:', len(bad)); print('\n'.join('SONUC HATA ' + b for b in bad[:12]), flush=True); go['run'] = False
