import re,sys
ROOT='/home/claude/HybridKeyboard/'
aff=open('/usr/share/hunspell/en_US.aff',encoding='utf8',errors='ignore').read().splitlines()
sfx={}  # flag -> list of (strip,add,cond)
i=0
while i<len(aff):
    p=aff[i].split()
    if p and p[0]=='SFX' and len(p)>=4 and p[3].isdigit():
        flag=p[1];n=int(p[3])
        for k in range(n):
            q=aff[i+1+k].split()
            strip=q[2];add=q[3];cond=q[4] if len(q)>4 else '.'
            if strip=='0':strip=''
            if add=='0':add=''
            if '/' in add: add=add.split('/')[0]
            sfx.setdefault(flag,[]).append((strip,add,re.compile(cond+'$')))
        i+=n+1
    else:i+=1
words=set()
stems=set()
for line in open('/usr/share/hunspell/en_US.dic',encoding='utf8',errors='ignore').read().splitlines()[1:]:
    line=line.strip()
    if not line:continue
    w,_,fl=line.partition('/')
    w=w.strip()
    forms=[w]
    stems.add(w)
    for f in fl:
        for strip,add,cond in sfx.get(f,[]):
            if cond.search(w):
                base=w[:len(w)-len(strip)] if strip and w.endswith(strip) else (w if not strip else None)
                if base is None:continue
                forms.append(base+add)
    for x in forms:
        words.add(x)
ok=re.compile(r"^[A-Za-z]+(?:'[a-z]+)?$")
clean=[]
for w in words:
    if not ok.match(w):continue
    if w.endswith("'s") and w not in ("it's","he's","she's","that's","there's","what's","let's","here's","who's","where's","how's"):continue
    if len(w)>18:continue
    clean.append(w)
# frequency ranks
common=[]
for tok in open(ROOT+'tools/common_en.txt',encoding='utf8').read().split():
    if tok not in common:common.append(tok)
lower={}
for w in clean:
    lower.setdefault(w.lower(),[]).append(w)
def canon(lw):
    c=lower.get(lw)
    if not c:return None
    # prefer all-lowercase, else the first (capitalised proper noun)
    for x in c:
        if x==lw:return x
    return sorted(c)[0]
out=[];seen=set()
for tok in common:
    lw=tok.lower()
    if lw=="i" : out.append("I");seen.add("i");continue
    if lw in seen:continue
    c=canon(lw)
    if c is None: 
        if "'" in tok or lw in("lol","omg","btw","asap","fyi","idk","imo","tbh","thx","pls","plz","gonna","wanna","gotta","bro","okay","ok","app","apps","email","online","internet","website"): c=tok
        else: continue
    out.append(c);seen.add(lw)
rest=sorted((lw for lw in lower if lw not in seen and lw!='i' and len(lw)>2),key=lambda s:(0 if canon(s) in stems else 1,0 if canon(s)==s else 1,len(s),s))
for lw in rest:
    out.append(canon(lw))
for extra in ("Bangladesh","Dhaka","WhatsApp","Messenger","Google","Gmail","Facebook","YouTube","Android","Xiaomi","Redmi","Instagram","iPhone","WiFi","Wi-Fi"):
    if extra.lower() not in seen and extra.lower() not in lower: out.append(extra)
open(ROOT+'app/src/main/assets/en_words.txt','w',encoding='utf8').write('\n'.join(out)+'\n')
print(len(out), out[:30], out[900:910])
