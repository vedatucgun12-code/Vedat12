# Starts the installed app again and again and films it: first start after install, then 12 cold starts, 4 after the back key.
import sys, statistics, base64, subprocess, time
exec(open('acilis-olcum/olc.py').read().split("if __name__")[0])
tag = sys.argv[1]
import io as _io, contextlib
def one(name, pre):
    b = _io.StringIO()
    with contextlib.redirect_stdout(b): fr, icon = film(name, pre)
    o = b.getvalue(); print(o.replace('SONUC film', 'SONUC film ' + tag).strip(), flush=True)
    m = re.search(r'menu= (\S+) kartlar= (\S+)', o); v = [None if x == 'None' else int(x) for x in m.groups()]
    return v, fr, icon
def sheet(name, fr, icon):
    if icon is None: return
    im = Image.new('RGB', (135 * 14, 600))
    for k in range(28):
        i = icon + k * 9
        if i < len(fr): im.paste(Image.open('/tmp/fr/' + fr[i]).convert('RGB'), ((k % 14) * 135, k // 14 * 300))
    b = _io.BytesIO(); im.save(b, 'JPEG', quality=60); s = base64.b64encode(b.getvalue()).decode()
    for i in range(0, len(s), 2000): print(f'IMG {tag}-{name} {i // 2000} {s[i:i + 2000]}', flush=True)
v, fr, ic = one('ILK', stop); sheet('ilk', fr, ic); time.sleep(75); stop()
res = []
for k in range(12):
    v, fr, ic = one(f'soguk-{k + 1}', stop); res.append(v); time.sleep(5)
    if k == 5: sheet('soguk', fr, ic)
bk = [one(f'geri-{k + 1}', back)[0] for k in range(4)]
def med(r, f): 
    x = [f(a) for a in r if None not in a]; return (round(statistics.median(x)), min(x), max(x), len(x)) if x else None
print('SONUC OZET', tag, 'soguk menu', med(res, lambda a: a[0]), 'kart', med(res, lambda a: a[1]), 'fark', med(res, lambda a: a[1] - a[0]))
print('SONUC OZET', tag, 'geri  menu', med(bk, lambda a: a[0]), 'kart', med(bk, lambda a: a[1]), 'fark', med(bk, lambda a: a[1] - a[0]))
t = []
for k in range(5):
    stop(); time.sleep(3); o = adb('shell', 'am', 'start', '-W', '-a', 'android.intent.action.MAIN', '-c', 'android.intent.category.LAUNCHER', '-n', PKG + '/me.aap.fermata.ui.activity.MainActivity').decode(); t += map(int, re.findall(r'TotalTime: (\d+)', o)); time.sleep(10)
print('SONUC OZET', tag, 'pencere', sorted(t), 'bellek', re.findall(r'TOTAL PSS:\s+\d+', adb('shell', 'dumpsys', 'meminfo', PKG).decode())[:1])
