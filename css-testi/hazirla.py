# Makes copies of the home page: without the player's stylesheet, with all of it, with one rule of it at a time.
import re, shutil, os
A='fermata/src/main/assets/vedat'; O='css-www'
css=open(A+'/player.css').read(); css=re.sub(r'/\*.*?\*/','',css,flags=re.S)
rules=[];d=0;b=''
for c in css:
    b+=c
    if c=='{': d+=1
    if c=='}':
        d-=1
        if d==0: rules.append(b.strip()); b=''
home=open(A+'/home.html').read().replace("location.href='vedat://'+outbox.shift()","outbox.shift()")
def make(name,text):
    p=f'{O}/{name}'; shutil.copytree(A,p,dirs_exist_ok=True); open(p+'/home.html','w').write(home); open(p+'/player.css','w').write(text)
def decl(css,pat): return re.sub(r'(?<=[;{ ])(?:'+pat+r')\s*:[^;}]*;?','',css)
V={'tam':css}
V['golgesiz']=decl(css,'box-shadow')
V['iclessiz']=re.sub(r',?\s*inset [^,;}()]*(?:\([^;}]*?\)[^,;}]*)?(?=[,;}])','',css)
V['filtresiz']=decl(css,'filter|text-shadow')
V['zeminsiz']=decl(css,'background')
V['ilkyari']='\n'.join(rules[:15]); V['ikinciyari']='\n'.join(rules[15:])
V['sozde']='\n'.join(r for r in rules if ':before' not in r[:20] and ':after' not in r[:20])
V['kaydirmasiz']='\n'.join(r for r in rules if 'slider' not in r)
V['dugmesiz']='\n'.join(r for r in rules if '.round' not in r[:40])
V['dockszuz']='\n'.join(rules[1:])
make('eski','')
for k,v in V.items(): make(k,v)
open(O+'/liste.txt','w').write('')
print(list(V))
