"""Narrador 2: continúa Narrador 1 y suma charla simple. Los intercambios (frase → respuesta) se extraen de los diálogos entre
comillas de los mismos cuentos de TinyStories en español; no se usa ningún otro conjunto. Sigue entrenando cuentos para no perderlos.
Uso: train_charla.py cuentos.parquet validacion.parquet tokenizer.json salida/ minutos estado_narrador1.pt [hilos]"""
import sys,os,time,math,random,json,re,unicodedata,multiprocessing as mp,torch,torch.nn.functional as F,pyarrow.parquet as pq
sys.path.insert(0,os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','lector'));sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import lector_tok as T,train_narrador as N
from lector_model import Lector,container
CFG=N.CFG;LR=1e-3;CHAT_SHARE=.5
QUOTE=re.compile(r'["“«]([^"”»]{2,160})["”»]');CUE=re.compile(r'(respond|contest|dijo|dice|pregunt|exclam|grit|susurr)[^.!?]*[:,]\s*$');NARRATION=re.compile(r'^(dijo|dice|pregunt|respond|grit|exclam|su mam|su pap)',re.I)
def plain(s):
    s=''.join(c for c in unicodedata.normalize('NFD',s.lower()) if unicodedata.category(c)!='Mn');return re.sub(r'\s+',' ',re.sub('[¿?¡!.,]',' ',s)).strip()
NAMED=re.compile(r'(?<=[a-záéíóúñ,;] )[A-ZÁÉÍÓÚÑ][a-záéíóúñ]+')
def personal(reply):
    """La respuesta nombra a alguien del cuento (un nombre propio en medio de la frase, «mamá», «papá»…): no sirve fuera del cuento."""
    return bool(NAMED.search(reply)) or bool(re.search(r'\b(mam[áa]|pap[áa]|mami|papi|abuel[ao]|hij[ao])\b',reply.lower()))
def exchanges(story):
    """Pares (frase, respuesta) de dos citas seguidas cuando la narración entre ambas anuncia que otro contesta."""
    ms=list(QUOTE.finditer(story));out=[]
    for a,c in zip(ms,ms[1:]):
        gap=story[a.end():c.start()];u=a.group(1).strip();r=c.group(1).strip().rstrip(',').strip()
        if len(gap)>90 or '\n\n' in gap or u.endswith(',') or NARRATION.match(u) or NARRATION.match(r):continue
        if not(CUE.search(gap) or u.endswith('?')):continue
        if 1<=len(u.split())<=22 and 2<=len(r.split())<=28 and not personal(r):out.append((u,r))
    return out
def encode_chat(tok,u,r,rng):
    head=[2,3]+tok.encode('charla : '+(plain(u) if rng.random()<.6 else u))+[4];body=tok.encode(r)
    if len(head)>60 or len(body)>70 or not body:return None
    return head+body+[5]
def producer(path,merges,queue,seed):
    tok=T.Tokenizer(merges);rng=random.Random(seed);f=pq.ParquetFile(path)
    while True:
        for b in f.iter_batches(batch_size=600,columns=['text_es']):
            items=[]
            for s in b.column('text_es').to_pylist():
                if not s:continue
                pairs=exchanges(s)
                for u,r in pairs:
                    e=encode_chat(tok,u,r,rng)
                    if e:items.append(e)
                if rng.random()<.22:
                    e=N.encode(tok,s,rng,CFG['context'])
                    if e:items.append(e)
            items.sort(key=len);batches=[];cur=[]
            for e in items:
                if cur and (len(cur)+1)*len(e)>N.BATCH_TOKENS:batches.append(cur);cur=[]
                cur.append(e)
            if cur:batches.append(cur)
            rng.shuffle(batches)
            for x in batches:queue.put(x)
def reply(model,tok,message,gen,temperature=.7,top=20):
    ids=[2,3]+tok.encode('charla : '+plain(message))+[4];start=len(ids)
    with torch.no_grad():
        while len(ids)<start+60:
            l=model(torch.tensor([ids]))[0,-1]/temperature;v,i=torch.topk(l[5:],top);p=torch.softmax(v,0);nxt=int(i[torch.multinomial(p,1,generator=gen)])+5
            if nxt==5:break
            ids.append(nxt)
    return tok.decode(ids[start:])
PROBES=['hola','como estas','quieres jugar conmigo','estoy triste','gracias','que te gusta hacer','tengo un perro','hace frio hoy','como te llamas','me ayudas']
if __name__=='__main__':
    data,val,tokfile,out,minutes,init=sys.argv[1],sys.argv[2],sys.argv[3],sys.argv[4],float(sys.argv[5]),sys.argv[6];os.makedirs(out,exist_ok=True);merges=json.load(open(tokfile))['merges'];tok=T.Tokenizer(merges)
    rng=random.Random(5);vs=[s for s in pq.ParquetFile(val).read_row_group(0,columns=['text_es']).column('text_es').to_pylist()[:3000] if s]
    held_story=[e for e in (N.encode(tok,s,rng,CFG['context']) for s in vs[:400]) if e][:300];held_chat=[e for e in (encode_chat(tok,u,r,rng) for s in vs for u,r in exchanges(s)) if e][:600]
    queue=mp.Queue(maxsize=64);mp.Process(target=producer,args=(data,merges,queue,3),daemon=True).start()
    torch.manual_seed(2);torch.set_num_threads(int(sys.argv[7]) if len(sys.argv)>7 else 1);model=Lector(tok.vocab_size,**CFG);model.load_state_dict(torch.load(init,weights_only=True));opt=torch.optim.AdamW(model.parameters(),lr=LR,weight_decay=.01,betas=(.9,.98))
    start=time.time();budget=minutes*60;step=0;seen=0;nextsave=900;log=open(os.path.join(out,'training-log.txt'),'a');gen=torch.Generator().manual_seed(1);print('held',len(held_story),len(held_chat),flush=True)
    def heldloss(held):
        model.eval();tot=0;n=0
        with torch.no_grad():
            for i in range(0,len(held),30):
                x,y=N.collate(held[i:i+30]);l=F.cross_entropy(model(x).view(-1,tok.vocab_size),y.view(-1),ignore_index=-100,reduction='sum');tot+=l.item();n+=int((y!=-100).sum())
        model.train();return tot/n
    def save():
        open(os.path.join(out,'narrador2.bin'),'wb').write(container(model.weights(),'\n'.join(tok.vocab_lines())+'\n',tok.tokenizer_json()));torch.save(model.state_dict(),os.path.join(out,'state.pt'))
    line=f'START cuentos {heldloss(held_story):.3f} charla {heldloss(held_chat):.3f}';print(line,flush=True);log.write(line+'\n')
    while True:
        el=time.time()-start
        if el>budget:break
        lr=LR*min(1,(step+1)/300)*(0.05+0.95*0.5*(1+math.cos(math.pi*el/budget)))
        for g in opt.param_groups:g['lr']=lr
        x,y=N.collate(queue.get());loss=F.cross_entropy(model(x).view(-1,tok.vocab_size),y.view(-1),ignore_index=-100);opt.zero_grad();loss.backward();torch.nn.utils.clip_grad_norm_(model.parameters(),1.0);opt.step();step+=1;seen+=int((y!=-100).sum())
        if step%200==0:
            line=f'step {step} min {el/60:.1f} loss {loss.item():.3f} lr {lr:.5f} tokens {seen} tok/s {seen/el:.0f}';print(line,flush=True);log.write(line+'\n');log.flush()
        if el>nextsave:
            nextsave+=1800;save();model.eval();line=f'EVAL min {el/60:.1f} cuentos {heldloss(held_story):.3f} charla {heldloss(held_chat):.3f} | '+' / '.join(p+' → '+reply(model,tok,p,gen) for p in PROBES[:5]);model.train();print(line,flush=True);log.write(line+'\n');log.flush()
    save();hs,hc=heldloss(held_story),heldloss(held_chat);model.eval();ex={p:[reply(model,tok,p,gen) for _ in range(2)] for p in PROBES};st={p:N.sample(model,tok,p,gen) for p in ['gato pelota','perro parque']}
    line=f'FINAL steps {step} tokens {seen} cuentos {hs:.3f} charla {hc:.3f}';print(line,flush=True);log.write(line+'\n')
    json.dump({'name':'Banana Narrador 2 (cuentos y charla simple)','external_weights':False,'continues_from':'Narrador 1','parameters':sum(t.numel() for t in model.tensors()),'layers':CFG['layers'],'width':CFG['d'],'heads':CFG['heads'],'context_tokens':CFG['context'],'vocab_size':tok.vocab_size,'training_text':'TinyStories en español (igorshilov/tinystories_spanish, CDLA-Sharing-1.0): cuentos generados por GPT-3.5/GPT-4 y traducidos automáticamente; la charla son pares de citas seguidas de esos mismos cuentos, sin las respuestas que nombran a un personaje','steps':step,'training_tokens':seen,'heldout_story_loss':hs,'heldout_chat_loss':hc,'chat_samples':ex,'story_samples':st,'limitations':'Responde como un personaje de cuento infantil: frases cortas y simples. No sabe datos, no recuerda la conversación y puede contestar algo que no viene al caso.'},open(os.path.join(out,'model-card.json'),'w'),ensure_ascii=False,indent=1)
