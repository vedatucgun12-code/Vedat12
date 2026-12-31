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
make('eski',''); make('tam',css)
for i,r in enumerate(rules): make(f'k{i:02d}',r)
open(O+'/liste.txt','w').write('\n'.join(f'k{i:02d} '+re.sub(r'\s+',' ',r)[:170] for i,r in enumerate(rules)))
print(len(rules))
