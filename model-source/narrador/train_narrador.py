"""Narrador 1: modelo propio pequeño (inicio aleatorio) que escribe cuentos cortos en español sencillo.
Texto: TinyStories traducido al español (igorshilov/tinystories_spanish, CDLA-Sharing-1.0). Los cuentos originales los
generaron GPT-3.5/GPT-4 y la traducción la hizo otro modelo: los pesos son propios, los datos no.
Uso: train_narrador.py cuentos.parquet validacion.parquet tokenizer.json salida/ minutos"""
import sys,os,time,math,random,json,re,multiprocessing as mp,torch,torch.nn.functional as F,pyarrow.parquet as pq
sys.path.insert(0,os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','lector'))
import lector_tok as T
from lector_model import Lector,container
CFG=dict(d=128,heads=4,layers=6,context=256,ff=512);BATCH_TOKENS=9000;LR=2e-3
STOP=set('habia tenia estaba queria entonces porque cuando donde mucho mucha muchos muchas tambien despues siempre nunca dijo dia vez erase todos todas juntos felices feliz grande pequeno pequena hacer jugar jugaron gusta gustaba encantaba queria pero para como este esta eran fueron tiene desde hasta sobre entre nada algo muy mas sus una uno unos unas los las del con por que y a de en el la un se su le lo al es era fue no si ya'.split())
def plain(s):
    import unicodedata
    return ''.join(c for c in unicodedata.normalize('NFD',s.lower()) if unicodedata.category(c)!='Mn')
def topic(story,rng):
    """Una a tres palabras de contenido del cuento, para pedirlo como «cuento : gato pelota»."""
    words=[w for w in re.findall(r'[a-zñ]{4,}',plain(story[:500])) if w not in STOP]
    if len(words)<3:return None
    seen=[];[seen.append(w) for w in words if w not in seen]
    return ' '.join(rng.sample(seen[:14],min(len(seen),rng.randint(1,3))))
def encode(tok,story,rng,limit):
    story=re.sub(r'\s+',' ',story).strip();t=topic(story,rng)
    if t is None:return None
    head=[2,3]+tok.encode('cuento : '+t)+[4];body=tok.encode(story);room=limit-len(head)-1
    if len(body)<40:return None
    return head+body[:room]+([5] if len(body)<=room else [])
def producer(path,merges,queue,seed):
    tok=T.Tokenizer(merges);rng=random.Random(seed);f=pq.ParquetFile(path)
    while True:
        for b in f.iter_batches(batch_size=600,columns=['text_es']):
            items=[e for e in (encode(tok,s,rng,CFG['context']) for s in b.column('text_es').to_pylist() if s) if e]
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
def sample(model,tok,prompt,rng,limit=200,temperature=.8,top=40):
    ids=[2,3]+tok.encode('cuento : '+prompt)+[4];start=len(ids)
    with torch.no_grad():
        while len(ids)<min(CFG['context'],start+limit):
            l=model(torch.tensor([ids]))[0,-1]/temperature;v,i=torch.topk(l,top);p=torch.softmax(v,0);nxt=int(i[torch.multinomial(p,1,generator=rng)])
            if nxt==5:break
            ids.append(nxt)
    return tok.decode(ids[start:])
if __name__=='__main__':
    data,val,tokfile,out,minutes=sys.argv[1],sys.argv[2],sys.argv[3],sys.argv[4],float(sys.argv[5]);os.makedirs(out,exist_ok=True);merges=json.load(open(tokfile))['merges'];tok=T.Tokenizer(merges)
    rng=random.Random(5);held=[e for e in (encode(tok,s,rng,CFG['context']) for s in pq.ParquetFile(val).read_row_group(0,columns=['text_es']).column('text_es').to_pylist()[:400]) if e][:300]
    queue=mp.Queue(maxsize=64);mp.Process(target=producer,args=(data,merges,queue,3),daemon=True).start()
    torch.manual_seed(2);torch.set_num_threads(int(sys.argv[6]) if len(sys.argv)>6 else 3);model=Lector(tok.vocab_size,**CFG);opt=torch.optim.AdamW(model.parameters(),lr=LR,weight_decay=.01,betas=(.9,.98))
    params=sum(t.numel() for t in model.tensors());print('params',params,flush=True);start=time.time();budget=minutes*60;step=0;seen=0;nextsave=900;log=open(os.path.join(out,'training-log.txt'),'a');gen=torch.Generator().manual_seed(1)
    def heldloss():
        model.eval();tot=0;n=0
        with torch.no_grad():
            for i in range(0,len(held),30):
                x,y=collate(held[i:i+30]);l=F.cross_entropy(model(x).view(-1,tok.vocab_size),y.view(-1),ignore_index=-100,reduction='sum');tot+=l.item();n+=int((y!=-100).sum())
        model.train();return tot/n
    def save():
        open(os.path.join(out,'narrador1.bin'),'wb').write(container(model.weights(),'\n'.join(tok.vocab_lines())+'\n',tok.tokenizer_json()));torch.save(model.state_dict(),os.path.join(out,'state.pt'))
    while True:
        el=time.time()-start
        if el>budget:break
        lr=LR*min(1,(step+1)/500)*(0.05+0.95*0.5*(1+math.cos(math.pi*el/budget)))
        for g in opt.param_groups:g['lr']=lr
        x,y=collate(queue.get());loss=F.cross_entropy(model(x).view(-1,tok.vocab_size),y.view(-1),ignore_index=-100);opt.zero_grad();loss.backward();torch.nn.utils.clip_grad_norm_(model.parameters(),1.0);opt.step();step+=1;seen+=int((y!=-100).sum())
        if step%200==0:
            line=f'step {step} min {el/60:.1f} loss {loss.item():.3f} lr {lr:.5f} tokens {seen} tok/s {seen/el:.0f}';print(line,flush=True);log.write(line+'\n');log.flush()
        if el>nextsave:
            nextsave+=1500;save();model.eval();line=f'EVAL min {el/60:.1f} heldout_loss {heldloss():.3f} | gato pelota: '+sample(model,tok,'gato pelota',gen)[:500];model.train();print(line,flush=True);log.write(line+'\n');log.flush()
    save();hl=heldloss();model.eval();ex={p:sample(model,tok,p,gen) for p in ['gato pelota','luna','perro amigo parque','dragon']};line=f'FINAL steps {step} tokens {seen} heldout_loss {hl:.3f}';print(line,flush=True);log.write(line+'\n')
    json.dump({'name':'Banana Narrador 1','external_weights':False,'initialization':'random','parameters':params,'layers':CFG['layers'],'width':CFG['d'],'heads':CFG['heads'],'context_tokens':CFG['context'],'vocab_size':tok.vocab_size,'training_text':'TinyStories en español (igorshilov/tinystories_spanish, CDLA-Sharing-1.0): cuentos generados por GPT-3.5/GPT-4 y traducidos automáticamente; un archivo de 264965 cuentos','steps':step,'training_tokens':seen,'heldout_loss':hl,'samples':ex,'limitations':'Sólo cuentos cortos en español muy simple. No responde preguntas ni conversa. Puede repetirse o perder el hilo.'},open(os.path.join(out,'model-card.json'),'w'),ensure_ascii=False,indent=1)
