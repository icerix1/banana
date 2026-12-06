"""Builds assets/conceptos from published data (no model, no weights):
   - Spanish WordNet of the Multilingual Central Repository 3.0 as packaged by Open Multilingual Wordnet 1.4 (omw-es.xml, CC BY 3.0),
     with the relations between meanings of Princeton WordNet 3.0 (omw-en.xml, WordNet licence), which the Spanish meanings share by number;
   - the Spanish part of ConceptNet 5.7 (CC BY-SA 4.0): the lines of conceptnet-assertions-5.7.0.csv whose two ends start with /c/es/.
   Usage: armar.py omw-es.xml omw-en.xml cn-es.tsv   (see PROCEDENCIA.txt for where each file comes from)"""
import sys,re,unicodedata,collections
from pathlib import Path
root=Path(__file__).resolve().parents[2];out=root/'assets/conceptos'
def key(s):return ''.join(c for c in unicodedata.normalize('NFD',s.lower()) if unicodedata.category(c)!='Mn')
def b36(n):
    d='0123456789abcdefghijklmnopqrstuvwxyz';s=''
    while True:
        s=d[n%36]+s;n//=36
        if n==0:return s
# Princeton relations and how usual each meaning is (place of the meaning inside its English word, 0 = first)
up=collections.defaultdict(list);whole=collections.defaultdict(list);group=collections.defaultdict(list);instance=set();rank={};cur=None;place=0
for line in open(sys.argv[2],encoding='utf-8'):
    if '<LexicalEntry' in line:place=0
    elif '<Sense ' in line:
        m=re.search(r'synset="omw-en-([0-9]+-[a-z])"',line)
        if m:rank[m.group(1)]=min(rank.get(m.group(1),99),place);place+=1
    elif '<Synset ' in line:cur=re.search(r'id="omw-en-([0-9]+-[a-z])"',line).group(1)
    elif '<SynsetRelation' in line:
        t=re.search(r'target="omw-en-([0-9]+-[a-z])"',line).group(1);r=re.search(r'relType="([a-z_]+)"',line).group(1)
        if r=='hypernym':up[cur].append(t)
        elif r=='instance_hypernym':up[cur].append(t);instance.add(cur)
        elif r in('holo_part','holo_substance'):whole[cur].append(t)
        elif r=='holo_member':group[cur].append(t)
# Spanish words of each meaning
words=collections.defaultdict(list);lemma=None
for line in open(sys.argv[1],encoding='utf-8'):
    m=re.search(r'<Lemma writtenForm="([^"]+)"',line)
    if m:lemma=m.group(1).replace('_',' ').replace('&apos;',"'").replace('&amp;','&').strip();continue
    m=re.search(r'<Sense [^>]*synset="omw-es-([0-9]+-[a-z])"',line)
    if m and lemma and not re.search(r'[0-9<>|\t]',lemma) and len(lemma)<=40 and lemma not in words[m.group(1)]:words[m.group(1)].append(lemma)
# The most used Spanish word of a meaning goes first: the place of each word in the app's own spelling list (most used first) decides.
usual={}
for i,line in enumerate(open(root/'assets/palabras/ortografia.txt',encoding='utf-8')):usual.setdefault(line.split('\t')[0].strip(),i)
def plain(w):return usual.get(w,usual.get(w.lower(),10**6+(10**6 if ' ' in w or w!=w.lower() else 0)))
for s in words:words[s].sort(key=plain)
def nearest(s,graph):
    """The closest meanings above that have a Spanish word (meanings without one are stepped over)."""
    found=[];seen={s};front=list(graph.get(s,[]))
    for depth in range(6):
        nxt=[]
        for t in front:
            if t in seen:continue
            seen.add(t)
            if t in words:found.append(t)
            else:nxt+=graph.get(t,[])
        front=nxt
        if not front:break
    return found
ids=sorted(s for s in words if s[-1] in 'nv');index={s:i for i,s in enumerate(ids)}
ups={s:[t for t in nearest(s,up) if t in index] for s in ids};wholes={s:[t for t in nearest(s,whole) if t in index] for s in ids};groups={s:[t for t in nearest(s,group) if t in index] for s in ids}
def back(g):
    r=collections.defaultdict(list)
    for s in ids:
        for t in g[s]:r[t].append(s)
    return r
downs=back(ups);parts=back(wholes);members=back(groups)
def few(l,n):return ' '.join(b36(index[s]) for s in sorted(l,key=lambda s:(plain(words[s][0])>=10**6,rank.get(s,99),s))[:n])
with open(out/'sinsets.txt','w',encoding='utf-8') as f:
    for s in ids:f.write('\t'.join(['|'.join(words[s][:6]),few(ups[s],8),few(downs[s],60),few(wholes[s],8),few(parts[s],40),few(groups[s],8),few(members[s],40),s[-1]+('i' if s in instance else '')])+'\n')
senses=collections.defaultdict(list)
for s in ids:
    for w in words[s]:senses[w].append(s)
# ConceptNet, Spanish to Spanish
def term(u):
    p=u.split('/');return p[3].replace('_',' ') if len(p)>3 and p[2]=='es' else None
related=collections.defaultdict(list);derived=collections.defaultdict(list);kinds=collections.defaultdict(list);facts=collections.defaultdict(list)
SAY={'UsedFor':'se usa para','CapableOf':'puede','AtLocation':'suele estar en','HasProperty':'es','MadeOf':'está hecho de','PartOf':'es parte de','Causes':'causa','HasPrerequisite':'necesita','MotivatedByGoal':'se hace para','CreatedBy':'lo crea','Desires':'quiere','CausesDesire':'da ganas de','ReceivesAction':'se puede'}
def add(d,a,b,cap):
    if b not in d[a] and len(d[a])<cap:d[a].append(b)
for line in open(sys.argv[3],encoding='utf-8'):
    p=line.split('\t')
    if len(p)<4:continue
    r=p[1][3:];a=term(p[2]);b=term(p[3])
    if not a or not b or a==b or re.search(r'[0-9<>|\t]',a+b) or len(a)>40 or len(b)>40:continue
    if r=='RelatedTo':add(related,a,b,30);add(related,b,a,30)
    elif r in('DerivedFrom','EtymologicallyDerivedFrom'):add(derived,a,b,6)
    elif r=='IsA':add(kinds,a,b,8)
    elif r in SAY:add(facts,a,SAY[r]+' '+b,8)
names=sorted(set(senses)|set(related)|set(derived)|set(kinds)|set(facts),key=lambda w:(key(w),w))
with open(out/'lemas.txt','w',encoding='utf-8') as f:
    for w in names:
        if not key(w).strip():continue
        f.write('\t'.join([w,' '.join(b36(index[s]) for s in sorted(senses.get(w,[]),key=lambda s:(rank.get(s,99),s))[:6]),', '.join(related.get(w,[])),', '.join(derived.get(w,[])),', '.join(kinds.get(w,[])),'; '.join(facts.get(w,[]))])+'\n')
print(len(ids),'meanings',len(names),'words',sum(len(v) for v in related.values()),'related',sum(len(v) for v in kinds.values()),'kinds',sum(len(v) for v in facts.values()),'facts')
