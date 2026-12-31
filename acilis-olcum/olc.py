# Measures how the installed app starts: when the menu and the cards appear, and what keeps the main thread busy.
import subprocess, sys, time, re, io, os
from PIL import Image
PKG='me.aap.fermata.auto.vedatapp'
def adb(*a,t=120): return subprocess.run(['adb',*a],capture_output=True,timeout=t).stdout
def start(): adb('shell','monkey','-p',PKG,'-c','android.intent.category.LAUNCHER','1')
def film(name,pre):
    pre(); time.sleep(3)
    p=subprocess.Popen(['adb','shell','screenrecord','--time-limit','14','--size','540x1200','--bit-rate','6M','/sdcard/f.mp4'])
    time.sleep(1.5); start(); p.wait(timeout=60); time.sleep(1); adb('pull','/sdcard/f.mp4','/tmp/f.mp4')
    subprocess.run('rm -rf /tmp/fr; mkdir /tmp/fr; ffmpeg -loglevel error -i /tmp/f.mp4 -vf "fps=30,scale=135:300" /tmp/fr/%04d.png',shell=True)
    fr=sorted(os.listdir('/tmp/fr')); menu=cards=icon=None
    base=None
    for i,f in enumerate(fr):
        im=Image.open('/tmp/fr/'+f).convert('RGB')
        # bottom menu: many blue/white pixels in the lowest strip; cards: blue pictures in the upper half
        def lit(box): 
            c=im.crop(box); return sum(1 for r,g,b in c.getdata() if b>120 and b>r+25)/((box[2]-box[0])*(box[3]-box[1]))
        if base is None: base=im
        diff=sum(abs(a-b) for p,q in zip(im.resize((27,60)).getdata(),base.resize((27,60)).getdata()) for a,b in zip(p,q))/4860
        if icon is None and diff>25: icon=i
        if icon is None: continue
        if menu is None and lit((4,272,131,290))>.12 and im.getpixel((68,150))[2]<70: menu=i
        if menu is not None and cards is None and lit((5,55,130,190))>.08: cards=i
    ms=lambda i: None if i is None else round((i-icon)*1000/30)
    print('SONUC film',name,'acilis penceresi=0','menu=',ms(menu),'kartlar=',ms(cards),'fark=',None if None in(menu,cards) else round((cards-menu)*1000/30),flush=True)
    return fr,icon
def stop(): adb('shell','am','force-stop',PKG)
def home(): adb('shell','input','keyevent','KEYCODE_HOME')
def back(): adb('shell','input','keyevent','KEYCODE_BACK'); time.sleep(.4); adb('shell','input','keyevent','KEYCODE_BACK')
if __name__=='__main__':
    start(); time.sleep(40); stop()
    for k in range(5): film(f'soguk-{k+1}',stop)
    for k in range(3): film(f'geri-tusu-{k+1}',back)
    for k in range(2): film(f'arka-plan-{k+1}',home)
    stop(); time.sleep(2)
    for k in range(5):
        stop(); time.sleep(3); o=adb('shell','am','start','-W','-n',PKG+'/me.aap.fermata.ui.activity.MainActivity').decode(); print('SONUC am',re.findall(r'(TotalTime: \d+|WaitTime: \d+|LaunchState: \w+)',o),flush=True); time.sleep(9)
    stop(); time.sleep(3)
    cfg='-t 14s -b 128mb sched am wm view webview dalvik res gfx binder_driver input disk'
    p=subprocess.Popen(f'adb shell perfetto -o /data/misc/perfetto-traces/a.pftrace {cfg} -a {PKG}',shell=True); time.sleep(2); start(); p.wait(timeout=90)
    adb('pull','/data/misc/perfetto-traces/a.pftrace','/tmp/a.pftrace')
    stop(); time.sleep(3)
    adb('shell',f'am start -n {PKG}/me.aap.fermata.ui.activity.MainActivity --start-profiler /data/local/tmp/m.trace --sampling 1000 --streaming'); time.sleep(12)
    adb('shell','am','profile','stop',PKG); time.sleep(4); adb('pull','/data/local/tmp/m.trace','/tmp/m.trace')
    print(os.path.exists('/tmp/m.trace') and os.path.getsize('/tmp/m.trace'))
    print(adb('shell','dumpsys','meminfo',PKG).decode()[-1800:])
