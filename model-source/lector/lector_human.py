"""Lector 4: preguntas escritas por personas. Lee archivos con formato SQuAD (SQAC, nativo en español) o el parquet de
SQuAD-es (preguntas humanas en inglés traducidas automáticamente) y arma ejemplos para dos tareas:
 - decidir si una oración responde la pregunta (igual que Lector 3), y
 - copiar de la oración el dato exacto que responde («dato»)."""
import json,re,unicodedata
import lector_data as D,lector_select as S
def plain(q):
    """Igual que Lector.plainQuestion en la app: minúsculas, sin acentos ni signos de pregunta."""
    q=''.join(c for c in unicodedata.normalize('NFD',q.lower()) if unicodedata.category(c)!='Mn')
    return re.sub(r'\s+',' ',re.sub('[¿?¡!]',' ',q)).strip()
def locate(context,start,text):
    """(oraciones, índice de la que contiene la respuesta) o None si la respuesta cruza oraciones."""
    sents=D.sentences(context);at=0
    for i,s in enumerate(sents):
        k=context.find(s,at)
        if k<0:return None
        if k<=start and start+len(text)<=k+len(s):return (sents,i) if text in s else None
        at=k+len(s)
    return None
def squad_json(path):
    out=[]
    for a in json.load(open(path))['data']:
        for p in a['paragraphs']:
            for qa in p['qas']:
                if not qa['answers']:continue
                ans=qa['answers'][0];loc=locate(p['context'],ans['answer_start'],ans['text'])
                if loc and len(loc[0])>=2:out.append((a['title'],loc[0],qa['question'],loc[1],ans['text'].strip()))
    return out
def squad_parquet(path,unanswerable=None):
    import pyarrow.parquet as pq
    out=[]
    for r in pq.read_table(path).to_pylist():
        a=r['answers']
        if isinstance(a,str):import ast;a=ast.literal_eval(a)
        title=(r.get('title') or '').replace(' _ ',' ').replace('_',' ') or None
        if not len(a['text']):
            # pregunta sin respuesta en el texto (SQuAD 2.0): ninguna oración responde
            sents=D.sentences(r['context'])
            if unanswerable is not None and len(sents)>=2:unanswerable.append((title,sents,r['question']))
            continue
        loc=locate(r['context'],int(a['answer_start'][0]),a['text'][0])
        if loc and len(loc[0])>=2 and a['text'][0].strip():out.append((title,loc[0],r['question'],loc[1],a['text'][0].strip()))
    return out
def encode_span(tok,sentence,question,answer,limits=(170,40,30)):
    c=tok.encode('oracion : '+sentence);q=tok.encode(question);g=tok.encode('dato');a=tok.encode(answer)
    if len(c)>limits[0] or len(q)>limits[1] or len(a)>limits[2] or not a:return None
    ids=[2,3]+c+[3]+q+[3]+g+[4]+a+[5];return ids,len(ids)-len(a)-1
NONE='ninguno'
def absent_item(rows,tok,rng,span_share=.3):
    """Pregunta que el texto no responde: ninguna oración vale y no hay dato que copiar."""
    t,sents,question=rng.choice(rows);q=plain(question) if rng.random()<.85 else question;i=rng.randrange(len(sents))
    if rng.random()<span_share:return encode_span(tok,sents[i],q,NONE)
    return S.encode_pair(tok,t if rng.random()<.5 else None,sents[i-1] if i>0 and rng.random()<.6 else None,sents[i],q,False)
def item(rows,tok,rng,span_share=.25,none_share=.2):
    t,sents,question,k,answer=rng.choice(rows);q=plain(question) if rng.random()<.85 else question;r=rng.random()
    if r<span_share:
        if rng.random()<none_share:
            # la oración vecina no trae el dato: debe decir «ninguno» en vez de copiar algo
            wrong=[i for i in range(len(sents)) if i!=k and answer not in sents[i]]
            if wrong:return encode_span(tok,sents[rng.choice(wrong)],q,NONE)
        return encode_span(tok,sents[k],q,answer)
    title=t if rng.random()<.5 else None
    if r<.58:return S.encode_pair(tok,title,sents[k-1] if k>0 and rng.random()<.6 else None,sents[k],q,True)
    others=[i for i in range(len(sents)) if i!=k and answer not in sents[i]]
    if not others or rng.random()<.15:
        # una oración de otro texto: tampoco responde
        _,far,_,_,_=rng.choice(rows);return S.encode_pair(tok,None,None,rng.choice(far),q,False)
    near=[i for i in others if abs(i-k)==1];i=rng.choice(near) if near and rng.random()<.45 else rng.choice(others)
    return S.encode_pair(tok,title,sents[i-1] if i>0 and rng.random()<.6 else None,sents[i],q,False)
