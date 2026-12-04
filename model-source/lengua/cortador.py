"""Aprende el cortador de palabras (BPE de bytes por palabras, el mismo algoritmo que lee BytePairs.java) sobre los textos
de Lengua 1 y lo compara con el del lector en texto apartado. Uso: cortador.py carpeta_textos tokenizer_lector.json salida.json [piezas]"""
import sys,os,json,collections,itertools
sys.path.insert(0,os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','lector'))
import lector_tok as T
work,old,out=sys.argv[1:4];size=int(sys.argv[4]) if len(sys.argv)>4 else 4096
counts=collections.Counter()
def take(name,limit,weight=1):
    used=0
    with open(os.path.join(work,name+'.txt'),encoding='utf-8') as f:
        for line in f:
            for c in T.chunks(line.lower()):counts[c]+=weight
            used+=len(line)
            if used>limit:break
take('frases',10**9,3);take('libros',40_000_000);take('wiki',25_000_000)
defs=os.path.join(work,'wikc.jsonl')
if os.path.exists(defs):
    for line in open(defs,encoding='utf-8'):
        row=json.loads(line)
        for text in [row['w']]+row.get('d',[])[:2]:
            for c in T.chunks(text.lower()):counts[c]+=1
print('palabras distintas',len(counts),flush=True)
kept={w:n for w,n in counts.items() if n>=2}
merges=T.learn(kept,size,lambda n:print('uniones',n,flush=True));new=T.Tokenizer(merges);prev=T.Tokenizer(json.load(open(old))['merges'])
open(out,'w').write(new.tokenizer_json())
report={}
for name in ['frases','libros','wiki']:
    text=''.join(itertools.islice(open(os.path.join(work,name+'-apartado.txt'),encoding='utf-8'),1200));words=len(text.split())
    a=len(prev.encode(text));b=len(new.encode(text));report[name]={'palabras':words,'piezas_cortador_lector':a,'piezas_cortador_nuevo':b,'por_palabra_lector':round(a/words,3),'por_palabra_nuevo':round(b/words,3)}
print(json.dumps(report,ensure_ascii=False,indent=1))
json.dump(report,open(out.replace('.json','-comparacion.json'),'w'),ensure_ascii=False,indent=1)
