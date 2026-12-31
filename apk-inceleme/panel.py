# Is the app's own control panel ever on screen beside the player of the home page?
# Reads the view tree many times while the app starts, comes back, leaves a video or another section.
import re, subprocess, sys, threading, time
sys.argv = [sys.argv[0], sys.argv[1]]
src = open('apk-inceleme/ui.py').read().split('\nversion()\nlaunch()')[0]
exec(src)
tag = sys.argv[1]
LOOP = ("i=0; while [ $i -lt %d ]; do dumpsys activity top | grep -m1 'ControlPanelView{' | sed 's/^ *//' | cut -c1-140; "
        "echo T $(date +%%s%%N | cut -c1-13); i=$((i+1)); done")

def watch(name, action, n=45):
    p = subprocess.Popen(['adb', 'shell', LOOP % n], stdout=subprocess.PIPE, text=True)
    time.sleep(.4)
    action()
    out = p.communicate(timeout=300)[0]
    flags, last = [], None
    for l in out.splitlines():
        m = re.search(r'ControlPanelView\{\S+ (\S)', l)
        if m: last = m[1]
        elif l.startswith('T '):
            flags.append((int(l[2:]), last)); last = None
    seen = [t for t, f in flags if f == 'V']
    span = (seen[-1] - seen[0]) if seen else 0
    known = sum(f is not None for _, f in flags)
    print(f'SONUC panel {tag} {name}: {"IKI PANEL " + str(len(seen)) + " olcumde, " + str(span) + " ms" if seen else "tek panel"} ({known}/{len(flags)} olcum)', flush=True)

def start():
    adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1')

def film(name, action):
    # pictures of the first seconds, one sheet
    p = subprocess.Popen(['adb', 'shell', 'screenrecord', '--time-limit', '9', '--size', '540x1200', '/sdcard/f.mp4'])
    time.sleep(1); action(); p.wait(timeout=60); time.sleep(1)
    adb('pull', '/sdcard/f.mp4', '/tmp/f.mp4')
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', '/tmp/f.mp4', '-vf', 'fps=4,scale=150:-1,tile=9x4', '-frames:v', '1', '/tmp/f.jpg'])
    try: s = base64.b64encode(open('/tmp/f.jpg', 'rb').read()).decode()
    except OSError: return print('film yok', name)
    for i in range(0, len(s), 2000): print(f'IMG {tag}-{name} {i // 2000} {s[i:i + 2000]}')

adb('shell', 'am', 'force-stop', PKG); start(); time.sleep(25)
if tap(r'^Müzik', 0):
    time.sleep(6)
    ok = tap(r'Deneme Sark', 4)
    print('SONUC sarki', tag, 'secildi' if ok else 'BULUNAMADI')
    time.sleep(4)
    adb('shell', 'input', 'keyevent', '127')
    shot(f'{tag}-p1-muzik')
print('SONUC oynatici', tag, re.findall(r'state=PlaybackState \{state=\S+', adb('shell', 'dumpsys', 'media_session').decode('utf-8', 'replace'))[:2])
for k in (1, 2, 3):
    adb('shell', 'am', 'force-stop', PKG); time.sleep(2)
    watch(f'soguk acilis {k}', start, 60)
    time.sleep(6)
shot(f'{tag}-p2-ana-sayfa')
for k, away in enumerate((3, 8, 20), 1):
    adb('shell', 'input', 'keyevent', 'KEYCODE_HOME'); time.sleep(away)
    watch(f'geri donus {k}', start)
adb('shell', 'input', 'keyevent', 'KEYCODE_BACK'); time.sleep(.5)
adb('shell', 'input', 'keyevent', 'KEYCODE_BACK'); time.sleep(4)
watch('geri tusuyla cikip acma', start, 60)
time.sleep(6)
adb('shell', 'am', 'force-stop', PKG); time.sleep(2)
film('film-acilis', start)
time.sleep(12)
# other sections and back to the home page through the bottom bar
def bar(pattern):
    n = [x for x in nodes() if re.search(pattern, x[0]) and x[2] > 2050]
    if not n: print('ALT MENU', pattern, 'BULUNAMADI'); return None
    return n[-1]
home = bar(r'^Ana ')
for sec in (r'^YouTube', r'^TV', r'^Web', r'^(Ayarlar|Settings)'):
    b = bar(sec)
    if not b or not home: continue
    adb('shell', 'input', 'tap', str(b[1]), str(b[2])); time.sleep(7)
    watch('donus ' + sec, lambda: adb('shell', 'input', 'tap', str(home[1]), str(home[2])))
# a video from the app's own list and back
b = bar(r'^(Medya|Video)')
if b:
    adb('shell', 'input', 'tap', str(b[1]), str(b[2])); time.sleep(6)
    if tap(r'Deneme Video', 3):
        time.sleep(6); shot(f'{tag}-p3-video')
        watch('videodan cikis', lambda: adb('shell', 'input', 'keyevent', 'KEYCODE_BACK'))
        shot(f'{tag}-p4-video-sonrasi')
if tag == 'v276':
    launch(); found = None
    for _ in range(6):
        found = find(r'^Kadranlar')
        if found: break
        time.sleep(3)
    if found and tap(r'^Kadranlar', 3):
        time.sleep(3); tap(r'^Kabul et', 0); time.sleep(4)
        tap(r'^Mercek', 3)
        for i in range(14):
            adb('emu', 'geo', 'fix', str(41.945 + i * .0002), str(37.932 + i * .0001), '500', '8', '45'); time.sleep(1)
        time.sleep(6)
        adb('shell', 'dumpsys', 'gfxinfo', PKG, 'reset')
        time.sleep(10); shot(f'{tag}-p5-mercek')
        g = adb('shell', 'dumpsys', 'gfxinfo', PKG).decode('utf-8', 'replace')
        print('SONUC kare', re.findall(r'(Total frames rendered: \d+|Janky frames: [^\n]+)', g)[:2])
        print('SONUC bellek', re.findall(r'TOTAL PSS:\s+\d+', adb('shell', 'dumpsys', 'meminfo', PKG).decode('utf-8', 'replace'))[:1])
