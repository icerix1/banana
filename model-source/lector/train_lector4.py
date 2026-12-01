"""Entrena Lector 4 continuando desde Lector 3.2: suma preguntas escritas por personas y la tarea de copiar el dato.
Mezcla: preguntas humanas (SQAC nativo y SQuAD-es traducido) y los ejemplos de plantilla y de charla de Lector 3, para no perderlos.
Uso: train_lector4.py rows.pkl tokenizer.json salida/ minutos estado_inicial.pt sqac_train.json sqac_dev.json squad_es.parquet [hilos]"""
import sys,os,time,math,random,pickle,json,multiprocessing as mp,torch,torch.nn.functional as F
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import lector_tok as T,lector_data as D,lector_select as S,lector_human as H,train_select as TS,eval_human as E
from lector_model import Lector,container
CFG=TS.CFG;LR=4e-4;HUMAN_SHARE=.55;NATIVE_SHARE=.45
def clean(rows):return [((None if ('_' in t or '.txt' in t) else t),s,q,k,a) for t,s,q,k,a in rows]
def producer(rows,native,translated,merges,queue,seed):
    tok=T.Tokenizer(merges);pool=D.Pool(rows);rng=random.Random(seed)
    while True:
        items=[]
        while len(items)<512:
            if rng.random()<HUMAN_SHARE:e=H.item(native if rng.random()<NATIVE_SHARE else translated,tok,rng)
            else:e=S.training_item(pool,tok,rng)
            if e:items.append(e)
        items.sort(key=lambda e:len(e[0]));batches=[];cur=[]
        for e in items:
            if cur and (len(cur)+1)*len(e[0])>TS.BATCH_TOKENS:batches.append(cur);cur=[]
            cur.append(e)
        if cur:batches.append(cur)
        rng.shuffle(batches)
        for b in batches:queue.put(b)
if __name__=='__main__':
    rows=pickle.load(open(sys.argv[1],'rb'));merges=json.load(open(sys.argv[2]))['merges'];out=sys.argv[3];minutes=float(sys.argv[4]);init=sys.argv[5];os.makedirs(out,exist_ok=True)
    native=clean(H.squad_json(sys.argv[6]));dev=clean(H.squad_json(sys.argv[7]));translated=clean(H.squad_parquet(sys.argv[8]));random.Random(7).shuffle(dev)
    tok=T.Tokenizer(merges);hp=D.Pool(rows[84000:86000]);rng=random.Random(99);examples=[]
    while len(examples)<160:
        d=S.draw(hp,rng)
        if d and all(len(tok.encode(s))<150 for s in d[1]):examples.append(d)
    queue=mp.Queue(maxsize=64);mp.Process(target=producer,args=(rows[:80000],native,translated,merges,queue,21),daemon=True).start()
    torch.manual_seed(4);torch.set_num_threads(int(sys.argv[9]) if len(sys.argv)>9 else 3);model=Lector(tok.vocab_size,**CFG);model.load_state_dict(torch.load(init,weights_only=True));opt=torch.optim.AdamW(model.parameters(),lr=LR,weight_decay=.01,betas=(.9,.98))
    start=time.time();budget=minutes*60;step=0;seen=0;nextsave=600;log=open(os.path.join(out,'training-log.txt'),'a')
    print('native',len(native),'translated',len(translated),'dev',len(dev),flush=True)
    def save():
        open(os.path.join(out,'lector4.bin'),'wb').write(container(model.weights(),'\n'.join(tok.vocab_lines())+'\n',tok.tokenizer_json()));torch.save(model.state_dict(),os.path.join(out,'state.pt'))
    def report(tag,n,m):
        by,acc,refuse=TS.evaluate(model,tok,examples[:m]);model.eval();h,_=E.measure(model,tok,dev[:n]);model.train()
        line=f'{tag} plantillas top1 {acc} refuse_absent {refuse} chat {TS.evaluate.chat[0]}/{TS.evaluate.chat[1]} | humanas {h}';print(line,flush=True);log.write(line+'\n');log.flush();return acc,refuse,h
    while True:
        el=time.time()-start
        if el>budget:break
        lr=LR*min(1,(step+1)/300)*(0.06+0.94*0.5*(1+math.cos(math.pi*el/budget)))
        for g in opt.param_groups:g['lr']=lr
        x,y,w=TS.collate(queue.get());logits=model(x);la=F.cross_entropy(logits.view(-1,logits.size(-1)),y.view(-1),ignore_index=-100,reduction='none').view_as(w)
        loss=(la*w).sum()/w.sum();opt.zero_grad();loss.backward();torch.nn.utils.clip_grad_norm_(model.parameters(),1.0);opt.step();step+=1;seen+=int((y!=-100).sum())
        if step%200==0:
            ans=(la*(w==1)).sum()/(w==1).sum();line=f'step {step} min {el/60:.1f} loss {loss.item():.3f} label {ans.item():.3f} lr {lr:.5f} tokens {seen} seq/s {step*x.size(0)/el:.0f}';print(line,flush=True);log.write(line+'\n');log.flush()
        if el>nextsave:nextsave+=1500;save();report(f'EVAL min {el/60:.1f}',80,60)
    save();acc,refuse,h=report(f'FINAL steps {step} tokens {seen}',300,160)
    json.dump({'name':'Banana Lector 4 (selector con preguntas humanas y dato)','external_weights':False,'continues_from':'Lector 3.2','parameters':sum(t.numel() for t in model.tensors()),'layers':CFG['layers'],'width':CFG['d'],'heads':CFG['heads'],'context_tokens':CFG['context'],'vocab_size':tok.vocab_size,'tasks':'si/no: ¿esta oración responde la pregunta?; copiar el dato que responde; escribir una pregunta; elegir respuesta de charla','training_text':'Wikipedia en español (plantillas, CC BY-SA 4.0); SQAC (preguntas humanas nativas, CC BY-SA 4.0); SQuAD-es v1.1 (preguntas humanas traducidas automáticamente del inglés, CC BY 4.0)','native_questions':len(native),'translated_questions':len(translated),'steps':step,'training_tokens':seen,'template_top1':acc,'template_refuse_absent':refuse,'human_dev':h},open(os.path.join(out,'model-card.json'),'w'),ensure_ascii=False,indent=1)
