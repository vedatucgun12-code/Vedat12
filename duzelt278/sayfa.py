# The page's first picture after a new load in the installed app, turn by turn: as it is, and with the messages to the app waiting for the first picture.
import statistics
exec(open('duzelt278/cdp.py').read())
OLD = 'function send(c){outbox.push(c);if(!sending)pump()}'
H = open(A + 'home.html').read(); i0 = H.index('/* A message to the app is a navigation'); m = H[i0:H.index('setTimeout(begin,1500);', i0) + 23]
SW = "new MutationObserver(function(l){l.forEach(function(x){x.addedNodes.forEach(function(n){var t=n.textContent;if(n.tagName==='SCRIPT'&&t.indexOf(%s)>0){n.textContent=t.replace(%s,function(){return %s}).replace('gps(true);wxShow();applyStyle();','after.push(function(){gps(true)});wxShow();applyStyle();');window.__new=1}})})}).observe(document,{childList:true,subtree:true})" % (json.dumps(OLD), json.dumps(OLD), json.dumps(m))
T = "(function(){var e=performance.getEntriesByType('paint')[0],t=performance.timing;return JSON.stringify([window.__new||0,e?Math.round(e.startTime):null,t.domComplete-t.navigationStart,t.loadEventEnd>0?t.loadEventEnd-t.navigationStart:0])})()"
start(30); p = Page(); r = {0: [], 1: []}
for k in range(30):
    i = k % 2
    if i: sid = p('Page.addScriptToEvaluateOnNewDocument', source=SW)['identifier']
    p.reload(5); v = json.loads(p.js(T))
    if i: p('Page.removeScriptToEvaluateOnNewDocument', identifier=sid)
    if k > 1: r[i].append(v)
    if k < 4: print('SONUC', k, v, flush=True)
for i, n in ((0, 'eski'), (1, 'yeni')):
    print('SONUC sayfa', n, len(r[i]), 'kez | ilk cizim', statistics.median(x[1] or 9999 for x in r[i]), 'ms | dom', statistics.median(x[2] for x in r[i]), '| yukleme bitti', sum(1 for x in r[i] if x[3]), '|', [x[1] for x in r[i]], 'yeni kod', sum(x[0] for x in r[i]), p.log[:2], flush=True)
