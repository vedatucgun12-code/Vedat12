# The start of the 277 app with all permissions, and with one of them refused: when does the home page begin, when is it seen?
import statistics
exec(open('duzelt278/cdp.py').read())
T = "(function(){var e=performance.getEntriesByType('paint')[0];return JSON.stringify([performance.timeOrigin,e?e.startTime:null])})()"
def state(perm, ok):
    sh('pm', 'grant' if ok else 'revoke', P, perm)
    if not ok: sh('pm', 'set-permission-flags', P, perm, 'user-set', 'user-fixed')
    else: sh('pm', 'clear-permission-flags', P, perm, 'user-set', 'user-fixed')
V, N = 'android.permission.READ_MEDIA_VIDEO', 'android.permission.POST_NOTIFICATIONS'
start(25); Page().ws.close()
def run(name, n=12):
    r = []
    for k in range(n):
        sh('am', 'force-stop', P); time.sleep(3); t0 = float(sh('echo $EPOCHREALTIME')); sh('am', 'start', '-n', P + '/me.aap.fermata.ui.activity.MainActivity'); time.sleep(11)
        try: p = Page(); o, f = json.loads(p.js(T)); p.ws.close(); r.append((o - t0 * 1000, (f or 0) + o - t0 * 1000))
        except BaseException as e: print('SONUC', name, k, 'okunamadi', str(e)[:80])
    m = lambda i: round(statistics.median(x[i] for x in r))
    print('SONUC izin', name, len(r), 'acilis | sayfa basladi', m(0), 'ms | ilk cizim', m(1), 'ms |', [round(x[1]) for x in r], flush=True)
run('hepsi verilmis'); state(N, False); run('bildirim izni yok'); state(N, True); state(V, False); run('video izni yok'); state(V, True); run('hepsi verilmis, tekrar', 6)
