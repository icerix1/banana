"""Deja Lengua 1 lista para la app: pesos compactos (un byte por número, como el lector), pérdida en texto apartado antes y después
de compactar, fixture de paridad Python↔Java y las oraciones apartadas que usa la prueba de la app.
Uso: exportar.py carpeta_textos tokenizer.json corrida/ lengua1.bin fixture.json apartado.txt"""
import sys,os,json,math,random,torch,torch.nn.functional as F
here=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,os.path.join(here,'..','lector'));sys.path.insert(0,here)
import lector_tok as T
from lector_model import Lector
from quantize import compact,container
import train_lengua as L
work,tokfile,run,out,fixture,apart=sys.argv[1:7];tok=T.Tokenizer(json.load(open(tokfile))['merges']);rng=random.Random(5)
model=Lector(tok.vocab_size,**L.CFG);model.load_state_dict(torch.load(os.path.join(run,'state.pt'),weights_only=True));model.eval()
def rows(name,kind,n):return [e for e in (L.example(tok,kind,r,rng,L.CFG['context']) for r in open(os.path.join(work,name+'-apartado.txt'),encoding='utf-8').read().split('\n')[:n] if r) if e]
held={'frases':rows('frases','frase',600),'libros':rows('libros','libros',200),'wiki':rows('wiki','wiki',200),'definir':[e for e in (L.example(tok,'definir',r,rng,L.CFG['context']) for r in L.definitions(work,True)[:500]) if e]}
def loss():
    res={}
    with torch.no_grad():
        for name,items in held.items():
            tot=0;n=0
            for i in range(0,len(items),40):
                x,y=L.collate(items[i:i+40]);l=F.cross_entropy(model(x).view(-1,tok.vocab_size),y.view(-1),ignore_index=-100,reduction='sum');tot+=l.item();n+=int((y!=-100).sum())
            res[name]=round(tot/n,4)
    return res
before=loss();blob=compact(model);after=loss()
open(out,'wb').write(container(blob,'\n'.join(tok.vocab_lines())+'\n',tok.tokenizer_json()))
# Oraciones apartadas para la prueba de la app: la palabra más larga de cada una hace de tema, igual para todos los modelos que se comparen.
sentences=[s for s in open(os.path.join(work,'frases-apartado.txt'),encoding='utf-8').read().split('\n') if 20<=len(s)<=90][:150]
with open(apart,'w',encoding='utf-8') as f:
    f.write('# 150 oraciones de Tatoeba (https://tatoeba.org, CC BY 2.0 FR) apartadas del entrenamiento de Lengua 1.\n')
    for s in sentences:f.write(s+'\n')
def bits(s):
    import re
    words=re.findall(r'[a-záéíóúüñ]+',s.lower());topic=max(words,key=len) if words else ''
    ids=[2,3]+tok.encode('frase : '+topic)+[4];start=len(ids);ids=ids+tok.encode(s)+[5]
    with torch.no_grad():lp=torch.log_softmax(model(torch.tensor([ids[:-1]]))[0],-1)
    return -sum(float(lp[i-1,ids[i]]) for i in range(start,len(ids)))/math.log(2)
total=sum(bits(s) for s in sentences);chars=sum(len(s) for s in sentences)
prompt=[2,3]+tok.encode('frase : perro')+[4];ids=list(prompt);greedy=[]
with torch.no_grad():
    for _ in range(24):
        l=model(torch.tensor([ids]))[0,-1];l[:5]=-1e9;n=int(l.argmax());greedy.append(n);ids.append(n)
json.dump({'prompt':prompt,'greedy':greedy,'text':tok.decode(greedy),'bits_per_char_python':round(total/chars,4)},open(fixture,'w'),ensure_ascii=False)
gen=torch.Generator().manual_seed(1);samples={h+(' '+s if s else ''):L.sample(model,tok,h,gen,s) for h,s in L.PROBES}
print(json.dumps({'bytes':os.path.getsize(out),'heldout_loss_float':before,'heldout_loss_compact':after,'bits_per_char_heldout_sentences':round(total/chars,4),'greedy':tok.decode(greedy),'samples_compact':samples},ensure_ascii=False,indent=1))
