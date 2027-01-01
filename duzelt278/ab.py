# The same still home page in a WebView (the phone's own HTML viewer), without one kind of effect each, turn by turn.
import subprocess, sys, time, re, os
from perfetto.trace_processor import TraceProcessor
def adb(*a,t=90): return subprocess.run(['adb',*a],capture_output=True,timeout=t).stdout.decode('utf-8','replace')
sys.path.insert(0,'duzelt278')
import ek
CSS=dict(ek.CSS,simdiki='',resimli='',eski275='',yeniilk='',yeni='')
base=open('acilis-olcum/'+os.environ.get('TABAN','ana')+'.html').read(); P='com.android.htmlviewer'
print('SONUC viewer',adb('shell','pm','list','packages',P).strip())
only=sys.argv[1:] or list(CSS)
FILE={'yeniilk':'acilis-olcum/yeniilk.html','yeni':'acilis-olcum/yeni.html','resimli':'acilis-olcum/resimli.html','eski275':'acilis-olcum/eski275.html'}
for k in only:
    open('x.html','w').write((open(FILE[k]).read() if k in FILE else base).replace('<!--EK-->','<style>'+CSS[k]+'</style>')); adb('push','x.html',f'/data/local/tmp/{k}.html'); adb('shell','chmod','644',f'/data/local/tmp/{k}.html')
res={k:[] for k in only}; mem={}
for turn in range(6):
    for k in only:
        adb('shell','am','force-stop',P); time.sleep(2.5)
        p=subprocess.Popen('adb shell perfetto -o /data/misc/perfetto-traces/b.pftrace -t 12s -b 64mb sched view webview gfx am',shell=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL); time.sleep(1.5)
        adb('shell','am','start','-n',P+'/.HTMLViewerActivity','-a','android.intent.action.VIEW','-t','text/html','-d',f'file:///data/local/tmp/{k}.html')
        p.wait(timeout=90); adb('pull','/data/misc/perfetto-traces/b.pftrace','/tmp/b.pftrace')
        mem.setdefault(k,[]).append(int((re.findall(r'TOTAL PSS:\s+(\d+)',adb('shell','dumpsys','meminfo',P)) or [0])[0]))
        if turn==0: open(f'/tmp/{k}.png','wb').write(subprocess.run(['adb','exec-out','screencap','-p'],capture_output=True).stdout)
        tp=TraceProcessor(trace='/tmp/b.pftrace')
        r=list(tp.query(f"select sum(s.dur)/1e6 ms from sched s join thread t using(utid) join process p using(upid) where p.name='{P}' and t.name like 'Chrome_InProcGp%'"))[0].ms
        m=list(tp.query(f"select max(s.dur)/1e6 ms,sum(s.dur)/1e6 su from slice s join thread_track k on s.track_id=k.id join thread t using(utid) join process p using(upid) where p.name='{P}' and t.is_main_thread=1 and s.name='postAndWait'"))[0]
        tp.close(); res[k].append((r or 0,m.ms or 0,m.su or 0))
med=lambda v:sorted(v)[len(v)//2]
for k in only: res[k]=res[k][1:]
for k in only: print('SONUC ab',k,'gpu islemci=%d ms'%med([x[0] for x in res[k]]),'en uzun bekleme=%d'%med([x[1] for x in res[k]]),'toplam bekleme=%d'%med([x[2] for x in res[k]]),'|',' '.join('%d'%x[2] for x in res[k]),flush=True)
sys.path.insert(0,'css-testi')
from PIL import Image
import base64,io
for k in only[:1]+only[-1:]:
    try:
        b=io.BytesIO(); Image.open(f'/tmp/{k}.png').convert('RGB').resize((270,600)).save(b,'JPEG'); s=base64.b64encode(b.getvalue()).decode()
        for i in range(0,len(s),2000): print('IMG',k,i//2000,s[i:i+2000])
    except Exception as e: print('resim yok',e)

for k in only: print('SONUC bellek',k,sorted(mem[k])[len(mem[k])//2]//1024,'MB',[m//1024 for m in mem[k]])
