# Drives the installed app on the emulator: finds things by the text on screen, takes pictures.
import base64, io, re, subprocess, sys, time
from PIL import Image
PKG = 'me.aap.fermata.auto.vedatapp'

def adb(*a):
    return subprocess.run(['adb', *a], capture_output=True, timeout=120).stdout

def nodes():
    adb('shell', 'uiautomator', 'dump', '/sdcard/ui.xml')
    xml = adb('shell', 'cat', '/sdcard/ui.xml').decode('utf-8', 'replace')
    out = []
    for n in re.findall(r'<node [^>]*>', xml):
        text = re.search(r' text="([^"]*)"', n)[1] or re.search(r' content-desc="([^"]*)"', n)[1]
        x1, y1, x2, y2 = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups())
        if text and x2 > x1 and y2 > y1:
            out.append((text, (x1 + x2) // 2, (y1 + y2) // 2))
    return out

def shot(name):
    png = adb('exec-out', 'screencap', '-p')
    im = Image.open(io.BytesIO(png)).convert('RGB')
    im = im.resize((360, im.height * 360 // im.width))
    b = io.BytesIO()
    im.save(b, 'JPEG', quality=65)
    s = base64.b64encode(b.getvalue()).decode()
    for i in range(0, len(s), 2000):
        print(f'IMG {name} {i // 2000} {s[i:i + 2000]}')
    print('TEXT', name, '|', ' ; '.join(t for t, _, _ in nodes())[:1500], flush=True)

def find(pattern):
    return next((n for n in nodes() if re.search(pattern, n[0])), None)

def tap(pattern, scrolls=6):
    for _ in range(scrolls + 1):
        n = find(pattern)
        if n and n[2] < 2150:
            adb('shell', 'input', 'tap', str(n[1]), str(n[2]))
            time.sleep(3)
            print('TAP', pattern, '-> ok')
            return True
        adb('shell', 'input', 'swipe', '540', '1700', '540', '900', '400')
        time.sleep(1.5)
    print('TAP', pattern, '-> BULUNAMADI')
    return False

def launch():
    adb('shell', 'am', 'force-stop', PKG)
    adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1')
    time.sleep(25)

def version():
    print('VERSION', ' '.join(re.findall(r'version(?:Code|Name)=\S+', adb('shell', 'dumpsys', 'package', PKG).decode())))

version()
launch()
tag = sys.argv[1]
shot(f'{tag}-1-acilis')
if tag == 'v274':
    # download a small district, to see that the update keeps it
    tap(r'^Ayarlar')
    if tap(r'Çevrimdışı Haritalarım') and tap(r'^Siirt$', 12):
        time.sleep(5)
        shot(f'{tag}-ilce')
        tap(r'^Tillo$')
        for _ in range(3):
            adb('shell', 'input', 'swipe', '540', '900', '540', '1700', '400')
        time.sleep(2)
        if tap(r'^İndir$') and tap(r'^İndirmeyi onayla$'):
            time.sleep(40)
            for _ in range(5):
                adb('shell', 'input', 'swipe', '540', '900', '540', '1900', '300')
            time.sleep(2)
            shot(f'{tag}-2-indirme')
    sys.exit()

tap(r'^Ayarlar')
if tap(r'Çevrimdışı Haritalarım'):
    time.sleep(3)
    shot(f'{tag}-2-cevrimdisi')
    print('SONUC indirilen harita guncellemeden sonra:', 'DURUYOR' if find(r'Tillo') and find(r'İndirildi') else 'gorunmuyor')
# the spoken guidance inside the real (minified) APK
adb('logcat', '-c')
found = False
for attempt in range(3):
    launch()
    for _ in range(3):
        adb('shell', 'input', 'swipe', '540', '700', '540', '1700', '300')
    time.sleep(3)
    for _ in range(4):
        found = find(r'^Harita') is not None
        if found:
            break
        time.sleep(3)
    if found:
        break
    shot(f'{tag}-harita-yok-{attempt}')
if found and tap(r'^Harita', 2):
    time.sleep(3)
    tap(r'^Kabul et', 0)
    time.sleep(12)
    shot(f'{tag}-5-harita')
    if tap(r'Sesli yönlendirme ayarları', 0):
        shot(f'{tag}-6-ses-ayari')
        tap(r'^Sesi dene$', 0)
        time.sleep(8)
        shot(f'{tag}-7-ses-denendi')
        log = adb('logcat', '-d').decode('utf-8', 'replace')
        lines = [l for l in log.splitlines() if re.search(r'TextToSpeech|GoogleTTS|TTS\.|Failed to speak|requestAudioFocus\(\).*vedatapp', l)]
        print('\n'.join('SONUC log ' + l[19:220] for l in lines[-25:]))
        print('SONUC Turkce ses uyarisi:', 'VAR' if find(r'Türkçe ses yüklü değil|başlatılamadı') else 'yok')
adb('shell', 'am', 'start', '-a', 'android.settings.APPLICATION_DETAILS_SETTINGS', '-d', 'package:' + PKG)
time.sleep(5)
shot(f'{tag}-3-uygulama-bilgisi')
adb('shell', 'input', 'keyevent', 'KEYCODE_HOME')
time.sleep(2)
adb('shell', 'input', 'swipe', '540', '2000', '540', '500', '300')
time.sleep(4)
shot(f'{tag}-4-uygulama-listesi')
