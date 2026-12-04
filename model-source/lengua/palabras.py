"""Arma los dos archivos de palabras que lleva la app:
  ortografia.txt   formas válidas en español ordenadas de más a menos usada: «forma» o «forma<TAB>lema».
                   Válida = la genera el diccionario ortográfico de LibreOffice (es_AR/es_ES, de Santiago Bosio y colaboradores;
                   GPLv3+/LGPLv3+/MPL 1.1, aquí bajo LGPLv3+) aplicando sus reglas de sufijos. Usada = aparece en los textos.
  diccionario.txt  «palabra<TAB>clase<TAB>definición[<TAB>definición]» del Wikcionario en español (CC BY-SA 4.0), ordenado por palabra.
Uso: palabras.py carpeta_libreoffice carpeta_textos carpeta_salida"""
import sys,os,re,json,collections,unicodedata
def affixes(path):
    rules=collections.defaultdict(list)
    for line in open(path,encoding='utf-8'):
        p=line.split()
        if len(p)>=5 and p[0]=='SFX' and p[3]!='Y' and p[3]!='N':
            strip='' if p[2]=='0' else p[2];add=p[3].split('/');cont=add[1] if len(add)>1 else '';add='' if add[0]=='0' else add[0]
            try:rules[p[1]].append((strip,add,cont,re.compile('(?:'+p[4]+')$')))
            except re.error:pass
    return rules
def expand(word,flags,rules,depth=0):
    out=[]
    for f in flags:
        for strip,add,cont,cond in rules.get(f,()):
            if word.endswith(strip) and cond.search(word):
                form=word[:len(word)-len(strip)]+add;out.append(form)
                if cont and depth<1:out.extend(expand(form,cont,rules,depth+1))
    return out
def forms(folder):
    """{forma: lema} con todas las formas que generan los diccionarios; el lema de una forma es la palabra del .dic de la que sale."""
    table={}
    for name in('es_AR','es_ES'):
        rules=affixes(os.path.join(folder,name+'.aff'))
        for line in open(os.path.join(folder,name+'.dic'),encoding='utf-8').read().split('\n')[1:]:
            line=line.strip()
            if not line:continue
            word,_,flags=line.partition('/')
            if not word or not word.islower() or not word.isalpha():continue
            table.setdefault(word,word)
            for form in expand(word,flags,rules):
                if form.isalpha() and form.islower() and (form not in table or (table[form]!=form and len(word)<len(table[form]))):
                    if table.get(form)!=form:table[form]=word
    return table
WORD=re.compile(r"[a-záéíóúüñ]+")
def frequencies(work):
    c=collections.Counter()
    for name,limit in(('frases',10**10),('libros',80_000_000),('wiki',10**10)):
        used=0
        with open(os.path.join(work,name+'.txt'),encoding='utf-8') as f:
            for line in f:
                c.update(WORD.findall(line.lower()));used+=len(line)
                if used>limit:break
    return c
def plain(s):return ''.join(ch for ch in unicodedata.normalize('NFD',s) if unicodedata.category(ch)!='Mn')
if __name__=='__main__':
    lo,work,out=sys.argv[1:4];os.makedirs(out,exist_ok=True);table=forms(lo);freq=frequencies(work);print('formas generadas',len(table),'palabras en los textos',len(freq),flush=True)
    kept=[(w,n) for w,n in freq.items() if w in table and (n>=2 or table[w]==w) and len(w)<=24];kept.sort(key=lambda x:(-x[1],x[0]))
    with open(os.path.join(out,'ortografia.txt'),'w',encoding='utf-8') as f:
        for w,n in kept:f.write(w+('' if table[w]==w else '\t'+table[w])+'\n')
    valid=set(w for w,_ in kept);rows={}
    for line in open(os.path.join(work,'wikc.jsonl'),encoding='utf-8'):
        r=json.loads(line);w=r['w']
        if 'd' not in r or len(w)>32 or not re.fullmatch(r"[A-Za-zÁÉÍÓÚÜÑáéíóúüñ][A-Za-zÁÉÍÓÚÜÑáéíóúüñ' -]*",w):continue
        low=w.lower();single=' ' not in w and '-' not in w
        if not((single and (freq.get(low,0)>=3 or low in table)) or (not single and all(freq.get(p,0)>=20 for p in WORD.findall(low)) and len(w.split())<=3)):continue
        defs=[]
        for d in r['d']:
            d=d.replace('\t',' ').strip()
            if len(d)>240:d=d[:240].rsplit(' ',1)[0]+'…'
            if len(d)>=8 and len(defs)<2:defs.append(d)
        if defs and (w not in rows or w.islower()):rows[w]='\t'.join([w,r['pos']]+defs)
    order=sorted(rows,key=lambda w:(plain(w.lower()),w))
    with open(os.path.join(out,'diccionario.txt'),'w',encoding='utf-8') as f:
        for w in order:f.write(rows[w]+'\n')
    print('ortografia',len(kept),'diccionario',len(order))
