"""Arma los textos de entrenamiento de Lengua 1 a partir de fuentes libres escritas por personas:
  frases.txt   Tatoeba, oraciones en español (CC BY 2.0 FR; algunas CC0)
  libros.txt   Wikisource en español, párrafos de obras en dominio público o con licencia libre
  wiki.txt     Wikipedia en español (volcado 20231101 de wikimedia/wikipedia, CC BY-SA 4.0), primeros párrafos
Cada archivo lleva un texto por línea. Uso: textos.py carpeta_descargas carpeta_salida"""
import sys,os,bz2,re,html,hashlib
def pages(path):
    """(título, espacio de nombres, texto) de un volcado de MediaWiki, sin cargarlo entero."""
    title=None;ns='';buf=None
    with bz2.open(path,'rt',encoding='utf-8') as f:
        for line in f:
            if buf is None:
                m=re.search(r'<title>(.*?)</title>',line)
                if m:title=html.unescape(m.group(1));continue
                m=re.search(r'<ns>(\d+)</ns>',line)
                if m:ns=m.group(1);continue
                i=line.find('<text')
                if i<0:continue
                j=line.find('>',i)
                if line[j-1]=='/':continue
                rest=line[j+1:]
                if '</text>' in rest:yield title,ns,html.unescape(rest[:rest.index('</text>')]);continue
                buf=[rest]
            elif '</text>' in line:
                buf.append(line[:line.index('</text>')]);text=html.unescape(''.join(buf));buf=None;yield title,ns,text
            else:buf.append(line)
def prose(text):
    """Párrafos de prosa de una página de Wikisource: sin plantillas, notas, tablas, versos ni encabezados."""
    t=re.sub(r'<noinclude>.*?</noinclude>|<ref[^>]*/>|<ref[^>]*>.*?</ref>|<!--.*?-->|<poem>.*?</poem>|\{\|.*?\|\}','',text,flags=re.S)
    for _ in range(5):t=re.sub(r'\{\{[^{}]*\}\}','',t)
    t=re.sub(r'\[\[(?:Archivo|File|Imagen|Image|Categoría|Category)[^\]]*\]\]','',t);t=re.sub(r'\[\[(?:[^\]|]*\|)?([^\]]*)\]\]',r'\1',t);t=re.sub(r'\[https?://\S+ ?([^\]]*)\]',r'\1',t)
    t=re.sub(r'</?[a-zA-Z][^>]*>','',t);t=re.sub(r"'{2,}",'',t);out=[]
    for par in re.split(r'\n\s*\n',t):
        if re.search(r'^[=*#:;|!{]',par.strip()):continue
        p=re.sub(r'-\n(?=[a-zñáéíóú])','',par);p=re.sub(r'\s+',' ',p).strip()
        if 200<=len(p)<=2500 and good(p):out.append(p)
    return out
SPANISH=re.compile(r'\b(?:que|de|la|el|en|los|se|con|por|una|las|del|su|para|como|más|pero|sus|le|ya|este|sí|porque|esta|cuando|muy|sin|sobre|también|me|hasta|hay|donde|quien|desde|todo|nos)\b')
def good(p):
    letters=sum(c.isalpha() or c==' ' for c in p)
    if letters<.9*len(p):return False
    words=p.lower().split();hits=len(SPANISH.findall(p.lower()))
    return hits>=.2*len(words) and not re.search(r'[\[\]{}|<>=_\\^~]|https?:',p) and sum(c.isupper() for c in p)<.08*len(p)
def held(key,mod=100):return int(hashlib.sha1(key.encode('utf-8')).hexdigest()[:8],16)%mod==0
if __name__=='__main__':
    raw,out=sys.argv[1],sys.argv[2];os.makedirs(out,exist_ok=True)
    def files(name):return open(os.path.join(out,name+'.txt'),'w',encoding='utf-8'),open(os.path.join(out,name+'-apartado.txt'),'w',encoding='utf-8')
    a,b=files('frases');n=0;seen=set()
    with bz2.open(os.path.join(raw,'spa_sentences_detailed.tsv.bz2'),'rt',encoding='utf-8') as f:
        for line in f:
            parts=line.rstrip('\n').split('\t')
            if len(parts)<3 or parts[1]!='spa':continue
            s=re.sub(r'\s+',' ',parts[2]).strip();k=s.lower()
            if not 8<=len(s)<=200 or k in seen or re.search(r'https?:|[<>{}\[\]|\\]',s):continue
            seen.add(k);(b if held(k) else a).write(s+'\n');n+=1
    a.close();b.close();print('frases',n,flush=True)
    a,b=files('libros');n=0;seen=set()
    for title,ns,text in pages(os.path.join(raw,'eswikisource-latest-pages-articles.xml.bz2')):
        if ns not in('0','104') or '#REDIREC' in text[:40].upper():continue
        for p in prose(text):
            k=p[:80]
            if k in seen:continue
            seen.add(k);(b if held(title) else a).write(p+'\n');n+=1
    a.close();b.close();print('libros',n,flush=True)
    import pyarrow.parquet as pq
    a,b=files('wiki');n=0;f=pq.ParquetFile(os.path.join(raw,'wiki-es-04.parquet'))
    for batch in f.iter_batches(batch_size=2000,columns=['title','text']):
        for title,text in zip(batch.column('title').to_pylist(),batch.column('text').to_pylist()):
            pars=[re.sub(r'\s+',' ',p).strip() for p in text.split('\n\n')][:3]
            for p in pars:
                if 200<=len(p)<=1500 and good(p):(b if held(title) else a).write(p+'\n');n+=1
    a.close();b.close();print('wiki',n,flush=True)
