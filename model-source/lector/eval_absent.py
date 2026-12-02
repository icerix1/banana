"""Mide si el lector sabe callar: con preguntas que el texto no responde (SQuAD-es 2.0, apartadas), cuántas veces ninguna
oración supera el nivel de seguridad. Y con preguntas que sí tienen respuesta (archivo de eval_human), cuántas responde y acierta.
Uso: eval_absent.py sin-respuesta.json ejemplos-con-respuesta.json tokenizer.json estado.pt [cantidad]"""
import sys,os,json,torch
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import lector_tok as T,lector_select as S,lector_human as H
from lector_model import Lector
from train_select import CFG
def top(model,tok,sents,q,yes,no):
    best=0
    for i,s in enumerate(sents):
        for prev in ([sents[i-1],None] if i>0 else [None]):
            e=S.encode_pair(tok,None,prev,s,q,True,limits=(400,60));ids=e[0][:e[1]]
            if len(ids)>500:continue
            l=model(torch.tensor([ids]))[0,-1];best=max(best,torch.softmax(l[[yes,no]],0)[0].item())
    return best
if __name__=='__main__':
    absent=json.load(open(sys.argv[1]))[:int(sys.argv[5]) if len(sys.argv)>5 else 200];tok=T.Tokenizer(json.load(open(sys.argv[3]))['merges']);model=Lector(tok.vocab_size,**CFG);model.load_state_dict(torch.load(sys.argv[4],weights_only=True));model.eval();yes=tok.encode('si')[0];no=tok.encode('no')[0];ps=[]
    with torch.no_grad():
        for t,sents,q in absent:
            q=H.plain(q)
            if len(tok.encode(q))>40 or any(len(tok.encode(s))>165 for s in sents):continue
            ps.append(top(model,tok,sents,q,yes,no))
    out={'unanswerable':len(ps)}
    for th in (.5,.7,.8,.9,.95):out[f'silent_at_{th}']=round(sum(p<th for p in ps)/len(ps),3)
    print(out)
