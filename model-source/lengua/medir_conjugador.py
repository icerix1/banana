import sys,collections
sys.path.insert(0,'/home/user/banana/model-source/lengua');import palabras
S=sys.argv[1];table=palabras.forms(S+'/data/lo')
if sys.argv[2]=='list':
    rank={};
    for i,l in enumerate(open(S+'/data/palabras/ortografia.txt',encoding='utf-8')):
        p=l.rstrip('\n').split('\t');rank[p[0]]=i
    count=collections.Counter()
    for f,l in table.items():
        if l.endswith(('ar','er','ir','ír')) and f in rank:count[l]+=1
    verbs=[v for v,n in count.most_common() if n>=12 and v in table][:int(sys.argv[3])]
    open(S+'/verbs.txt','w',encoding='utf-8').write('\n'.join(verbs)+'\n');print(len(verbs),verbs[:15])
else:
    bad=collections.defaultdict(list);total=0;wrong=0;byverb=collections.Counter()
    for line in open(S+'/forms.txt',encoding='utf-8'):
        v,what,f=line.rstrip('\n').split('\t')
        if f=='-':print('sin conjugar',v);continue
        if 'vos' in what and 'vosotros' not in what and f not in table:continue_=True
        total+=1
        if f not in table:wrong+=1;bad[what].append(v+':'+f);byverb[v]+=1
    print('formas',total,'no están en LibreOffice',wrong,round(100*wrong/total,2),'%','verbos con alguna',len(byverb))
    for w,l in sorted(bad.items(),key=lambda x:-len(x[1]))[:int(sys.argv[3])]:print(len(l),w,' '.join(l[:14]))
