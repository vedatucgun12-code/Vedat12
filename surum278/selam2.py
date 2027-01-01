# The welcome filmed on a loading page of the installed app: the built in one and the new text of the page, in turn
exec(open('surum278/cdp.py').read())
import glob, statistics
start(25); p = Page(); H = open(A + 'home.html').read(); m = re.findall(r'<script>(.*?)</script>', H, re.S)[-1]; css = re.search(r'#hello\{.*?@keyframes hello\{[^\n]*', H, re.S).group(0)
SW = "new MutationObserver(function(l){l.forEach(function(x){x.addedNodes.forEach(function(n){if(n.tagName==='SCRIPT'&&n.textContent.indexOf('function pump()')>0&&!window.__new){window.__new=1;n.textContent=%s;var c=document.createElement('style');c.textContent='#hello{animation:none}'+%s;document.documentElement.appendChild(c)}})})}).observe(document,{childList:true,subtree:true})" % (json.dumps(m), json.dumps(css))
def words(g): w, h = g.size; c = g.convert('L').crop((int(w * .18), int(h * .44), int(w * .82), int(h * .56))); return sum(c.histogram()[225:])
R = {0: [], 1: []}
for k in range(12):
    i = k % 2; sid = p('Page.addScriptToEvaluateOnNewDocument', source=SW)['identifier'] if i else None
    p.js('sessionStorage.clear()'); q = subprocess.Popen(['adb', 'shell', 'screenrecord', '--time-limit', '7', '--size', '540x1200', '--bit-rate', '12000000', '/sdcard/f.mp4']); time.sleep(1.5); p('Page.reload', ignoreCache=True); q.wait(); p.wait(1)
    if sid: p('Page.removeScriptToEvaluateOnNewDocument', identifier=sid)
    adb('pull', '/sdcard/f.mp4', '/tmp/f.mp4'); subprocess.run('rm -rf /tmp/fr; mkdir -p /tmp/fr; ffmpeg -y -loglevel error -i /tmp/f.mp4 -vf fps=30,scale=270:-1 /tmp/fr/%04d.png', shell=True)
    F = [Image.open(x).convert('RGB') for x in sorted(glob.glob('/tmp/fr/*.png'))]; b = words(F[-1]); hit = [j for j, g in enumerate(F) if words(g) > b + 250]; R[i].append(len(hit) * 33); print('SONUC selam2', 'yeni' if i else 'eski', len(hit) * 33, 'ms', 'yeni kod', p.js('window.__new||0'), p.log[:1], flush=True)
print('SONUC SELAM2 eski', statistics.median(R[0]), R[0], 'yeni', statistics.median(R[1]), R[1])
