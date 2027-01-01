# Talks to the page inside the installed app (the emulator is a debug system, so its WebViews can be inspected). Nothing is built.
import json, subprocess, time, re, base64, io, os, sys
import websocket
from PIL import Image
P = 'me.aap.fermata.auto.vedatapp'; A = 'fermata/src/main/assets/vedat/'
def adb(*a, t=90): return subprocess.run(['adb', *a], capture_output=True, timeout=t).stdout
def sh(*a, t=90): return adb('shell', *a, t=t).decode('utf-8', 'replace')
def start(wait=14):
    sh('am', 'force-stop', P); time.sleep(2); sh('am', 'start', '-W', '-a', 'android.intent.action.MAIN', '-c', 'android.intent.category.LAUNCHER', '-n', P + '/me.aap.fermata.ui.activity.MainActivity'); time.sleep(wait)
class Page:
    def __init__(s, new=False):
        s.n = 0; s.new = new; s.log = []; s.served = 0; s.ev = []
        err = None
        for _ in range(30):
            pid = sh('pidof', P).split()
            if pid:
                adb('forward', 'tcp:9333', 'localabstract:webview_devtools_remote_' + pid[0])
                try:
                    import urllib.request
                    l = json.load(urllib.request.urlopen('http://127.0.0.1:9333/json', timeout=8)); l = [x for x in l if 'vedat/home.html' in x['url']]
                    if l: break
                except Exception as e: err = e
            time.sleep(2)
        else: raise SystemExit('SONUC sayfaya baglanamadi ' + str(err))
        time.sleep(1); s.ws = websocket.create_connection(l[0]['webSocketDebuggerUrl'].replace('localhost', '127.0.0.1'), timeout=60, suppress_origin=True)
        s('Runtime.enable'); s('Page.enable')
    def handle(s, m):
        k = m.get('method'); p = m.get('params', {})
        if k == 'Fetch.requestPaused':
            f = p['request']['url'].split('#')[0].split('/')[-1]; s.served += 1
            t = {'html': 'text/html', 'js': 'text/javascript', 'css': 'text/css'}.get(f.split('.')[-1], 'application/octet-stream')
            s.n += 1; s.ws.send(json.dumps({'id': s.n, 'method': 'Fetch.fulfillRequest', 'params': {'requestId': p['requestId'], 'responseCode': 200, 'responseHeaders': [{'name': 'Content-Type', 'value': t + '; charset=utf-8'}], 'body': base64.b64encode(open(A + f, 'rb').read()).decode()}}))
        elif k == 'Runtime.exceptionThrown': s.log.append(json.dumps(p['exceptionDetails'])[:400])
        elif k: s.ev.append(m)
    def __call__(s, method, **p):
        s.n += 1; i = s.n; s.ws.send(json.dumps({'id': i, 'method': method, 'params': p}))
        while True:
            m = json.loads(s.ws.recv())
            if m.get('id') == i: return m.get('result', {'error': m.get('error')})
            s.handle(m)
    def js(s, e):
        r = s('Runtime.evaluate', expression=e, returnByValue=True, awaitPromise=True)
        if 'exceptionDetails' in r: print('SONUC JS', json.dumps(r['exceptionDetails'])[:300])
        return r.get('result', {}).get('value')
    def wait(s, secs):
        end = time.time() + secs
        while time.time() < end:
            s.ws.settimeout(max(.05, end - time.time()))
            try: s.handle(json.loads(s.ws.recv()))
            except websocket.WebSocketTimeoutException: break
        s.ws.settimeout(60)
    def install(s):
        """the new page files instead of the built in ones, in the same place in the same app"""
        h = open(A + 'home.html').read()
        h = re.sub(r'<link rel="stylesheet" href="([^"]+)">', lambda m: '<style>' + open(A + m[1]).read() + '</style>', h)
        h = re.sub(r'<script src="([^"]+)"></script>', lambda m: '<script>' + open(A + m[1]).read() + '</script>', h)
        kill = "for(var i=setTimeout(function(){},0)+50;i>0;i--){clearTimeout(i);cancelAnimationFrame(i)}"
        probe = "/wakeTimer/.test(String(window.driveInit))+' kart '+document.querySelectorAll('#cards .card').length+' '+location.href"
        # in pieces, so that no message is too long
        s.js(kill + "window.__h='';window.stop();1")
        for i in range(0, len(h), 60000): s.js("window.__h+=" + json.dumps(h[i:i + 60000]) + ";1")
        print('SONUC yazilan', s.js('__h.length'), len(h)); r = s('Runtime.evaluate', expression="(function(){var h=__h;document.open();document.write(h);document.close();return document.documentElement.outerHTML.length})()", returnByValue=True); print('SONUC yazma', json.dumps(r)[:300], flush=True); s.wait(6)
        x = s.js(probe)
        if x.startswith('false'):
            print('SONUC document.write olmadi:', x); f = s('Page.getFrameTree')['frameTree']['frame']['id']; s.js(kill + '1'); r = s('Page.setDocumentContent', frameId=f, html=h); print('SONUC icerik', json.dumps(r)[:300]); s.wait(6); x = s.js(probe)
        return x
    def reload(s, secs=9): s('Page.reload', ignoreCache=True); s.wait(secs)
def screen(): return Image.open(io.BytesIO(adb('exec-out', 'screencap', '-p'))).convert('RGB')
def show(im, name, w=300):
    w = w if im.height > im.width else w * 2; b = io.BytesIO(); im.resize((w, im.height * w // im.width)).save(b, 'JPEG', quality=72); t = base64.b64encode(b.getvalue()).decode()
    for i in range(0, len(t), 2000): print(f'IMG {name} {i // 2000} {t[i:i + 2000]}', flush=True)
