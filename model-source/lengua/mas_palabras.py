"""Arma los archivos de sinónimos, antónimos y traducción palabra por palabra que lleva la app:
  relaciones.txt  «palabra<TAB>sinónimos<TAB>antónimos<TAB>inglés» (listas separadas por «, »), ordenado como diccionario.txt.
                  Sinónimos: Wikcionario en español (CC BY-SA 4.0) más el tesauro en español de LibreOffice (OpenThesaurus-es, LGPL 2.1).
                  Antónimos e inglés: Wikcionario en español.
  ingles.txt      «palabra en inglés<TAB>palabras en español», el mismo dato dado vuelta.
Uso: mas_palabras.py relaciones.jsonl th_es_v2.dat carpeta_salida"""
import sys,os,json,collections,unicodedata
def plain(s):return ''.join(ch for ch in unicodedata.normalize('NFD',s) if unicodedata.category(ch)!='Mn')
def thesaurus(path):
    out=collections.defaultdict(list);lines=open(path,encoding='latin-1').read().split('\n');i=1
    while i<len(lines):
        head=lines[i].split('|')
        if len(head)!=2 or not head[1].isdigit():i+=1;continue
        for row in lines[i+1:i+1+int(head[1])]:
            for w in row.split('|')[1:]:
                w=w.strip()
                if w and w.lower()!=head[0].lower() and w not in out[head[0]] and '(' not in w:out[head[0]].append(w)
        i+=1+int(head[1])
    return out
if __name__=='__main__':
    rel,th,out=sys.argv[1:4];rows={}
    for line in open(rel,encoding='utf-8'):
        r=json.loads(line);w=r['w']
        if '\t' in w or len(w)>40:continue
        rows[w]=[list(r.get('s',[])),list(r.get('a',[])),list(r.get('en',[]))]
    added=0
    for w,syn in thesaurus(th).items():
        row=rows.setdefault(w,[[],[],[]]);have={plain(x.lower()) for x in row[0]}
        for s in syn:
            if plain(s.lower()) not in have and len(row[0])<12:row[0].append(s);have.add(plain(s.lower()));added+=1
    clean=lambda xs:', '.join(x for x in xs if '\t' not in x and ',' not in x)
    with open(os.path.join(out,'relaciones.txt'),'w',encoding='utf-8',newline='\n') as f:
        for w in sorted(rows,key=lambda w:(plain(w.lower()),w)):
            s,a,en=[clean(x) for x in rows[w]]
            if s or a or en:f.write(w+'\t'+s+'\t'+a+'\t'+en+'\n')
    back=collections.defaultdict(list)
    for w,(s,a,en) in rows.items():
        if ' ' in w and len(w.split())>3:continue
        for e in en:
            k=e.strip()
            if k and '\t' not in k and len(back[k.lower()])<8 and w not in back[k.lower()]:back[k.lower()].append(w)
    with open(os.path.join(out,'ingles.txt'),'w',encoding='utf-8',newline='\n') as f:
        for e in sorted(back,key=lambda w:(plain(w),w)):f.write(e+'\t'+', '.join(back[e])+'\n')
    print('palabras con relaciones',len(rows),'sinónimos sumados del tesauro',added,'palabras en inglés',len(back))
