import ast,re
S='/tmp/claude-0/-home-claude/43305178-9979-528f-a606-6e2df3851f53/scratchpad/data/'
en=ast.literal_eval(open(S+'en.lit').read())
bn=ast.literal_eval(open(S+'bn.lit').read())
bnmap={tuple(x[0]):x[2] for x in bn}
emoji=set();pres=set()
for line in open('/usr/share/texlive/texmf-dist/tex/generic/unicode-data/emoji-data.txt',encoding='utf8'):
    line=line.split('#')[0].strip()
    if not line:continue
    rng,_,prop=[t.strip() for t in line.partition(';')]
    a,_,b=rng.partition('..');a=int(a,16);b=int(b,16) if b else a
    for c in range(a,b+1):
        if prop=='Emoji':emoji.add(c)
        if prop=='Emoji_Presentation':pres.add(c)
TONE=range(0x1F3FB,0x1F400)
def norm(cps):
    out=[]
    for i,c in enumerate(cps):
        if c in TONE or c==0:
            # tone placeholder removed; make previous char emoji-presentation if needed
            if out and out[-1] in emoji and out[-1] not in pres and (len(out)<2 or out[-1]!=0xFE0F):
                if not (len(out)>=1 and out[-1]==0xFE0F):
                    out.append(0xFE0F)
            continue
        if c==0xFE0F and out and out[-1]==0xFE0F: continue
        out.append(c)
    # collapse double FE0F
    res=[]
    for c in out:
        if c==0xFE0F and res and res[-1]==0xFE0F:continue
        res.append(c)
    return res
# group boundaries
names=[x[1] for x in en]
idx_people=names.index('waving hand')
anch={'animals':0x1F435,'food':0x1F347,'travel':0x1F30D,'activities':0x1F383,'objects':0x1F453,'symbols':0x1F3E7,'flags':0x1F3C1}
bounds={}
for i,x in enumerate(en):
    if len(x[0])==1 and x[0][0] in anch.values():
        for g,a in anch.items():
            if x[0][0]==a and g not in bounds: bounds[g]=i
order=[('smileys',0),('people',idx_people)]+sorted(bounds.items(),key=lambda kv:kv[1])
def group_of(i):
    g='smileys'
    for name,start in order:
        if i>=start:g=name
    return g
rows=[];seen=set()
for i,(cps,name,sn,kw,_) in enumerate(en):
    cps2=norm(cps)
    s=''.join(chr(c) for c in cps2)
    if s in seen:continue
    seen.add(s)
    g=group_of(i)
    bname=bnmap.get(tuple(cps),'')
    words=sorted(set([w.lower() for w in kw if w and not w.startswith('gb')]+name.lower().replace(':',' ').replace('’',"'").split()))
    rows.append('\t'.join([g,s,name.replace('\t',' '),' '.join(words),bname.replace('\t',' ')]))
open('app/src/main/assets/emoji.tsv','w',encoding='utf8').write('\n'.join(rows)+'\n')
from collections import Counter
print(len(rows),Counter(r.split('\t')[0] for r in rows))
for r in rows[165:172]:print(r)
