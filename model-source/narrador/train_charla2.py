"""Narrador 3: continúa Narrador 2 con charla entre adultos sacada de subtítulos (subtitulos.py) y con memoria de la línea
anterior («charla : anterior | mensaje»). Sigue viendo cuentos y los diálogos de cuentos para no perderlos.
Uso: train_charla2.py cuentos.parquet validacion.parquet tokenizer.json salida/ minutos estado_narrador2.pt pares.jsonl [hilos]"""
import sys,os,time,math,random,json,multiprocessing as mp,torch,torch.nn.functional as F,pyarrow.parquet as pq
sys.path.insert(0,os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','lector'));sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import lector_tok as T,train_narrador as N,train_charla as C
from lector_model import Lector,container
CFG=N.CFG;LR=1e-3;CONTEXT_SHARE=.4
def encode_chat(tok,ctx,u,r,rng,context=None):
    use=ctx and (rng.random()<CONTEXT_SHARE if context is None else context);u2=C.plain(u) if rng.random()<.6 else u
    head=[2,3]+tok.encode('charla : '+((C.plain(ctx)+' | ') if use else '')+u2)+[4];body=tok.encode(r)
    if len(head)>70 or len(body)>60 or not body:return None
    return head+body+[5]
def producer(path,pairs,merges,queue,seed):
    tok=T.Tokenizer(merges);rng=random.Random(seed);f=pq.ParquetFile(path);at=0
    while True:
        for b in f.iter_batches(batch_size=400,columns=['text_es']):
            items=[]
            for s in b.column('text_es').to_pylist():
                if not s:continue
                for u,r in C.exchanges(s):
                    e=C.encode_chat(tok,u,r,rng)
                    if e:items.append(e)
                if rng.random()<.2:
                    e=N.encode(tok,s,rng,CFG['context'])
                    if e:items.append(e)
            for _ in range(900):
                ctx,u,r=pairs[at%len(pairs)];at+=1;e=encode_chat(tok,ctx,u,r,rng)
                if e:items.append(e)
            items.sort(key=len);batches=[];cur=[]
            for e in items:
                if cur and (len(cur)+1)*len(e)>N.BATCH_TOKENS:batches.append(cur);cur=[]
                cur.append(e)
            if cur:batches.append(cur)
            rng.shuffle(batches)
            for x in batches:queue.put(x)
def reply(model,tok,message,gen,previous=None,temperature=.7,top=20):
    ids=[2,3]+tok.encode('charla : '+((C.plain(previous)+' | ') if previous else '')+C.plain(message))+[4];start=len(ids)
    with torch.no_grad():
        while len(ids)<start+60:
            l=model(torch.tensor([ids]))[0,-1]/temperature;v,i=torch.topk(l[5:],top);p=torch.softmax(v,0);nxt=int(i[torch.multinomial(p,1,generator=gen)])+5
            if nxt==5:break
            ids.append(nxt)
    return tok.decode(ids[start:])
PROBES=['hola','como estas','quieres jugar conmigo','estoy triste','gracias','que te gusta hacer','tengo un perro','hace frio hoy','como te llamas','me ayudas','tengo hambre','que hacemos hoy']
if __name__=='__main__':
    data,val,tokfile,out,minutes,init,pairfile=sys.argv[1],sys.argv[2],sys.argv[3],sys.argv[4],float(sys.argv[5]),sys.argv[6],sys.argv[7];os.makedirs(out,exist_ok=True);merges=json.load(open(tokfile))['merges'];tok=T.Tokenizer(merges)
    pairs=[json.loads(l) for l in open(pairfile)];random.Random(4).shuffle(pairs);heldp=pairs[:3000];pairs=pairs[3000:]
    rng=random.Random(5);vs=[s for s in pq.ParquetFile(val).read_row_group(0,columns=['text_es']).column('text_es').to_pylist()[:3000] if s]
    held_story=[e for e in (N.encode(tok,s,rng,CFG['context']) for s in vs[:400]) if e][:300];held_tale=[e for e in (C.encode_chat(tok,u,r,rng) for s in vs for u,r in C.exchanges(s)) if e][:400]
    held_sub=[e for e in (encode_chat(tok,c,u,r,rng,False) for c,u,r in heldp) if e][:600];held_ctx=[e for e in (encode_chat(tok,c,u,r,rng,True) for c,u,r in heldp if c) if e][:600];held_same=[e for e in (encode_chat(tok,c,u,r,rng,False) for c,u,r in heldp if c) if e][:600]
    queue=mp.Queue(maxsize=64);mp.Process(target=producer,args=(data,pairs,merges,queue,3),daemon=True).start()
    torch.manual_seed(2);torch.set_num_threads(int(sys.argv[8]) if len(sys.argv)>8 else 2);model=Lector(tok.vocab_size,**CFG);model.load_state_dict(torch.load(init,weights_only=True));opt=torch.optim.AdamW(model.parameters(),lr=LR,weight_decay=.01,betas=(.9,.98))
    start=time.time();budget=minutes*60;step=0;seen=0;nextsave=900;nextckpt=600;log=open(os.path.join(out,'training-log.txt'),'a');gen=torch.Generator().manual_seed(1);print('pairs',len(pairs),flush=True)
    def heldloss(held):
        model.eval();tot=0;n=0
        with torch.no_grad():
            for i in range(0,len(held),30):
                x,y=N.collate(held[i:i+30]);ls=F.cross_entropy(model(x).view(-1,tok.vocab_size),y.view(-1),ignore_index=-100,reduction='none').view_as(y)
                # sólo cuenta la respuesta (después del separador 4), no el pedido
                for b in range(x.size(0)):
                    k=(x[b]==4).nonzero()[0].item();m=(y[b,k:]!=-100);tot+=ls[b,k:][m].sum().item();n+=int(m.sum())
        model.train();return tot/n
    def losses():return f'cuentos {heldloss(held_story):.3f} charla-cuentos {heldloss(held_tale):.3f} charla-subtitulos {heldloss(held_sub):.3f} | mismas con anterior {heldloss(held_ctx):.3f} sin anterior {heldloss(held_same):.3f}'
    def save():
        open(os.path.join(out,'narrador3.bin'),'wb').write(container(model.weights(),'\n'.join(tok.vocab_lines())+'\n',tok.tokenizer_json()));torch.save(model.state_dict(),os.path.join(out,'state.pt'))
    line='START '+losses();print(line,flush=True);log.write(line+'\n')
    while True:
        el=time.time()-start
        if el>budget:break
        lr=LR*min(1,(step+1)/300)*(0.05+0.95*0.5*(1+math.cos(math.pi*el/budget)))
        for g in opt.param_groups:g['lr']=lr
        x,y=N.collate(queue.get());loss=F.cross_entropy(model(x).view(-1,tok.vocab_size),y.view(-1),ignore_index=-100);opt.zero_grad();loss.backward();torch.nn.utils.clip_grad_norm_(model.parameters(),1.0);opt.step();step+=1;seen+=int((y!=-100).sum())
        if step%200==0:
            line=f'step {step} min {el/60:.1f} loss {loss.item():.3f} lr {lr:.5f} tokens {seen} tok/s {seen/el:.0f}';print(line,flush=True);log.write(line+'\n');log.flush()
        if el>nextckpt:nextckpt+=600;save()
        if el>nextsave:
            nextsave+=1800;save();model.eval();line=f'EVAL min {el/60:.1f} '+losses()+' | '+' / '.join(p+' → '+reply(model,tok,p,gen) for p in PROBES[:6]);model.train();print(line,flush=True);log.write(line+'\n');log.flush()
    save();final=losses();model.eval();ex={p:[reply(model,tok,p,gen) for _ in range(2)] for p in PROBES};st={p:N.sample(model,tok,p,gen) for p in ['gato pelota','perro parque']}
    line=f'FINAL steps {step} tokens {seen} '+final;print(line,flush=True);log.write(line+'\n')
    json.dump({'name':'Banana Narrador 3 (cuentos y charla)','external_weights':False,'continues_from':'Narrador 2','parameters':sum(t.numel() for t in model.tensors()),'layers':CFG['layers'],'width':CFG['d'],'heads':CFG['heads'],'context_tokens':CFG['context'],'vocab_size':tok.vocab_size,'training_text':'TinyStories en español (cuentos generados por GPT-3.5/GPT-4 y traducidos automáticamente, CDLA-Sharing-1.0) y pares de líneas consecutivas de subtítulos de películas en español (OpenSubtitles v2018 vía OPUS, escritos por personas), filtrados','subtitle_pairs':len(pairs),'steps':step,'training_tokens':seen,'heldout':final,'chat_samples':ex,'story_samples':st,'limitations':'Frases cortas de diálogo de película o de cuento. No sabe datos; sólo recuerda la línea anterior; puede contestar algo que no viene al caso.'},open(os.path.join(out,'model-card.json'),'w'),ensure_ascii=False,indent=1)
