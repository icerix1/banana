"""Saca intercambios de charla de subtítulos de películas en español (OpenSubtitles v2018 vía OPUS; texto escrito por
personas, de calidad despareja). Un par vale si las dos líneas son consecutivas en la misma película y hay señal de que
habla otro: la primera es una pregunta o las dos empiezan con guion. Se descartan groserías, nombres propios y ruido.
Uso: subtitulos.py entrada.parquet salida.jsonl [máximo]"""
import sys,re,json,unicodedata,pyarrow.parquet as pq
BAD=re.compile(r'\b(put[ao]s?|zorr[ao]s?|mierda|co[ñn]o|joder|jodid[ao]s?|cabr[oó]n\w*|gilipollas|pendej\w*|maric\w*|verga|polla|culo|carajo|chinga\w*|follar\w*|foll[aeo]\w*|hijo de|perra|imb[eé]cil\w*|idiotas?|est[uú]pid\w*|maldit\w*|matar\w*|mat[aeé]\w*|muert\w*|asesin\w*|sangre|pistola|arma|droga\w*|sexo|desnud\w*|borrach\w*|diablos|demonios|infierno|dios)\b',re.I)
NOISE=re.compile(r'[\[\]\(\)♪#*<>{}/\\=_|]|\.\.\.|^[A-ZÁÉÍÓÚÑ ]{4,}:|\d{2}:\d{2}|www|http')
NAMED=re.compile(r'(?<=[a-záéíóúñ,;] )[A-ZÁÉÍÓÚÑ][a-záéíóúñ]+')
def clean(line):
    dash=line.lstrip().startswith('-');t=re.sub(r'\s+',' ',line.strip().lstrip('-').strip())
    if not t or NOISE.search(t) or BAD.search(t) or NAMED.search(t) or ' - ' in t or t.isupper():return None,dash
    return t,dash
def pairs(path,limit=10**9):
    f=pq.ParquetFile(path);prev=None;before=None;n=0
    for b in f.iter_batches(batch_size=20000):
        for r in b.to_pylist():
            m=r['meta'];ids=m['sentenceIds']['es'];film=(m['imdbId'],m['subtitleId']['es'])
            if not ids:prev=before=None;continue
            text,dash=clean(r['translation']['es']);cur=(film,ids[0],ids[-1],text,dash)
            if prev and prev[0]==film and ids[0]==prev[2]+1 and text and prev[3]:
                u,r2=prev[3],text;wu,wr=len(u.split()),len(r2.split())
                if 1<=wu<=14 and 2<=wr<=18 and (u.endswith('?') or (dash and prev[4])) and u.lower()!=r2.lower():
                    ctx=before[3] if before and before[0]==film and before[2]+1==prev[1] and before[3] and len(before[3].split())<=14 else None
                    yield ctx,u,r2;n+=1
                    if n>=limit:return
            before=prev;prev=cur
if __name__=='__main__':
    out=open(sys.argv[2],'w');n=0
    for p in pairs(sys.argv[1],int(sys.argv[3]) if len(sys.argv)>3 else 10**9):out.write(json.dumps(p,ensure_ascii=False)+'\n');n+=1
    print('pares',n)
