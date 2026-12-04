"""Lengua 1: modelo propio (inicio aleatorio, sin pesos ni profesores de otros modelos) entrenado sólo con texto escrito por
personas y de licencia libre: Tatoeba, Wikcionario, Wikisource y Wikipedia en español. Tres pedidos:
  [2,3] "frase : palabra(s)" [4] una oración que las usa [5]
  [2,3] "definir : palabra"  [4] su primera definición [5]
  [2,3] "texto :"            [4] un párrafo [5]
Uso: train_lengua.py carpeta_textos tokenizer.json salida/ minutos [hilos]"""
import sys,os,time,math,random,json,re,hashlib,unicodedata,multiprocessing as mp,torch,torch.nn.functional as F
sys.path.insert(0,os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','lector'))
import lector_tok as T
from lector_model import Lector,container
CFG=dict(d=160,heads=4,layers=6,context=192,ff=640);BATCH_TOKENS=9000;LR=2e-3;MIX=(('frase',.36),('definir',.14),('libros',.30),('wiki',.20))
STOP=set('tengo tiene tenia tienes estaba estoy estas esta este esto esos esas estos estas como cuando donde porque pero para desde hasta sobre entre nada algo mucho mucha muchos muchas tambien despues siempre nunca todo toda todos todas puede puedo puedes quiero quiere quieres hacer hace hizo dijo dice decir haber habia hay ser era eres soy son fue fueron muy mas menos solo aqui alli ella ellos ellas nosotros usted ustedes quien cual cuales cuanto que con por una uno unos unas los las del sus mis tus les nos'.split())
def plain(s):return ''.join(c for c in unicodedata.normalize('NFD',s.lower()) if unicodedata.category(c)!='Mn' or c=='̃')
def held(key,mod=100):return int(hashlib.sha1(key.encode('utf-8')).hexdigest()[:8],16)%mod==0
def topic(sentence,rng):
    """Una o dos palabras de contenido de la oración, tal como están escritas en ella (sin mayúsculas)."""
    words=[w for w in re.findall(r'[a-záéíóúüñ]{4,}',sentence.lower()) if plain(w) not in STOP]
    if not words:words=re.findall(r'[a-záéíóúüñ]{2,}',sentence.lower())
    if not words:return None
    seen=[];[seen.append(w) for w in words if w not in seen]
    return ' '.join(rng.sample(seen,min(len(seen),1 if rng.random()<.6 else 2)))
def example(tok,kind,item,rng,limit):
    if kind=='frase':
        t=topic(item,rng)
        if t is None:return None
        head='frase : '+t;body=item
    elif kind=='definir':head='definir : '+item[0];body=item[1]
    else:head='texto :';body=item
    h=[2,3]+tok.encode(head)+[4];b=tok.encode(body);room=limit-len(h)-1
    if room<8 or len(b)<3:return None
    if len(b)<=room:return h+b+[5]
    if kind in('frase','definir'):return None
    return h+b[:room]
def definitions(work,apart):
    out=[]
    for line in open(os.path.join(work,'wikc.jsonl'),encoding='utf-8'):
        row=json.loads(line)
        if 'd' not in row or len(row['w'])>40 or held(row['w'],50)!=apart:continue
        d=row['d'][0]
        if 10<=len(d)<=300:out.append((row['w'],d))
    return out
def stream(path,rng,buffer=20000):
    pool=[]
    while True:
        with open(path,encoding='utf-8') as f:
            for line in f:
                pool.append(line.rstrip('\n'))
                if len(pool)>=buffer:
                    i=rng.randrange(len(pool));pool[i],pool[-1]=pool[-1],pool[i];yield pool.pop()
def producer(work,merges,queue,seed):
    tok=T.Tokenizer(merges);rng=random.Random(seed);frases=open(os.path.join(work,'frases.txt'),encoding='utf-8').read().split('\n')[:-1];defs=definitions(work,False)
    source={'frase':lambda:rng.choice(frases),'definir':lambda:rng.choice(defs)};libros=stream(os.path.join(work,'libros.txt'),rng);wiki=stream(os.path.join(work,'wiki.txt'),rng)
    source['libros']=lambda:next(libros);source['wiki']=lambda:next(wiki);budget={k:0.0 for k,_ in MIX}
    while True:
        items=[]
        while sum(map(len,items))<BATCH_TOKENS*24:
            kind=min(MIX,key=lambda kw:budget[kw[0]]/kw[1])[0];e=example(tok,kind,source[kind](),rng,CFG['context'])
            if e:items.append(e);budget[kind]+=len(e)
        items.sort(key=len);batches=[];cur=[]
        for e in items:
            if cur and (len(cur)+1)*len(e)>BATCH_TOKENS:batches.append(cur);cur=[]
            cur.append(e)
        if cur:batches.append(cur)
        rng.shuffle(batches)
        for x in batches:queue.put(x)
def collate(batch):
    n=max(len(e) for e in batch);x=torch.zeros(len(batch),n,dtype=torch.long);y=torch.full((len(batch),n),-100,dtype=torch.long)
    for i,ids in enumerate(batch):x[i,:len(ids)]=torch.tensor(ids);y[i,:len(ids)-1]=torch.tensor(ids[1:])
    return x,y
def sample(model,tok,head,rng,start_text='',limit=60,temperature=.7,top=40):
    ids=[2,3]+tok.encode(head)+[4]+(tok.encode(start_text) if start_text else []);start=len(ids)
    with torch.no_grad():
        while len(ids)<min(CFG['context'],start+limit):
            l=model(torch.tensor([ids]))[0,-1]/temperature;l[:5]=-1e9;v,i=torch.topk(l,top);p=torch.softmax(v,0);nxt=int(i[torch.multinomial(p,1,generator=rng)])
            if nxt==5:break
            ids.append(nxt)
    return (start_text+tok.decode(ids[start:])).strip()
PROBES=[('frase : perro',''),('frase : trabajo mañana',''),('frase : ventana',''),('definir : casa',''),('definir : ventana',''),('definir : correr',''),('definir : amistad',''),('texto :','la ciudad de buenos aires'),('texto :','aquella mañana')]
if __name__=='__main__':
    work,tokfile,out,minutes=sys.argv[1],sys.argv[2],sys.argv[3],float(sys.argv[4]);os.makedirs(out,exist_ok=True);merges=json.load(open(tokfile))['merges'];tok=T.Tokenizer(merges);rng=random.Random(5)
    def apart(name,kind,n):
        rows=open(os.path.join(work,name+'-apartado.txt'),encoding='utf-8').read().split('\n')[:n];return [e for e in (example(tok,kind,r,rng,CFG['context']) for r in rows if r) if e]
    heldout={'frases':apart('frases','frase',600),'libros':apart('libros','libros',200),'wiki':apart('wiki','wiki',200),'definir':[e for e in (example(tok,'definir',r,rng,CFG['context']) for r in definitions(work,True)[:500]) if e]}
    queue=mp.Queue(maxsize=96);mp.Process(target=producer,args=(work,merges,queue,3),daemon=True).start()
    torch.manual_seed(2);torch.set_num_threads(int(sys.argv[5]) if len(sys.argv)>5 else 3);model=Lector(tok.vocab_size,**CFG);opt=torch.optim.AdamW(model.parameters(),lr=LR,weight_decay=.01,betas=(.9,.98))
    params=sum(t.numel() for t in model.tensors());print('params',params,flush=True);start=time.time();budget=minutes*60;step=0;seen=0;nextsave=600;log=open(os.path.join(out,'training-log.txt'),'a');gen=torch.Generator().manual_seed(1)
    def heldloss():
        model.eval();res={}
        with torch.no_grad():
            for name,rows in heldout.items():
                tot=0;n=0
                for i in range(0,len(rows),40):
                    x,y=collate(rows[i:i+40]);l=F.cross_entropy(model(x).view(-1,tok.vocab_size),y.view(-1),ignore_index=-100,reduction='sum');tot+=l.item();n+=int((y!=-100).sum())
                res[name]=round(tot/n,3)
        model.train();return res
    def save():
        open(os.path.join(out,'lengua1-float.bin'),'wb').write(container(model.weights(),'\n'.join(tok.vocab_lines())+'\n',tok.tokenizer_json()));torch.save(model.state_dict(),os.path.join(out,'state.pt'))
    def probes():
        model.eval();r={h+(' '+s if s else ''):sample(model,tok,h,gen,s) for h,s in PROBES};model.train();return r
    while True:
        el=time.time()-start
        if el>budget:break
        lr=LR*min(1,(step+1)/500)*(0.05+0.95*0.5*(1+math.cos(math.pi*el/budget)))
        for g in opt.param_groups:g['lr']=lr
        x,y=collate(queue.get());loss=F.cross_entropy(model(x).view(-1,tok.vocab_size),y.view(-1),ignore_index=-100);opt.zero_grad();loss.backward();torch.nn.utils.clip_grad_norm_(model.parameters(),1.0);opt.step();step+=1;seen+=int((y!=-100).sum())
        if step%200==0:
            line=f'step {step} min {el/60:.1f} loss {loss.item():.3f} lr {lr:.5f} tokens {seen} tok/s {seen/el:.0f}';print(line,flush=True);log.write(line+'\n');log.flush()
        if el>nextsave:
            nextsave+=1200;save();line=f'EVAL min {el/60:.1f} apartado {json.dumps(heldloss())} | '+' / '.join(k+' → '+v[:120] for k,v in probes().items());print(line,flush=True);log.write(line+'\n');log.flush()
    save();hl=heldloss();ex=probes();line=f'FINAL steps {step} tokens {seen} apartado {json.dumps(hl)}';print(line,flush=True);log.write(line+'\n')
    json.dump({'name':'Banana Lengua 1','external_weights':False,'external_teacher':False,'initialization':'random','parameters':params,'layers':CFG['layers'],'width':CFG['d'],'heads':CFG['heads'],'context_tokens':CFG['context'],'vocab_size':tok.vocab_size,'tokenizer':'BPE de bytes por palabras, aprendido sobre estos mismos textos',
      'training_text':{'frase':'Tatoeba, oraciones en español (CC BY 2.0 FR)','definir':'Wikcionario en español (CC BY-SA 4.0), primera definición','libros':'Wikisource en español, obras en dominio público o de licencia libre','wiki':'Wikipedia en español, volcado 20231101 (CC BY-SA 4.0)'},'mix_by_tokens':dict(MIX),
      'steps':step,'training_tokens':seen,'minutes':minutes,'heldout_loss_float':hl,'samples':ex,'limitations':'Modelo chico: escribe oraciones cortas con aspecto de español correcto, pero no sabe datos; las definiciones que escribe para palabras que no vio suelen estar mal. Los textos no se filtraron por contenido.'},open(os.path.join(out,'model-card.json'),'w'),ensure_ascii=False,indent=1)
