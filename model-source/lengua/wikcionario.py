"""Saca del volcado del Wikcionario en español (CC BY-SA 4.0) las definiciones de la sección de español de cada página.
Salida: un JSON por línea {"w": palabra, "pos": clase, "d": [definiciones], "of": lema si la página es sólo una forma}.
Uso: wikcionario.py eswiktionary-latest-pages-articles.xml.bz2 salida.jsonl"""
import sys,bz2,re,json,html
def template(m):
    parts=m.group(1).split('|');name=parts[0].strip().lower();args=[p for p in parts[1:] if '=' not in p]
    if name in('l','l+'):return args[2] if len(args)>2 else args[1] if len(args)>1 else ''  # {{l|es|palabra}}: el primer dato es el idioma
    if name in('plm','ucf','mayúscula'):return (args[0][:1].upper()+args[0][1:]) if args else ''
    if name in('csem','ámbito','ambito','uso','sinónimo','antónimo','relacionado','hipónimo','hiperónimo','ejemplo','clear','arcoiris','inflect.es.sust.reg','marcar sin referencias','referencia','dlc1914','drae1914'):return ''
    if name.startswith('forma') or name.startswith('f.') or name in('gentilicio','gentilicio2','adjetivo de sustantivo','sustantivo de verbo','sustantivo de adjetivo','adverbio de adjetivo','variante','grafía','grafía obsoleta','contracción','participio','gerundio','infinitivo','diminutivo','aumentativo','superlativo','apócope','comparativo'):
        return '\u0001'+name+'\u0002'+(args[0] if args else '')+('\u0002'+args[1] if len(args)>1 else '')+'\u0003'
    return ''
RELATED={'gentilicio':'Originario, relativo a, o propio de {0}.','gentilicio2':'Persona originaria de {0}.','adjetivo de sustantivo':'Que pertenece o concierne a {0}.','sustantivo de verbo':'Acción o efecto de {0}.','sustantivo de adjetivo':'Condición o carácter de {0}.','adverbio de adjetivo':'De un modo {0}.','variante':'Variante de {0}.','grafía':'Grafía alternativa de {0}.','grafía obsoleta':'Grafía obsoleta de {0}.','contracción':'Contracción de {0} y {1}.','participio':'Participio de {0}.','gerundio':'Gerundio de {0}.','infinitivo':'Infinitivo de {0}.','diminutivo':'Diminutivo de {0}.','aumentativo':'Aumentativo de {0}.','superlativo':'Superlativo de {0}.','apócope':'Apócope de {0}.','comparativo':'Comparativo de {0}.'}
def clean(text):
    """Texto llano de una definición; devuelve (texto, lema) donde lema no es None si la definición sólo remite a otra palabra."""
    t=html.unescape(text);t=re.sub(r'<ref[^>]*/>|<ref[^>]*>.*?</ref>|<ref[^>]*>.*$|<!--.*?-->|</?[a-z][^>]*>','',t,flags=re.S)
    for _ in range(4):t=re.sub(r'\{\{([^{}]*)\}\}',template,t)
    t=re.sub(r'\[\[(?:[^\]|]*\|)?([^\]]*)\]\]',r'\1',t);t=re.sub(r"'{2,}",'',t);lemma=None
    def related(m):
        nonlocal lemma
        name=m.group(1);a=m.group(2).split('\u0002')
        if name in RELATED:
            try:return RELATED[name].format(*a)
            except IndexError:return ''
        lemma=a[0];return ''
    t=re.sub('\u0001([^\u0002]*)\u0002([^\u0003]*)\u0003',related,t);t=re.sub(r'\.{2,}','.',t);t=re.sub(r'\s+',' ',t).strip(' :;,')
    return t,lemma
POS=re.compile(r'^={3,5}\s*\{\{([^|}]+)(?:\|[^}]*)?\}\}\s*={3,5}\s*$');DEF=re.compile(r'^;\s*\d+[^:]*:\s*(.*)$');LANG=re.compile(r'^==\s*\{\{lengua\|([^}|]+)[^}]*\}\}\s*==\s*$')
def entries(page):
    inside=False;pos='';out=[]
    for line in page.split('\n'):
        m=LANG.match(line)
        if m:inside=m.group(1).strip().lower()=='es';continue
        if not inside:continue
        m=POS.match(line)
        if m:pos=m.group(1).strip().lower();continue
        m=DEF.match(line)
        if m and pos and not pos.startswith(('etim','pron','trad')):out.append((pos,)+clean(m.group(1)))
    return out
if __name__=='__main__':
    n=0;title=None;ns='';text=None;buf=[]
    with bz2.open(sys.argv[1],'rt',encoding='utf-8') as f,open(sys.argv[2],'w',encoding='utf-8') as out:
        for line in f:
            if text is None:
                m=re.search(r'<title>(.*?)</title>',line)
                if m:title=html.unescape(m.group(1));continue
                m=re.search(r'<ns>(\d+)</ns>',line)
                if m:ns=m.group(1);continue
                i=line.find('<text')
                if i<0:continue
                if i>=0:
                    j=line.find('>',i);rest=line[j+1:]
                    if line[j-1]=='/':continue
                    if '</text>' in rest:buf=[rest[:rest.index('</text>')]];done=True
                    else:buf=[rest];done=False
                    text=True
                    if not done:continue
            else:
                if '</text>' in line:buf.append(line[:line.index('</text>')])
                else:buf.append(line);continue
            text=None
            if ns!='0' or not title or ':' in title:continue
            found=entries(''.join(buf))
            if not found:continue
            defs=[];lemma=None;pos=found[0][0]
            for p,d,l in found:
                if len(d)>=8 and d not in defs:defs.append(d)
                if l and lemma is None:lemma=l
            row={'w':title,'pos':pos}
            if defs:row['d']=defs[:6]
            if lemma and not defs:row['of']=lemma
            if defs or lemma:out.write(json.dumps(row,ensure_ascii=False)+'\n');n+=1
    print('entradas',n)
