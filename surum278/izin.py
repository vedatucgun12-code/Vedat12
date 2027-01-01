# The start of the 277 app with all permissions, and with one of them refused: when does the home page begin, when is it seen?
import statistics
exec(open('surum278/cdp.py').read())
T = "(function(){var e=performance.getEntriesByType('paint')[0];return JSON.stringify([performance.timeOrigin,e?e.startTime:null])})()"
def state(perm, ok):
    sh('pm', 'grant' if ok else 'revoke', P, perm)
    if not ok: sh('pm', 'set-permission-flags', P, perm, 'user-set', 'user-fixed')
    else: sh('pm', 'clear-permission-flags', P, perm, 'user-set', 'user-fixed')
TAG = sys.argv[1]
V, N = 'android.permission.READ_MEDIA_VIDEO', 'android.permission.POST_NOTIFICATIONS'
def read_(wait):
    t0 = float(sh('echo $EPOCHREALTIME')); sh('am', 'start', '-a', 'android.intent.action.MAIN', '-c', 'android.intent.category.LAUNCHER', '-n', P + '/me.aap.fermata.ui.activity.MainActivity'); time.sleep(wait); p = Page(); o, f = json.loads(p.js(T)); p.ws.close(); return round((f or 0) + o - t0 * 1000)
first = []
for k in range(4):
    # as after the installation: no data, no pictures prepared
    sh('pm', 'clear', P); [sh('pm', 'grant', P, 'android.permission.' + x) for x in ('READ_MEDIA_AUDIO', 'READ_MEDIA_VIDEO', 'POST_NOTIFICATIONS', 'ACCESS_MEDIA_LOCATION', 'ACCESS_FINE_LOCATION', 'ACCESS_COARSE_LOCATION')]; time.sleep(3)
    try: first.append(read_(14))
    except BaseException as e: print('SONUC ilk okunamadi', str(e)[:80])
print('SONUC izin', TAG, 'ILK acilis (veri yokken)', round(statistics.median(first)) if first else None, 'ms', first, flush=True); time.sleep(45)
def run(name, n=12):
    r = []
    for k in range(n):
        sh('am', 'force-stop', P); time.sleep(3); t0 = float(sh('echo $EPOCHREALTIME')); sh('am', 'start', '-a', 'android.intent.action.MAIN', '-c', 'android.intent.category.LAUNCHER', '-n', P + '/me.aap.fermata.ui.activity.MainActivity'); time.sleep(11)
        try: p = Page(); o, f = json.loads(p.js(T)); p.ws.close(); r.append((o - t0 * 1000, (f or 0) + o - t0 * 1000))
        except BaseException as e: print('SONUC', name, k, 'okunamadi', str(e)[:80])
    m = lambda i: round(statistics.median(x[i] for x in r))
    print('SONUC izin', TAG, name, len(r), 'acilis | sayfa basladi', m(0), 'ms | ilk cizim', m(1), 'ms |', [round(x[1]) for x in r], flush=True)
run('hepsi verilmis'); state(N, False); run('bildirim izni yok'); state(N, True)
