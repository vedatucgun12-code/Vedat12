# First frame of the home page in Chrome on the emulator, for copies of the page without one kind of effect each.
import os, re, shutil, subprocess, sys, time, json, urllib.request, http.server, threading, functools
A='fermata/src/main/assets/vedat'; V=sys.argv[1]
def adb(*a,t=60): return subprocess.run(['adb',*a],capture_output=True,timeout=t).stdout.decode('utf-8','replace')
CSS={'simdiki':'','bos':'body *{display:none!important}',
 'filtresiz':'*{filter:none!important}','golgesiz':'*{box-shadow:none!important}',
 'ikisiz':'*{filter:none!important;box-shadow:none!important}',
 'zeminsiz':'*{filter:none!important;box-shadow:none!important}.card,#dock,#dcover,#dock .round,#dock .round.main{background:#0a1430!important}',
 'svgsiz':'.pic,#scene{display:none!important}','docksuz':'#dock{display:none!important}','gizli':'.app svg.pic{filter:none!important}'}
home=open(A+'/home.html').read().replace("location.href='vedat://'+outbox.shift()","outbox.shift()")
shutil.copytree(A,'www',dirs_exist_ok=True); open('www/home.html','w').write(home.replace('</head>','<style>'+CSS[V]+'</style></head>',1))
h=functools.partial(http.server.SimpleHTTPRequestHandler,directory='www'); h.log_message=lambda *a:None
threading.Thread(target=http.server.ThreadingHTTPServer(('',8000),h).serve_forever,daemon=True).start()
adb('shell',"echo 'chrome --disable-fre --no-default-browser-check --no-first-run --disable-gpu-shader-disk-cache --disable-gpu-program-cache' > /data/local/tmp/chrome-command-line")
adb('shell','am','set-debug-app','--persistent','com.android.chrome'); adb('shell','pm','grant','com.android.chrome','android.permission.POST_NOTIFICATIONS')
adb('forward','tcp:9222','localabstract:chrome_devtools_remote')
import websocket
for k in range(5):
    adb('shell','am','force-stop','com.android.chrome'); time.sleep(3); adb('logcat','-c')
    adb('shell','am','start','-n','com.android.chrome/com.google.android.apps.chrome.Main','-d',f'http://10.0.2.2:8000/home.html?{k}'); time.sleep(16)
    try:
        t=[x for x in json.load(urllib.request.urlopen('http://localhost:9222/json')) if x['url'].endswith(f'?{k}')][0]
        w=websocket.create_connection(t['webSocketDebuggerUrl'],suppress_origin=True,timeout=20)
        w.send(json.dumps({'id':1,'method':'Runtime.evaluate','params':{'returnByValue':True,'expression':"(()=>{var n=performance.getEntriesByType('navigation')[0],p=performance.getEntriesByName('first-contentful-paint')[0];return{dcl:Math.round(n.domContentLoadedEventEnd),fcp:p&&Math.round(p.startTime)}})()"}}))
        r=json.loads(w.recv())['result']['result']['value']
    except Exception as e: r=repr(e)
    n=len(re.findall(r'bind attrib 0 name',adb('logcat','-d')))
    print('SONUC sayfa',V,k,r,'cizim programi=',n,flush=True)
