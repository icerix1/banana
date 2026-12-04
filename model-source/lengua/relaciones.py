"""Saca del volcado del Wikcionario en español (CC BY-SA 4.0), sección de español de cada página: sinónimos, antónimos y traducciones
al inglés. Salida: un JSON por línea {"w": palabra, "s": [...], "a": [...], "en": [...]}.
Uso: relaciones.py eswiktionary-latest-pages-articles.xml.bz2 salida.jsonl"""
import sys,bz2,re,json,html
LANG=re.compile(r'^==\s*\{\{lengua\|([^}|]+)[^}]*\}\}\s*==\s*$',re.M);TEMPLATE=re.compile(r'\{\{([^{}]*)\}\}')
def pages(path):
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
                if '</text>' in rest:buf=[rest[:rest.index('</text>')]]
                else:buf=[rest];continue
            elif '</text>' in line:buf.append(line[:line.index('</text>')])
            else:buf.append(line);continue
            text=''.join(buf);buf=None
            if ns=='0' and title and ':' not in title:yield title,html.unescape(text)
def spanish(text):
    parts=LANG.split(text);out=[]
    for i in range(1,len(parts)-1,2):
        if parts[i].strip().lower()=='es':out.append(parts[i+1])
    return '\n'.join(out)
def word(s):
    s=re.sub(r'\[\[(?:[^\]|]*\|)?([^\]]*)\]\]',r'\1',s).strip();return s if s and len(s)<=40 and not re.search(r'[{}\[\]<>=|#*:]',s) else None
def relations(text):
    syn=[];ant=[];en=[]
    for m in TEMPLATE.finditer(text):
        parts=[p.strip() for p in m.group(1).split('|')];name=parts[0].lower()
        if name in('sinónimo','sinónimos','antónimo','antónimos'):
            if any(p.startswith('leng=') and p!='leng=es' for p in parts):continue
            for p in parts[1:]:
                if '=' in p:continue
                w=word(p)
                if w:(syn if name.startswith('sin') else ant).append(w)
        elif name=='t' and len(parts)>1 and parts[1]=='en':
            for p in parts[2:]:
                k=re.match(r't\d*=(.*)',p)
                if k:
                    w=word(k.group(1))
                    if w:en.append(w)
        elif name in('t+','t-','trad') and len(parts)>2 and parts[1]=='en':
            w=word(parts[2])
            if w:en.append(w)
    return [list(dict.fromkeys(x)) for x in(syn,ant,en)]
if __name__=='__main__':
    n=0
    with open(sys.argv[2],'w',encoding='utf-8') as out:
        for title,text in pages(sys.argv[1]):
            es=spanish(text)
            if not es:continue
            s,a,en=relations(es);row={'w':title}
            if s:row['s']=s[:12]
            if a:row['a']=a[:8]
            if en:row['en']=en[:8]
            if len(row)>1:out.write(json.dumps(row,ensure_ascii=False)+'\n');n+=1
    print('palabras con relaciones',n)
