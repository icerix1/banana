"""Mide un lector con preguntas humanas apartadas (SQAC dev o test): oración elegida y dato copiado.
Uso: eval_human.py dev.json tokenizer.json estado.pt [cantidad] [salida.json]"""
import sys,os,json,random,re,collections,torch
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import lector_tok as T,lector_select as S,lector_human as H
from lector_model import Lector
from train_select import CFG
def words(s):return re.findall(r'\w+',H.plain(s))
def f1(a,b):
    a,b=words(a),words(b);common=sum((collections.Counter(a)&collections.Counter(b)).values())
    return 0 if not common else 2*common/(len(a)+len(b))
def copy_span(model,tok,ids,sentence,limit=30):
    out,sure=copy_scored(model,tok,ids,sentence,limit);return out
def copy_scored(model,tok,ids,sentence,limit=30):
    """Igual que Lector.datum en la app: el modelo sólo elige en qué palabra de la oración empieza el dato y dónde termina."""
    ws=sentence.split();seqs=[tok.encode(' '.join(ws[w:]))[:limit+1] for w in range(min(len(ws),90))]+[tok.encode(H.NONE)];active=[(w,0) for w in range(len(seqs))];out=[];sure=1.0
    def opens(t):
        x=tok.decode([t]);return not x or not x[0].isalnum()
    while len(out)<limit:
        l=model(torch.tensor([ids+out]))[0,-1];allowed={seqs[w][p] for w,p in active if p<len(seqs[w])}
        stop=bool(out) and any(p==len(seqs[w]) or opens(seqs[w][p]) for w,p in active)
        if not allowed and not stop:break
        best=max(allowed,key=lambda t:l[t].item()) if allowed else 5
        pr=torch.softmax(l,0)
        if stop and (not allowed or l[5].item()>=l[best].item()):sure=min(sure,pr[5].item());break
        sure=min(sure,pr[best].item());active=[(w,p+1) for w,p in active if p<len(seqs[w]) and seqs[w][p]==best];out.append(best)
    return out,sure
def measure(model,tok,rows,span=True):
    yes=tok.encode('si')[0];no=tok.encode('no')[0];hit=0;n=0;em=0;f=0;spans=0;inside=0;saved=[];none=0;wrong_none=0;wrong_n=0
    with torch.no_grad():
        for t,sents,question,k,answer in rows:
            q=H.plain(question);best=-1;bp=-1
            if len(tok.encode(q))>40 or any(len(tok.encode(s))>165 for s in sents):continue
            ps=[]
            for i,s in enumerate(sents):
                p=0
                for prev in ([sents[i-1],None] if i>0 else [None]):
                    e=S.encode_pair(tok,None,prev,s,q,True,limits=(400,60));ids=e[0][:e[1]]
                    if len(ids)>500:continue
                    l=model(torch.tensor([ids]))[0,-1];p=max(p,torch.softmax(l[[yes,no]],0)[0].item())
                    ps.append(p)
                if p>bp:bp=p;best=i
            n+=1;hit+=best==k;got=None;second=sorted(ps)[-2] if len(ps)>1 else 0;gs=None
            if span:
                e=H.encode_span(tok,sents[k],q,answer)
                if e:
                    ids=e[0][:e[1]];out,gs=copy_scored(model,tok,ids,sents[k])
                    # y sobre una oración que no trae el dato: ¿dice «ninguno»?
                    other=[i for i in range(len(sents)) if i!=k and answer not in sents[i]]
                    if other:
                        e2=H.encode_span(tok,sents[other[0]],q,answer)
                        if e2:o2,_=copy_scored(model,tok,e2[0][:e2[1]],sents[other[0]]);wrong_n+=1;wrong_none+=tok.decode(o2).strip()==H.NONE
                    got=tok.decode(out).strip();spans+=1;none+=got==H.NONE;em+=words(got)==words(answer);f+=f1(got,answer);inside+=bool(got) and H.plain(got).replace(' ','') in H.plain(sents[k]).replace(' ','')
            saved.append({'title':t,'sentences':sents,'question':question,'target':k,'answer':answer,'picked':best,'confidence':round(bp,4),'second':round(second,4),'span':got,'span_confidence':None if gs is None else round(gs,4)})
    return {'questions':n,'sentence_top1':round(hit/max(1,n),4),'span_exact':round(em/max(1,spans),4),'span_f1':round(f/max(1,spans),4),'span_literal':round(inside/max(1,spans),4),'said_none_on_right_sentence':round(none/max(1,spans),4),'said_none_on_wrong_sentence':round(wrong_none/max(1,wrong_n),4),'sentences_per_question':round(sum(len(r[1]) for r in rows)/len(rows),1)},saved
if __name__=='__main__':
    rows=H.squad_parquet(sys.argv[1]) if sys.argv[1].endswith('.parquet') else H.squad_json(sys.argv[1]);random.Random(7).shuffle(rows);rows=rows[:int(sys.argv[4]) if len(sys.argv)>4 else 300];tok=T.Tokenizer(json.load(open(sys.argv[2]))['merges'])
    model=Lector(tok.vocab_size,**CFG);model.load_state_dict(torch.load(sys.argv[3],weights_only=True));model.eval();r,saved=measure(model,tok,rows);print(r)
    if len(sys.argv)>5:json.dump({'summary':r,'examples':saved},open(sys.argv[5],'w'),ensure_ascii=False)
