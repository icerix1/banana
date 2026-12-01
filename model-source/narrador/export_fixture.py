"""Fixture de paridad Python↔Java del narrador: las primeras palabras que elige (la más probable cada vez) para un pedido fijo.
Uso: export_fixture.py salida_entrenamiento/ fixture.json tokenizer.json"""
import sys,os,json,torch
sys.path.insert(0,os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','lector'))
import lector_tok as T
from lector_model import Lector
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from train_narrador import CFG
run,out,tokenizer=sys.argv[1],sys.argv[2],sys.argv[3];tok=T.Tokenizer(json.load(open(tokenizer))['merges'])
model=Lector(tok.vocab_size,**CFG);model.load_state_dict(torch.load(os.path.join(run,'state.pt')));model.eval()
prompt=[2,3]+tok.encode('cuento : gato pelota')+[4];ids=list(prompt);greedy=[]
with torch.no_grad():
    for _ in range(24):
        l=model(torch.tensor([ids]))[0,-1];l[:5]=-1e9;n=int(l.argmax());greedy.append(n);ids.append(n)
json.dump({'prompt':prompt,'greedy':greedy,'text':tok.decode(greedy)},open(out,'w'),ensure_ascii=False)
print(tok.decode(greedy))
