# A new installation without any permission: the home page must be there before the questions of Android
import sys; sys.argv = ['x', 'v281', 'yok']
exec(open('surum278/harita.py').read().split("adb('logcat', '-c')")[0])
go['run'] = False
adb('shell', 'am', 'start', '-a', 'android.intent.action.MAIN', '-c', 'android.intent.category.LAUNCHER', '-n', PKG + '/me.aap.fermata.ui.activity.MainActivity')
for k in range(7): time.sleep(1.2); shot(f'v281-Y{k}', 240); print('SONUC ekranda', k, [x[0] for x in nodes()][:6], flush=True)
for k in range(5):
    n = [a for a in nodes() if re.search(r'^(Allow|İzin ver|Tümüne izin ver|Allow all)$', a[0])]
    if not n: break
    adb('shell', 'input', 'tap', str(n[0][1]), str(n[0][2])); time.sleep(3)
shot('v281-Y9', 240); print('SONUC son', [x[0] for x in nodes()][:12], 'calisiyor', bool(adb('shell', 'pidof', PKG).strip()))
