"""Arma el archivo de consulta sin conexión «saber»: el comienzo de los artículos más leídos de Wikipedia en español (CC BY-SA 4.0).
  1. Qué tan leído es cada artículo: suma de visitas en los volcados «clickstream» de Wikimedia (dumps.wikimedia.org/other/clickstream).
  2. Texto: conjunto wikimedia/wikipedia 20231101.es (13 archivos parquet), que trae cada artículo como texto llano.
Salida (una línea por clave, ordenadas como las compara Java):
  clave<TAB>Título<TAB>comienzo del artículo            artículo
  clave<TAB><TAB>Título 1|Título 2|…                    otro nombre o nombre con varios sentidos: los artículos más leídos que lo llevan
  3. Otros nombres: las redirecciones de Wikipedia (eswiki-latest-redirect.sql.gz y eswiki-latest-page.sql.gz).
La clave es el título en minúsculas y sin acentos. Uso: wikipedia.py carpeta_clickstream carpeta_parquet salida.txt cantidad [carpeta_redirecciones]"""
import sys,os,re,gzip,glob,unicodedata,collections
import pyarrow.parquet as pq
def key(s):
    s=unicodedata.normalize('NFD',s.lower());s=''.join(c for c in s if not unicodedata.combining(c));return re.sub(r'\s+',' ',re.sub(r'[^\w() ]',' ',s)).strip()
def views(folder):
    total=collections.Counter()
    for path in sorted(glob.glob(os.path.join(folder,'*.tsv.gz'))):
        with gzip.open(path,'rt',encoding='utf-8',errors='replace') as f:
            for line in f:
                p=line.rstrip('\n').split('\t')
                if len(p)==4 and p[3].isdigit():total[p[1].replace('_',' ')]+=int(p[3])
    return total
END=re.compile(r'(?<=[a-záéíóúñ\)\]»"0-9]{2})\.(?=\s|$)')
def opening(text,limit=520):
    """Primer párrafo con sustancia, cortado en un punto final."""
    for par in text.split('\n'):
        par=re.sub(r'\s+',' ',par).strip()
        if len(par)<60:continue
        if len(par)<=limit:return par
        cut=[m.end() for m in END.finditer(par[:limit])]
        return par[:cut[-1]] if cut and cut[-1]>=120 else par[:limit].rsplit(' ',1)[0]+'…'
    return None
def unquote(s):return re.sub(r'\\(.)',r'\1',s).replace('_',' ')
def redirects(folder):
    """{nombre que redirige: título de destino}, sólo artículos (espacio de nombres 0)."""
    target={};row=re.compile(r"\((\d+),0,'((?:[^'\\]|\\.)*)',")
    with gzip.open(os.path.join(folder,'redirect.sql.gz'),'rt',encoding='utf-8',errors='replace') as f:
        for line in f:
            if line.startswith(('INSERT','(')):
                for m in row.finditer(line):target[int(m.group(1))]=unquote(m.group(2))
    names={};row=re.compile(r"\((\d+),0,'((?:[^'\\]|\\.)*)',1,")
    with gzip.open(os.path.join(folder,'page.sql.gz'),'rt',encoding='utf-8',errors='replace') as f:
        for line in f:
            if line.startswith(('INSERT','(')):
                for m in row.finditer(line):
                    i=int(m.group(1))
                    if i in target:names[unquote(m.group(2))]=target[i]
    return names
AMBIGUOUS=re.compile(r'puede referirse a|puede hacer referencia a|pueden referirse a|puede designar|hace referencia a varios|puede aludir a|puede estar haciendo referencia',re.I)
if __name__=='__main__':
    clicks,folder,out,count=sys.argv[1],sys.argv[2],sys.argv[3],int(sys.argv[4])
    seen=views(clicks);top={t for t,_ in seen.most_common(int(count*1.25))};print('títulos con visitas',len(seen),file=sys.stderr)
    articles={};ambiguous=set()
    for path in sorted(glob.glob(os.path.join(folder,'*.parquet'))):
        f=pq.ParquetFile(path)
        for batch in f.iter_batches(batch_size=2000,columns=['title','text']):
            for title,text in zip(batch.column('title').to_pylist(),batch.column('text').to_pylist()):
                if title not in top or ':' in title and title.split(':')[0] in('Anexo','Wikipedia','Categoría','Plantilla','Portal','Ayuda'):continue
                head=text[:400]
                if AMBIGUOUS.search(head):ambiguous.add(title);continue
                o=opening(text)
                if o and '\t' not in title:articles[title]=o.replace('\t',' ')
    ranked=sorted(articles,key=lambda t:-seen[t])[:count];articles={t:articles[t] for t in ranked};print('artículos',len(articles),'ambiguos',len(ambiguous),file=sys.stderr)
    lines={};taken=collections.defaultdict(list)
    for t in ranked:
        k=key(t)
        if k and k not in lines:lines[k]=k+'\t'+t+'\t'+articles[t]
        else:taken[k].append(t)
    names=collections.defaultdict(list);direct=0
    if len(sys.argv)>5:
        for name,dest in sorted(redirects(sys.argv[5]).items(),key=lambda x:-seen[x[1]]):
            k=key(name)
            if dest in articles and len(k)>=2 and k!=key(dest) and not names[k] and '\t' not in name:names[k].append(dest);direct+=1
        print('redirecciones usadas',direct,file=sys.stderr)
    redirected=set(k for k,v in names.items() if v)
    for t in ranked:  # de más a menos leído
        base=re.sub(r'\s*\([^)]*\)\s*$','',t);ks=set()
        if base!=t:ks.add(key(base))
        raw=base.split();words=[key(w) for w in raw];proper=[w[:1].isupper() for w in raw]  # sólo partes que son nombre propio: «Borges», no «estudio»
        if all(words):
            for n in(1,2,3):
                if len(words)>n and all(proper[-n:]) and proper[0]:ks.add(' '.join(words[-n:]))
            if len(words)>2 and proper[0] and proper[-1]:ks.add(words[0]+' '+words[-1])
        for k in ks:
            if len(k)>=4 and len(names[k])<5:names[k].append(t)
    for k,ts in taken.items():
        for t in ts:
            if len(names[k])<5:names[k].append(t)
    extra=0
    for k,ts in names.items():
        if k in lines or not ts:continue
        if len(k.split())==1 and seen[ts[0]]<2000 and k not in redirected:continue  # una sola palabra suelta: sólo si lleva a algo muy leído
        lines[k]=k+'\t\t'+'|'.join(ts);extra+=1
    with open(out,'w',encoding='utf-8',newline='\n') as f:
        for k in sorted(lines,key=lambda k:k.encode('utf-16-be')):f.write(lines[k]+'\n')
    print('líneas',len(lines),'otros nombres',extra,file=sys.stderr)
