# What the app does between the touch on its icon and the finished home screen: the page's own times and a system trace.
exec(open('duzelt278/cdp.py').read())
TAG = sys.argv[1]
T = """(function(){var n=performance.timing,z=n.navigationStart,o={origin:performance.timeOrigin};['responseEnd','domLoading','domInteractive','domContentLoadedEventEnd','domComplete','loadEventEnd'].forEach(function(k){o[k]=n[k]-z});performance.getEntriesByType('paint').forEach(function(e){o[e.name]=Math.round(e.startTime)});performance.getEntriesByType('resource').forEach(function(e){o[e.name.split('/').pop().slice(0,24)]=Math.round(e.startTime)+'-'+Math.round(e.responseEnd)});return JSON.stringify(o)})()"""
for k in range(3):
    sh('am', 'force-stop', P); time.sleep(3); sh('logcat -c'); t0 = float(sh('echo $EPOCHREALTIME') or 0)
    sh('am', 'start', '-n', P + '/me.aap.fermata.ui.activity.MainActivity'); time.sleep(16); p = Page(); o = json.loads(p.js(T))
    print('SONUC sayfa', TAG, k, 'dokunustan sayfa baslangicina', round(o.pop('origin') - t0 * 1000), 'ms |', o, flush=True); p.ws.close()
sh('am', 'force-stop', P); time.sleep(3)
q = subprocess.Popen('adb shell perfetto -o /data/misc/perfetto-traces/a.pftrace -t 16s -b 128mb sched freq view webview gfx am wm dalvik res -a ' + P, shell=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL); time.sleep(2)
sh('am', 'start', '-n', P + '/me.aap.fermata.ui.activity.MainActivity'); q.wait(timeout=90); adb('pull', '/data/misc/perfetto-traces/a.pftrace', '/tmp/a.pftrace')
